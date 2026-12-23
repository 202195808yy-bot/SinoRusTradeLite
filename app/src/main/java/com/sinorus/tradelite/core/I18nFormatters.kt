package com.sinorus.tradelite.core

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sinorus.tradelite.R

@Composable
fun localizedRole(code: String?): String = when (code?.lowercase()) {
    "buyer" -> stringResource(R.string.role_r1)
    "supplier" -> stringResource(R.string.role_r2)
    "logistics" -> stringResource(R.string.role_r3)
    "customs" -> stringResource(R.string.role_r4)
    "finance" -> stringResource(R.string.role_r5)
    "admin" -> stringResource(R.string.role_r6)
    else -> code?.uppercase() ?: "R1"
}

@Composable
fun localizedStatus(status: String?): String = when (status?.lowercase()) {
    "all" -> stringResource(R.string.status_all)
    "created" -> stringResource(R.string.status_created)
    "delivered" -> stringResource(R.string.status_delivered)
    "cancelled" -> stringResource(R.string.status_cancelled)
    "closed" -> stringResource(R.string.status_closed)
    "completed" -> stringResource(R.string.status_completed)
    "in_progress" -> stringResource(R.string.status_in_progress)
    "pending" -> stringResource(R.string.status_pending)
    "uploaded" -> stringResource(R.string.status_uploaded)
    "verified" -> stringResource(R.string.status_verified)
    "confirmed" -> stringResource(R.string.status_confirmed)
    "sent" -> stringResource(R.string.status_sent)
    "in_transit" -> stringResource(R.string.status_in_transit)
    "applied" -> stringResource(R.string.status_applied)
    "conflict" -> stringResource(R.string.status_conflict)
    "rejected" -> stringResource(R.string.status_rejected)
    "open" -> stringResource(R.string.status_open)
    "quoted" -> stringResource(R.string.status_quoted)
    "accepted" -> stringResource(R.string.status_accepted)
    "shipped" -> when {
        LocaleHelper.currentLang.value.startsWith("zh", ignoreCase = true) -> "已发运"
        LocaleHelper.currentLang.value.startsWith("ru", ignoreCase = true) -> "Отгружен"
        else -> "Shipped"
    }
    "customs" -> when {
        LocaleHelper.currentLang.value.startsWith("zh", ignoreCase = true) -> "清关中"
        LocaleHelper.currentLang.value.startsWith("ru", ignoreCase = true) -> "Таможня"
        else -> "Customs"
    }
    "disputed" -> when {
        LocaleHelper.currentLang.value.startsWith("zh", ignoreCase = true) -> "争议中"
        LocaleHelper.currentLang.value.startsWith("ru", ignoreCase = true) -> "Спор"
        else -> "Disputed"
    }
    else -> status ?: "—"
}

@Composable
fun localizedIncidentType(type: String?): String = when (type?.lowercase()) {
    "delay" -> stringResource(R.string.incident_type_delay)
    "damage" -> stringResource(R.string.incident_type_damage)
    "customs_hold" -> stringResource(R.string.incident_type_customs_hold)
    "documents" -> stringResource(R.string.incident_type_documents)
    "packaging_check" -> stringResource(R.string.incident_type_packaging_check)
    else -> type ?: "—"
}

fun formatQtyDisplay(rawQty: String?): String {
    val s = rawQty?.trim().orEmpty()
    if (s.isEmpty()) return ""
    val bd = s.toBigDecimalOrNull() ?: return s
    return bd.stripTrailingZeros().toPlainString()
}

@Composable
fun localizedStage(stageCode: String): String = when (stageCode.uppercase()) {
    "SPEC_SIGNED", "RFQ_CONFIRMED" -> stringResource(R.string.stage_code_spec_signed)
    "PRODUCTION" -> stringResource(R.string.stage_code_production)
    "PACKING", "PACKAGING" -> stringResource(R.string.stage_code_packing)
    "DISPATCHED" -> stringResource(R.string.stage_code_dispatched)
    "CUSTOMS" -> stringResource(R.string.stage_code_customs)
    "DELIVERED" -> stringResource(R.string.stage_code_delivered)
    "SETTLED" -> stringResource(R.string.stage_code_settled)
    else -> stageCode
}

fun pickByLang(lang: String, cn: String?, ru: String?, fallback: String = "—"): String =
    when {
        lang.startsWith("zh", ignoreCase = true) ->
            cn?.takeIf { it.isNotBlank() } ?: ru?.takeIf { it.isNotBlank() } ?: fallback
        lang.startsWith("en", ignoreCase = true) ->
            fallback.takeIf { it.isNotBlank() && it != "—" }
                ?: ru?.takeIf { it.isNotBlank() }
                ?: cn?.takeIf { it.isNotBlank() }
                ?: fallback
        else ->
            ru?.takeIf { it.isNotBlank() } ?: cn?.takeIf { it.isNotBlank() } ?: fallback
    }

private val HAS_CJK_REGEX = Regex("[\\u4e00-\\u9fff]")
private val HAS_CYR_REGEX = Regex("[\\u0400-\\u04ff]")

fun pickTranslatedTitle(
    lang: String,
    raw: String?,
    translated: String?,
    fallback: String = "—"
): String {
    val orig = raw?.trim().orEmpty()
    val trans = translated?.trim().orEmpty()
    if (orig.isEmpty()) return trans.ifEmpty { fallback }
    if (trans.isNotEmpty() && trans != orig) {
        val hasCjk = HAS_CJK_REGEX.containsMatchIn(orig)
        val hasCyr = HAS_CYR_REGEX.containsMatchIn(orig)
        val isZh = lang.startsWith("zh", ignoreCase = true)
        if (isZh && hasCyr && !hasCjk) return trans
        if (!isZh && hasCjk && !hasCyr) return trans
    }
    return orig
}

fun pickBilingualMessage(lang: String, raw: String): String {
    if (" / " !in raw) return raw
    val demoMatch = Regex("""\s*\[Demo:\s*[^\]]+]$""").find(raw)
    val suffix = demoMatch?.value.orEmpty()
    val body = if (demoMatch != null) raw.removeSuffix(suffix) else raw
    val parts = body.split(" / ").map { it.trim() }.filter { it.isNotEmpty() }
    if (parts.size < 2) return raw
    val chosen = when {
        lang.startsWith("zh", ignoreCase = true) ->
            parts.firstOrNull { HAS_CJK_REGEX.containsMatchIn(it) } ?: parts.last()
        lang.startsWith("ru", ignoreCase = true) ->
            parts.firstOrNull { HAS_CYR_REGEX.containsMatchIn(it) } ?: parts.first()
        else ->
            parts.firstOrNull { !HAS_CJK_REGEX.containsMatchIn(it) && !HAS_CYR_REGEX.containsMatchIn(it) }
                ?: parts.first()
    }
    return "$chosen$suffix"
}

fun localizeTrackingLocation(lang: String, raw: String): String {
    var text = pickBilingualMessage(lang, raw).trim()
    when {
        lang.startsWith("ru", ignoreCase = true) -> {
            text = text
                .replace("跨境干线提货", "Забор логистом")
                .replace("工厂出货交接", "Выдача с фабрики")
                .replace("中俄铁路", "Ж/Д")
                .replace("公路汽运", "Авто")
                .replace("海运", "Море")
                .replace("空运", "Авиа")
                .replace(Regex("""批次\s*#?(\d+)"""), "Партия $1")
                .replace(Regex("""第\s*(\d+)\s*批"""), "Партия $1")
                .replace(Regex("""Партия\s*#(\d+)"""), "Партия $1")
        }
        lang.startsWith("en", ignoreCase = true) -> {
            text = text
                .replace("跨境干线提货", "Carrier pickup")
                .replace("工厂出货交接", "Factory handoff")
                .replace("中俄铁路", "Rail")
                .replace("公路汽运", "Truck")
                .replace("海运", "Sea")
                .replace("空运", "Air")
                .replace(Regex("""批次\s*#?(\d+)"""), "Batch $1")
                .replace(Regex("""第\s*(\d+)\s*批"""), "Batch $1")
        }
        else -> {
            text = text
                .replace("Отгрузка партии", "已发运批次")
                .replace(Regex("""批次\s*#(\d+)"""), "第 $1 批")
        }
    }
    return text
}

fun localizedUnit(lang: String, rawUnit: String?): String {
    val u = rawUnit?.trim().orEmpty()
    if (u.isEmpty()) return when (lang) {
        "zh" -> "件"
        "ru" -> "шт."
        else -> "pcs"
    }
    return when (u.lowercase()) {
        "kg", "кг", "公斤", "千克" -> when (lang) {
            "zh" -> "公斤"
            "ru" -> "кг"
            else -> "kg"
        }
        "t", "т", "ton", "tons", "吨" -> when (lang) {
            "zh" -> "吨"
            "ru" -> "т"
            else -> "t"
        }
        "pcs", "pc", "шт.", "шт", "件", "个" -> when (lang) {
            "zh" -> "件"
            "ru" -> "шт."
            else -> "pcs"
        }
        "m", "м", "米" -> when (lang) {
            "zh" -> "米"
            "ru" -> "м"
            else -> "m"
        }
        "box", "boxes", "кор.", "кор", "箱" -> when (lang) {
            "zh" -> "箱"
            "ru" -> "кор."
            else -> "box"
        }
        else -> u
    }
}

fun localizedIncotermsChip(lang: String, code: String?): String {
    val c = code?.trim()?.uppercase().orEmpty()
    if (c.isEmpty()) return ""
    return when (c) {
        "CIF" -> when (lang) {
            "zh" -> "CIF 到岸价"
            "ru" -> "CIF (фрахт+страх.)"
            else -> "CIF (Ins. & Freight)"
        }
        "FOB" -> when (lang) {
            "zh" -> "FOB 离岸价"
            "ru" -> "FOB (борт судна)"
            else -> "FOB (Free On Board)"
        }
        "EXW" -> when (lang) {
            "zh" -> "EXW 工厂交货"
            "ru" -> "EXW (со склада)"
            else -> "EXW (Ex Works)"
        }
        "DAP" -> when (lang) {
            "zh" -> "DAP 目的地交货"
            "ru" -> "DAP (до пункта)"
            else -> "DAP (At Place)"
        }
        "DDP" -> when (lang) {
            "zh" -> "DDP 完税交货"
            "ru" -> "DDP (с пошлинами)"
            else -> "DDP (Duty Paid)"
        }
        else -> c
    }
}

fun localizedIncotermsHint(lang: String, code: String?): String = when (code?.trim()?.uppercase()) {
    "CIF" -> when (lang) {
        "zh" -> "CIF（到岸价）：卖方承担海运运费及保险至目的港"
        "ru" -> "CIF (Стоимость, страхование и фрахт): продавец оплачивает доставку и страховку до порта назначения"
        else -> "CIF (Cost, Insurance & Freight): Seller covers freight and insurance to destination port"
    }
    "FOB" -> when (lang) {
        "zh" -> "FOB（离岸价）：卖方负责装船，买方承担后续海运与保险"
        "ru" -> "FOB (Франко борт): продавец грузит на судно, дальнейший фрахт и страховка за покупателем"
        else -> "FOB (Free On Board): Seller loads goods on vessel; buyer covers ocean freight & insurance"
    }
    "EXW" -> when (lang) {
        "zh" -> "EXW（工厂交货）：买方在卖方工厂提货并承担全程运输与清关"
        "ru" -> "EXW (Франко завод): покупатель забирает товар со склада продавца и берёт на себя всю логистику"
        else -> "EXW (Ex Works): Buyer collects goods at seller's premises and handles all shipping & customs"
    }
    "DAP" -> when (lang) {
        "zh" -> "DAP（目的地交货）：卖方运至指定地点，买方负责进口清关与关税"
        "ru" -> "DAP (Поставка в месте назначения): продавец везёт до пункта назначения, импортные пошлины за покупателем"
        else -> "DAP (Delivered at Place): Seller delivers to named destination; buyer handles import customs & duties"
    }
    "DDP" -> when (lang) {
        "zh" -> "DDP（完税后交货）：卖方承担全程运费、保险及目的国进口关税"
        "ru" -> "DDP (Поставка с оплатой пошлин): продавец оплачивает доставку, страховку и все импортные пошлины"
        else -> "DDP (Delivered Duty Paid): Seller covers all shipping, insurance, and destination import duties"
    }
    else -> ""
}

fun localizeThrowable(lang: String, err: Throwable?, fallback: String): String {
    val raw = err?.message?.trim().orEmpty()
    val lower = raw.lowercase()
    val isZh = lang.startsWith("zh", ignoreCase = true)
    val isRu = lang.startsWith("ru", ignoreCase = true)

    fun tri(zh: String, ru: String, en: String): String = when {
        isZh -> zh
        isRu -> ru
        else -> en
    }

    return when {
        err is java.net.UnknownHostException ||
            "unable to resolve host" in lower ||
            "no address associated with hostname" in lower ->
            tri(
                "无法解析服务器域名，请检查手机网络、代理设置或「服务器设置」地址",
                "Не удалось найти адрес сервера. Проверьте интернет, прокси или настройки сервера",
                "Unable to resolve server host. Please check network, proxy, or Server Settings"
            )
        err is java.net.SocketTimeoutException ||
            "timed out" in lower ||
            "timeout" in lower ->
            tri(
                "服务器连接超时，请检查网络后重试",
                "Превышено время ожидания сервера. Проверьте сеть и повторите попытку",
                "Server connection timed out. Please check your network and try again"
            )
        err is java.net.ConnectException ||
            "failed to connect" in lower ||
            "connection refused" in lower ->
            tri(
                "无法连接到服务器，请确认后端服务已启动或检查「服务器设置」",
                "Не удалось подключиться к серверу. Проверьте адрес в настройках сервера",
                "Failed to connect to server. Verify the server is running or check Server Settings"
            )
        err is javax.net.ssl.SSLException ||
            "sslhandshake" in lower ||
            "certpath" in lower ->
            tri(
                "安全连接（HTTPS/SSL）失败，请检查系统时间或网络代理",
                "Ошибка защищённого соединения (HTTPS/SSL). Проверьте время и сеть",
                "Secure connection (HTTPS/SSL) failed. Check device time or network"
            )
        err is java.io.IOException && (
            "network is unreachable" in lower ||
                "connection reset" in lower ||
                "connection abort" in lower ||
                "broken pipe" in lower
            ) ->
            tri(
                "网络连接中断，请检查手机网络后重试",
                "Сетевое соединение прервано. Проверьте подключение и повторите",
                "Network connection interrupted. Please check your network and retry"
            )
        raw.isNotBlank() -> pickBilingualMessage(lang, raw)
        else -> fallback
    }
}
