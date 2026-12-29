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
    "resolved" -> when {
        LocaleHelper.currentLang.value.startsWith("zh", ignoreCase = true) -> "已解决"
        LocaleHelper.currentLang.value.startsWith("ru", ignoreCase = true) -> "Решён"
        else -> "Resolved"
    }
    "dispatched" -> when {
        LocaleHelper.currentLang.value.startsWith("zh", ignoreCase = true) -> "已发运"
        LocaleHelper.currentLang.value.startsWith("ru", ignoreCase = true) -> "Отправлен"
        else -> "Dispatched"
    }
    "in_review" -> when {
        LocaleHelper.currentLang.value.startsWith("zh", ignoreCase = true) -> "审核中"
        LocaleHelper.currentLang.value.startsWith("ru", ignoreCase = true) -> "На проверке"
        else -> "In Review"
    }
    else -> status ?: "—"
}

fun localizedIncidentStatus(lang: String, status: String?): String = when (status?.lowercase()) {
    "open" -> pickByLang(lang, "待处理", "Открыт", "Open")
    "in_progress" -> pickByLang(lang, "处理中", "В работе", "In Progress")
    "resolved" -> pickByLang(lang, "已解决", "Решён", "Resolved")
    "closed" -> pickByLang(lang, "已关闭", "Закрыт", "Closed")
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

private val HAS_CJK_REGEX = Regex("[\\u4e00-\\u9fff]")
private val HAS_CYR_REGEX = Regex("[\\u0400-\\u04ff]")

private val EN_ENTITY_GLOSSARY: Map<String, String> = mapOf(
    // Companies (RU & CN -> EN)
    "ООО «ВладимирТекстильИмпорт»" to "Vladimir Textile Import LLC",
    "弗拉基米尔纺织进口有限公司" to "Vladimir Textile Import LLC",
    "Хэйлунцзян Текстиль" to "Heilongjiang Textile Co., Ltd.",
    "黑龙江纺织有限公司" to "Heilongjiang Textile Co., Ltd.",
    "Циндао Хайсы Текстиль Импорт-Экспорт" to "Qingdao Haisi Textile Imp & Exp",
    "青岛海丝纺织进出口有限公司" to "Qingdao Haisi Textile Imp & Exp",
    "Лоян Чжунчжоу Прецизионные Подшипники" to "Luoyang Zhongzhou Precision Bearings",
    "洛阳中轴精密轴承有限公司" to "Luoyang Zhongzhou Precision Bearings",
    "Иу Хэнтун Товары для Дома" to "Yiwu Hengtong Home Goods Co.",
    "义乌恒通日用百货有限公司" to "Yiwu Hengtong Home Goods Co.",
    "Шэньчжэнь Хуачуан Электроникс" to "Shenzhen Huachuang Electronics",
    "深圳华创电子科技有限公司" to "Shenzhen Huachuang Electronics",
    "Харбин Прецизионное Машиностроение" to "Harbin Precision Machinery Co.",
    "哈尔滨精密机电制造有限公司" to "Harbin Precision Machinery Co.",
    "ООО «ЕвразияТрансЛогистик»" to "EurasiaTransLogistics LLC",
    "欧亚跨境物流有限公司" to "EurasiaTransLogistics LLC",
    "Оператор платформы SinoRus TradeLite" to "SinoRus TradeLite Platform Ops",
    "SinoRus TradeLite 平台运营中心" to "SinoRus TradeLite Platform Ops",
    // Products (RU & CN -> EN)
    "Термокружка из стали 316 (500 мл)" to "316 Stainless Vacuum Flask (500ml)",
    "316不锈钢真空保温杯 500ml" to "316 Stainless Vacuum Flask (500ml)",
    "Шарикоподшипник радиальный 6205-2RS" to "Deep Groove Ball Bearing 6205-2RS",
    "深沟球轴承 6205-2RS" to "Deep Groove Ball Bearing 6205-2RS",
    "Промышленный контроллер PLC-M4" to "Industrial PLC-M4 Controller",
    "工业控制器 PLC-M4" to "Industrial PLC-M4 Controller",
    "Гребенной длинноволокнистый хлопок (сорт 1)" to "Combed Long-Staple Cotton (Grade 1)",
    "精梳长绒棉（一级品）" to "Combed Long-Staple Cotton (Grade 1)",
    "Гребенной длинноволокнистый хлопок" to "Combed Long-Staple Cotton",
    "精梳长绒棉" to "Combed Long-Staple Cotton",
    "Хлопковое волокно, сорт 2" to "Cotton Fiber, Grade 2",
    "二级棉纤维" to "Cotton Fiber, Grade 2",
    "Высокопрочная полиэфирная нить 1000D" to "High-Tenacity Polyester Yarn 1000D",
    "高强涤纶工业长丝 1000D" to "High-Tenacity Polyester Yarn 1000D",
    "32-битный промышленный ARM MCU" to "32-bit Industrial ARM MCU",
    "32位工业级 ARM MCU 芯片" to "32-bit Industrial ARM MCU",
    "Датчик температуры и влажности I2C" to "I2C Temp & Humidity Sensor",
    "高精度温湿度传感器模组" to "I2C Temp & Humidity Sensor",
    "Промышленный фотоэлектрический датчик" to "Industrial Photoelectric Sensor",
    "工业光电接近开关" to "Industrial Photoelectric Sensor",
    "Конический роликоподшипник 30206" to "Tapered Roller Bearing 30206",
    "圆锥滚子轴承 30206" to "Tapered Roller Bearing 30206",
    "Высокоскоростной шпиндель ЧПУ 3.2 кВт" to "High-Speed CNC Spindle 3.2kW",
    "高速数控电主轴 3.2kW" to "High-Speed CNC Spindle 3.2kW",
    "Керамические тормозные колодки (тягачи)" to "Ceramic Heavy-Truck Brake Pads",
    "陶瓷配方重卡刹车片套装" to "Ceramic Heavy-Truck Brake Pads",
    "Болт шестигранный M12×60 класс 10.9" to "Hex Bolt M12×60 Grade 10.9",
    "10.9级镀锌六角螺栓 M12×60" to "Hex Bolt M12×60 Grade 10.9",
    // Document types (RU & CN -> EN)
    "Коммерческий инвойс" to "Commercial Invoice",
    "商业发票" to "Commercial Invoice",
    "Упаковочный лист" to "Packing List",
    "装箱单" to "Packing List",
    "Внешнеторговый контракт" to "Foreign Trade Contract",
    "外贸合同" to "Foreign Trade Contract",
    "Сертификат происхождения" to "Certificate of Origin",
    "原产地证书" to "Certificate of Origin",
    "Сертификат соответствия" to "Certificate of Conformity",
    "合格证书" to "Certificate of Conformity",
    "Международная накладная CMR" to "International CMR Waybill",
    "国际公路运单 CMR" to "International CMR Waybill"
)

private fun lookupEnglishEntity(vararg candidates: String?): String? {
    for (c in candidates) {
        val k = c?.trim().orEmpty()
        if (k.isEmpty()) continue
        EN_ENTITY_GLOSSARY[k]?.let { return it }
    }
    return null
}

fun pickByLang(lang: String, cn: String?, ru: String?, fallback: String = "—"): String =
    when {
        lang.startsWith("zh", ignoreCase = true) ->
            cn?.takeIf { it.isNotBlank() } ?: ru?.takeIf { it.isNotBlank() } ?: fallback
        lang.startsWith("en", ignoreCase = true) -> {
            val isExplicitEnglish = fallback.isNotBlank() &&
                fallback != "—" &&
                !HAS_CYR_REGEX.containsMatchIn(fallback) &&
                !HAS_CJK_REGEX.containsMatchIn(fallback)
            if (isExplicitEnglish) {
                fallback
            } else {
                lookupEnglishEntity(ru, cn, fallback)
                    ?: fallback.takeIf { it.isNotBlank() && it != "—" }
                    ?: ru?.takeIf { it.isNotBlank() }
                    ?: cn?.takeIf { it.isNotBlank() }
                    ?: fallback
            }
        }
        else ->
            ru?.takeIf { it.isNotBlank() } ?: cn?.takeIf { it.isNotBlank() } ?: fallback
    }

fun pickTranslatedTitle(
    lang: String,
    raw: String?,
    translated: String?,
    fallback: String = "—"
): String {
    val orig = raw?.trim().orEmpty()
    val trans = translated?.trim().orEmpty()
    if (orig.isEmpty()) {
        if (lang.startsWith("en", ignoreCase = true)) {
            lookupEnglishEntity(trans, fallback)?.let { return it }
        }
        return trans.ifEmpty { fallback }
    }
    if (lang.startsWith("en", ignoreCase = true)) {
        lookupEnglishEntity(orig, trans)?.let { return it }
    }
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
                .replace("后贝加尔斯克铁路口岸", "Ж/Д КПП Забайкальск")
                .replace("满洲里铁路口岸", "Ж/Д КПП Маньчжурия")
                .replace("绥芬河铁路口岸", "Ж/Д КПП Суйфэньхэ")
                .replace("后贝加尔斯克口岸", "КПП Забайкальск")
                .replace("满洲里口岸", "КПП Маньчжурия")
                .replace("绥芬河口岸", "КПП Суйфэньхэ")
                .replace("阿拉山口口岸", "КПП Алашанькоу")
                .replace("霍尔果斯口岸", "КПП Хоргос")
                .replace("黑河口岸", "КПП Хэйхэ")
                .replace("莫斯科保税仓", "Таможенный склад Москва")
                .replace("弗拉基米尔仓", "Склад Владимир")
                .replace("哈尔滨仓", "Склад Харбин")
                .replace("青岛港", "Порт Циндао")
                .replace("莫斯科", "Москва")
                .replace("弗拉基米尔", "Владимир")
                .replace("中俄铁路", "Ж/Д")
                .replace("公路汽运", "Авто")
                .replace("海运", "Море")
                .replace("空运", "Авиа")
                .replace(Regex("""批次\s*#?(\d+)"""), "Партия $1")
                .replace(Regex("""第\s*(\d+)\s*批"""), "Партия $1")
                .replace(Regex("""Партия\s*#(\d+)"""), "Партия $1")
                .replace(Regex("""(\d+(?:\.\d+)?)\s*件"""), "$1 шт.")
                .replace(Regex("""(\d+(?:\.\d+)?)\s*公斤"""), "$1 кг")
                .replace(Regex("""(\d+(?:\.\d+)?)\s*吨"""), "$1 т")
                .replace(Regex("""(\d+(?:\.\d+)?)\s*箱"""), "$1 кор.")
                .replace(Regex("""(\d+(?:\.\d+)?)\s*米"""), "$1 м")
        }
        lang.startsWith("en", ignoreCase = true) -> {
            text = text
                .replace("Отгрузка партии", "Batch dispatched")
                .replace("跨境干线提货", "Carrier pickup")
                .replace("工厂出货交接", "Factory handoff")
                .replace("后贝加尔斯克铁路口岸", "Zabaikalsk Rail Port")
                .replace("满洲里铁路口岸", "Manzhouli Rail Port")
                .replace("绥芬河铁路口岸", "Suifenhe Rail Port")
                .replace("后贝加尔斯克口岸", "Zabaikalsk Border")
                .replace("Забайкальск", "Zabaikalsk")
                .replace("满洲里口岸", "Manzhouli Border")
                .replace("Маньчжурия", "Manzhouli")
                .replace("绥芬河口岸", "Suifenhe Border")
                .replace("Суйфэньхэ", "Suifenhe")
                .replace("阿拉山口口岸", "Alashankou Border")
                .replace("霍尔果斯口岸", "Khorgos Border")
                .replace("黑河口岸", "Heihe Border")
                .replace("莫斯科保税仓", "Moscow Bonded Warehouse")
                .replace("弗拉基米尔仓", "Vladimir Warehouse")
                .replace("哈尔滨仓", "Harbin Warehouse")
                .replace("Харбин", "Harbin")
                .replace("青岛港", "Qingdao Port")
                .replace("Циндао", "Qingdao")
                .replace("莫斯科", "Moscow")
                .replace("Москва", "Moscow")
                .replace("弗拉基米尔", "Vladimir")
                .replace("Владимир", "Vladimir")
                .replace("中俄铁路", "Rail")
                .replace("公路汽运", "Truck")
                .replace("海运", "Sea")
                .replace("空运", "Air")
                .replace(Regex("""批次\s*#?(\d+)"""), "Batch $1")
                .replace(Regex("""第\s*(\d+)\s*批"""), "Batch $1")
                .replace(Regex("""Партия\s*#?(\d+)"""), "Batch $1")
                .replace(Regex("""(\d+(?:\.\d+)?)\s*(?:件|шт\.?)"""), "$1 pcs")
                .replace(Regex("""(\d+(?:\.\d+)?)\s*(?:公斤|кг)"""), "$1 kg")
                .replace(Regex("""(\d+(?:\.\d+)?)\s*(?:吨|т)"""), "$1 t")
                .replace(Regex("""(\d+(?:\.\d+)?)\s*(?:箱|кор\.?)"""), "$1 box")
                .replace(Regex("""(\d+(?:\.\d+)?)\s*(?:米|м)"""), "$1 m")
        }
        else -> {
            text = text
                .replace("Отгрузка партии", "已发运批次")
                .replace("Ж/Д КПП Забайкальск", "后贝加尔斯克铁路口岸")
                .replace("Ж/Д КПП Маньчжурия", "满洲里铁路口岸")
                .replace("Ж/Д КПП Суйфэньхэ", "绥芬河铁路口岸")
                .replace("КПП Забайкальск", "后贝加尔斯克口岸")
                .replace("КПП Маньчжурия", "满洲里口岸")
                .replace("КПП Суйфэньхэ", "绥芬河口岸")
                .replace("КПП Алашанькоу", "阿拉山口口岸")
                .replace("КПП Хоргос", "霍尔果斯口岸")
                .replace("КПП Хэйхэ", "黑河口岸")
                .replace("Таможенный склад Москва", "莫斯科保税仓")
                .replace("Склад Владимир", "弗拉基米尔仓")
                .replace(Regex("""批次\s*#(\d+)"""), "第 $1 批")
                .replace(Regex("""(\d+(?:\.\d+)?)\s*шт\.?"""), "$1 件")
                .replace(Regex("""(\d+(?:\.\d+)?)\s*кг"""), "$1 公斤")
                .replace(Regex("""(\d+(?:\.\d+)?)\s*кор\.?"""), "$1 箱")
        }
    }
    return text
}

private val PAREN_NAME_REGEX = Regex("""^(.+?)\s*[（(]([^)）]+)[)）]$""")

private val DEMO_PERSON_NAMES: Map<String, Triple<String, String, String>> = mapOf(
    // key (lowercased) -> (zh, ru, en)
    "иван" to Triple("伊万", "Иван", "Ivan"),
    "ivan" to Triple("伊万", "Иван", "Ivan"),
    "伊万" to Triple("伊万", "Иван", "Ivan"),
    "иван иванов" to Triple("伊万·伊万诺夫", "Иван Иванов", "Ivan Ivanov"),
    "ли вэй" to Triple("李伟", "Ли Вэй", "Li Wei"),
    "li wei" to Triple("李伟", "Ли Вэй", "Li Wei"),
    "李伟" to Triple("李伟", "Ли Вэй", "Li Wei"),
    "чэнь минь" to Triple("陈敏", "Чэнь Минь", "Chen Min"),
    "chen min" to Triple("陈敏", "Чэнь Минь", "Chen Min"),
    "陈敏" to Triple("陈敏", "Чэнь Минь", "Chen Min"),
    "чжан цян" to Triple("张强", "Чжан Цян", "Zhang Qiang"),
    "zhang qiang" to Triple("张强", "Чжан Цян", "Zhang Qiang"),
    "张强" to Triple("张强", "Чжан Цян", "Zhang Qiang"),
    "ван лэй" to Triple("王磊", "Ван Лэй", "Wang Lei"),
    "wang lei" to Triple("王磊", "Ван Лэй", "Wang Lei"),
    "王磊" to Triple("王磊", "Ван Лэй", "Wang Lei"),
    "сергей" to Triple("谢尔盖", "Сергей", "Sergey"),
    "sergey" to Triple("谢尔盖", "Сергей", "Sergey"),
    "谢尔盖" to Triple("谢尔盖", "Сергей", "Sergey"),
    "сергей петров" to Triple("谢尔盖·彼得罗夫", "Сергей Петров", "Sergey Petrov"),
    "елена" to Triple("叶莲娜", "Елена", "Elena"),
    "elena" to Triple("叶莲娜", "Елена", "Elena"),
    "叶莲娜" to Triple("叶莲娜", "Елена", "Elena"),
    "елена смирнова" to Triple("叶莲娜·斯米尔诺娃", "Елена Смирнова", "Elena Smirnova"),
    "ольга" to Triple("奥尔加", "Ольга", "Olga"),
    "olga" to Triple("奥尔加", "Ольга", "Olga"),
    "奥尔加" to Triple("奥尔加", "Ольга", "Olga"),
    "ольга соколова" to Triple("奥尔加·索科洛娃", "Ольга Соколова", "Olga Sokolova"),
    "чжоу минь" to Triple("周敏", "Чжоу Минь", "Zhou Min"),
    "zhou min" to Triple("周敏", "Чжоу Минь", "Zhou Min"),
    "周敏" to Triple("周敏", "Чжоу Минь", "Zhou Min"),
    "янь яо" to Triple("严耀", "Янь Яо", "Yan Yao"),
    "yan yao" to Triple("严耀", "Янь Яо", "Yan Yao"),
    "严耀" to Triple("严耀", "Янь Яо", "Yan Yao")
)

private fun pickPersonTriple(lang: String, triple: Triple<String, String, String>): String = when {
    lang.startsWith("zh", ignoreCase = true) -> triple.first
    lang.startsWith("ru", ignoreCase = true) -> triple.second
    else -> triple.third
}

fun localizePersonName(lang: String, raw: String): String {
    val clean = raw.trim()
    if (clean.isEmpty()) return clean
    DEMO_PERSON_NAMES[clean.lowercase()]?.let { return pickPersonTriple(lang, it) }
    val match = PAREN_NAME_REGEX.find(clean)
    if (match != null) {
        val left = match.groupValues[1].trim()
        val right = match.groupValues[2].trim()
        DEMO_PERSON_NAMES[left.lowercase()]?.let { return pickPersonTriple(lang, it) }
        DEMO_PERSON_NAMES[right.lowercase()]?.let { return pickPersonTriple(lang, it) }
        val leftHasCjk = HAS_CJK_REGEX.containsMatchIn(left)
        val rightHasCjk = HAS_CJK_REGEX.containsMatchIn(right)
        val leftHasCyr = HAS_CYR_REGEX.containsMatchIn(left)
        val rightHasCyr = HAS_CYR_REGEX.containsMatchIn(right)
        // CJK vs non-CJK pair (e.g. "Чжоу Минь (周敏)")
        if (leftHasCjk != rightHasCjk) {
            return if (lang.startsWith("zh", ignoreCase = true)) {
                if (leftHasCjk) left else right
            } else {
                val nonCjk = if (leftHasCjk) right else left
                DEMO_PERSON_NAMES[nonCjk.lowercase()]?.let { pickPersonTriple(lang, it) } ?: nonCjk
            }
        }
        // Cyrillic vs Latin pair (e.g. "Ли Вэй (Li Wei)")
        if (leftHasCyr != rightHasCyr) {
            return if (lang.startsWith("ru", ignoreCase = true)) {
                if (leftHasCyr) left else right
            } else {
                val nonCyr = if (leftHasCyr) right else left
                DEMO_PERSON_NAMES[nonCyr.lowercase()]?.let { pickPersonTriple(lang, it) } ?: nonCyr
            }
        }
    }
    val mappedPrefix = DEMO_PERSON_NAMES.entries.firstOrNull { (k, _) ->
        clean.lowercase().startsWith(k) && (clean.length == k.length || clean[k.length] == ' ')
    }
    if (mappedPrefix != null) {
        return pickPersonTriple(lang, mappedPrefix.value)
    }
    return pickBilingualMessage(lang, clean)
}

fun needsDynamicTranslation(text: String, targetLang: String): Boolean {
    val clean = text.trim()
    if (clean.isEmpty()) return false
    return when {
        targetLang.startsWith("zh", ignoreCase = true) ->
            HAS_CYR_REGEX.containsMatchIn(clean) && !HAS_CJK_REGEX.containsMatchIn(clean)
        targetLang.startsWith("ru", ignoreCase = true) ->
            HAS_CJK_REGEX.containsMatchIn(clean)
        else ->
            HAS_CJK_REGEX.containsMatchIn(clean) || HAS_CYR_REGEX.containsMatchIn(clean)
    }
}

fun localizeIncidentText(lang: String, raw: String): String {
    var text = pickBilingualMessage(lang, raw).trim()
    when {
        lang.startsWith("ru", ignoreCase = true) -> {
            text = text
                .replace(
                    "[结论] 双方已确认补发/折让处理方案",
                    "[Решение] Стороны согласовали доотгрузку / скидку"
                )
                .replace("双方已确认补发/折让处理方案", "Стороны согласовали доотгрузку / скидку")
                .replace("[结论]", "[Решение]")
                .replace("口岸查验异常待处理", "Нарушение при таможенном досмотре (ожидает решения)")
                .replace("3 号托盘外箱受潮破损，已现场拍照", "Повреждение упаковки поддона №3 от влаги, фото зафиксированы")
                .replace("口岸抽检滞留，需补充装箱单与发票", "Задержка при выборочном досмотре на КПП: требуются упаковочный лист и инвойс")
                .replace("单证已补齐并核验通过，口岸已放行", "Документы догружены и проверены, выпуск на КПП разрешён")
        }
        lang.startsWith("en", ignoreCase = true) -> {
            text = text
                .replace(
                    "[结论] 双方已确认补发/折让处理方案",
                    "[Resolution] Both parties confirmed replacement/discount plan"
                )
                .replace("双方已确认补发/折让处理方案", "Both parties confirmed replacement/discount plan")
                .replace("[结论]", "[Resolution]")
                .replace("口岸查验异常待处理", "Customs inspection anomaly pending resolution")
                .replace("3 号托盘外箱受潮破损，已现场拍照", "Pallet #3 outer carton moisture damage, photos captured")
                .replace("口岸抽检滞留，需补充装箱单与发票", "Delayed at border spot-check: packing list & invoice required")
                .replace("单证已补齐并核验通过，口岸已放行", "Documents completed & verified, cleared by customs")
            if (text.contains("влагозащитная обмотка") || (text.contains("Забайкальск") && text.contains("поддон"))) {
                text = "Moisture-proof wrap needed for Pallet #3 before Zabaikalsk transit"
            }
        }
        else -> {
            if (text.contains("влагозащитная обмотка") || (text.contains("Забайкальск") && text.contains("поддон"))) {
                text = "后贝加尔斯克口岸过境前需对 3 号托盘增加防潮缠膜加固"
            }
        }
    }
    return localizeTrackingLocation(lang, text)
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
