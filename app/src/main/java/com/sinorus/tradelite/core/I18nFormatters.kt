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
    else -> status ?: "—"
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
