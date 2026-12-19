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
    when (lang) {
        "zh" -> cn?.takeIf { it.isNotBlank() } ?: ru?.takeIf { it.isNotBlank() } ?: fallback
        else -> ru?.takeIf { it.isNotBlank() } ?: cn?.takeIf { it.isNotBlank() } ?: fallback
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
    val parts = body.split(" / ", limit = 2)
    val chosen = if (lang.startsWith("zh", ignoreCase = true)) parts[1].trim() else parts[0].trim()
    return "$chosen$suffix"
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
