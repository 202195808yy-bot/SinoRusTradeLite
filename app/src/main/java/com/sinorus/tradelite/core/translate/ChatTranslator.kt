package com.sinorus.tradelite.core.translate

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class ChatTranslator @Inject constructor() {

    private val cache = ConcurrentHashMap<String, String>()
    private val failedModelPairs = ConcurrentHashMap<String, Boolean>()
    private val mlKitMutex = Mutex()
    private val mlKitClients = ConcurrentHashMap<String, Translator>()
    private val mlKitDisabled = AtomicBoolean(false)

    // Plain client without AuthAndHostInterceptor so external translation URLs are never rewritten
    // and user JWT tokens are never leaked to third-party services.
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .build()

    private val glossary: Map<String, String> = mapOf(
        "货物已装车发运" to "Груз загружен и отгружен",
        "货物已打包发运" to "Груз упакован и отгружен",
        "请核对商业发票和装箱单" to "Проверьте инвойс и упаковочный лист",
        "请补传商业发票和装箱单" to "Просим загрузить инвойс и упаковочный лист",
        "请确认当前发运进度" to "Уточните статус отгрузки, пожалуйста",
        "付款水单已提交，请查账确认" to "Платёжное поручение отправлено, просим проверить",
        "货物已签收无误" to "Груз получен, претензий нет",
        "货已到达口岸，正在清关" to "Груз на границе, идёт таможня",
        "已收到款项，感谢合作" to "Оплата получена, спасибо",
        "单证已核验通过" to "Документы проверены и приняты",
        "请补传缺失的必传单证" to "Просим догрузить недостающие документы",
        "口岸清关已放行" to "Таможенное оформление завершено",
        "缺失单证已补传，请查收" to "Недостающие документы загружены",
        "运单号及发运状态已更新" to "Трек-номер и этап отгрузки обновлены",
        "Груз загружен и отгружен" to "货物已装车发运",
        "Груз упакован и отгружен" to "货物已打包发运",
        "Проверьте инвойс и упаковочный лист" to "请核对商业发票和装箱单",
        "Просим загрузить инвойс и упаковочный лист" to "请补传商业发票和装箱单",
        "Уточните статус отгрузки, пожалуйста" to "请确认当前发运进度",
        "Платёжное поручение отправлено, просим проверить" to "付款水单已提交，请查账确认",
        "Груз получен, претензий нет" to "货物已签收无误",
        "Груз на границе, идёт таможня" to "货已到达口岸，正在清关",
        "Оплата получена, спасибо" to "已收到款项，感谢合作",
        "Документы проверены и приняты" to "单证已核验通过",
        "Просим догрузить недостающие документы" to "请补传缺失的必传单证",
        "Таможенное оформление завершено" to "口岸清关已放行",
        "Недостающие документы загружены" to "缺失单证已补传，请查收",
        "Трек-номер и этап отгрузки обновлены" to "运单号及发运状态已更新"
    )

    suspend fun translate(
        text: String,
        srcHint: String? = null,
        dstHint: String? = null,
        uiLang: String = "ru"
    ): String? = withContext(Dispatchers.IO) {
        try {
            val clean = text.trim()
            if (clean.isEmpty()) return@withContext null

            val (srcCode, dstCode) = detectDirection(clean, srcHint, dstHint, uiLang)
            if (srcCode == dstCode) return@withContext null

            val cacheKey = "$srcCode|$dstCode|$clean"
            cache[cacheKey]?.let { return@withContext it }

            // 1. Instant local trade glossary
            glossary[clean]?.takeIf { it.isNotBlank() && it != clean }?.let { hit ->
                cache[cacheKey] = hit
                return@withContext hit
            }

            // 2. ML Kit On-Device Translation (offline if downloaded)
            tryMlKit(clean, srcCode, dstCode)?.let { hit ->
                cache[cacheKey] = hit
                return@withContext hit
            }

            // 3. MyMemory REST API (accessible in CN & RU without VPN)
            tryMyMemory(clean, srcCode, dstCode)?.let { hit ->
                cache[cacheKey] = hit
                return@withContext hit
            }

            // 4. Google Translate GTX endpoint fallback
            tryGoogleGtx(clean, srcCode, dstCode)?.let { hit ->
                cache[cacheKey] = hit
                return@withContext hit
            }

            null
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    private fun detectDirection(
        text: String,
        srcHint: String?,
        dstHint: String?,
        uiLang: String
    ): Pair<String, String> {
        val hasCjk = text.any { it.code in 0x4E00..0x9FFF }
        val hasCyrillic = text.any { it.code in 0x0400..0x04FF }
        if (hasCjk) return "zh-CN" to "ru-RU"
        if (hasCyrillic) return "ru-RU" to "zh-CN"

        val normSrc = normTag(srcHint)
        val normDst = normTag(dstHint)
        if (normSrc != null && normDst != null && normSrc != normDst) {
            return normSrc to normDst
        }
        val target = if (uiLang.lowercase().startsWith("zh")) "zh-CN" else "ru-RU"
        return "en" to target
    }

    private fun normTag(raw: String?): String? {
        val v = raw?.trim()?.lowercase().orEmpty()
        return when {
            v.startsWith("zh") -> "zh-CN"
            v.startsWith("ru") -> "ru-RU"
            v.startsWith("en") -> "en"
            else -> null
        }
    }

    private fun toMlKitLang(code: String): String? = when {
        code.startsWith("zh") -> TranslateLanguage.CHINESE
        code.startsWith("ru") -> TranslateLanguage.RUSSIAN
        code.startsWith("en") -> TranslateLanguage.ENGLISH
        else -> null
    }

    private suspend fun tryMlKit(text: String, srcCode: String, dstCode: String): String? {
        if (mlKitDisabled.get()) return null
        val mlSrc = toMlKitLang(srcCode) ?: return null
        val mlDst = toMlKitLang(dstCode) ?: return null
        val pairKey = "$mlSrc->$mlDst"
        return mlKitMutex.withLock {
            if (mlKitDisabled.get()) return@withLock null
            try {
                val translator = mlKitClients[pairKey] ?: run {
                    val options = TranslatorOptions.Builder()
                        .setSourceLanguage(mlSrc)
                        .setTargetLanguage(mlDst)
                        .build()
                    Translation.getClient(options).also { mlKitClients[pairKey] = it }
                }

                val mgr = RemoteModelManager.getInstance()
                val srcModel = TranslateRemoteModel.Builder(mlSrc).build()
                val dstModel = TranslateRemoteModel.Builder(mlDst).build()
                val srcReady = runCatching { mgr.isModelDownloaded(srcModel).awaitResult() }.getOrDefault(false)
                val dstReady = runCatching { mgr.isModelDownloaded(dstModel).awaitResult() }.getOrDefault(false)

                if (!srcReady || !dstReady) {
                    if (failedModelPairs.containsKey(pairKey)) return@withLock null
                    // Short bounded download attempt so networks unable to reach dl.google.com fall through fast
                    val downloaded = withTimeoutOrNull(2500L) {
                        runCatching {
                            translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).awaitResult()
                            true
                        }.getOrDefault(false)
                    } ?: false
                    if (!downloaded) {
                        failedModelPairs[pairKey] = true
                        return@withLock null
                    }
                }

                val out = withTimeoutOrNull(3000L) {
                    runCatching { translator.translate(text).awaitResult().trim() }.getOrNull()
                }
                out?.takeIf { it.isNotEmpty() && !it.equals(text, ignoreCase = true) }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: UnsatisfiedLinkError) {
                mlKitDisabled.set(true)
                null
            } catch (_: NoClassDefFoundError) {
                mlKitDisabled.set(true)
                null
            } catch (_: LinkageError) {
                mlKitDisabled.set(true)
                null
            } catch (_: IllegalStateException) {
                mlKitDisabled.set(true)
                null
            } catch (_: Throwable) {
                null
            }
        }
    }

    private fun tryMyMemory(text: String, srcCode: String, dstCode: String): String? {
        return try {
            val pair = "$srcCode|$dstCode"
            val q = URLEncoder.encode(text.take(450), "UTF-8")
            val p = URLEncoder.encode(pair, "UTF-8")
            val url = "https://api.mymemory.translated.net/get?q=$q&langpair=$p"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "SinoRus-TradeLite/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body.string()
                val obj = JSONObject(body)
                val translated = obj.optJSONObject("responseData")?.optString("translatedText", "")?.trim().orEmpty()
                if (
                    translated.isNotEmpty() &&
                    !translated.equals(text, ignoreCase = true) &&
                    !translated.uppercase().contains("MYMEMORY WARNING")
                ) {
                    translated
                } else {
                    null
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun tryGoogleGtx(text: String, srcCode: String, dstCode: String): String? {
        return try {
            val sl = if (srcCode.startsWith("zh")) "zh-CN" else if (srcCode.startsWith("ru")) "ru" else "en"
            val tl = if (dstCode.startsWith("zh")) "zh-CN" else if (dstCode.startsWith("ru")) "ru" else "en"
            val q = URLEncoder.encode(text.take(800), "UTF-8")
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=$sl&tl=$tl&dt=t&q=$q"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (SinoRus-TradeLite/1.0)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body.string()
                val root = JSONArray(body)
                val sentences = root.optJSONArray(0) ?: return null
                val sb = StringBuilder()
                for (i in 0 until sentences.length()) {
                    val seg = sentences.optJSONArray(i) ?: continue
                    val part = seg.optString(0, "")
                    if (part.isNotEmpty()) sb.append(part)
                }
                val result = sb.toString().trim()
                if (result.isNotEmpty() && !result.equals(text, ignoreCase = true)) result else null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exc ->
            if (cont.isActive) cont.resumeWithException(exc)
        }
        addOnCanceledListener {
            cont.cancel()
        }
    }
}
