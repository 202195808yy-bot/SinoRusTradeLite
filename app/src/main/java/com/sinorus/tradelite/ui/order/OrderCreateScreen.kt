package com.sinorus.tradelite.ui.order

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.PrimaryBottomButton
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.StatusRed
import com.sinorus.tradelite.core.designsystem.StatusRedSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.ui.TradeAppViewModel

@Composable
fun OrderCreateScreen(
    viewModel: TradeAppViewModel,
    onBack: () -> Unit = {},
    onSubmitted: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val offer = state.selectedOffer ?: state.offers.firstOrNull()
    val sha256 = state.pendingSignatureSha256 ?: ""
    var agreed by remember { mutableStateOf(true) }

    val supplierLabel = offer?.let {
        pickByLang(currentLang, it.supplierCompanyCn, it.supplierCompanyRu, "#${it.supplierCompany}")
    } ?: "—"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, tint = TextMain) }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.order_create_title), color = TextMain, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(supplierLabel, color = TextMuted, style = MaterialTheme.typography.labelSmall, maxLines = 2)
            }
            PillBadge("UC-04/05", BrandBlueSoft, BrandBlue)
        }

        state.errorMessage?.let { err ->
            Surface(shape = RoundedCornerShape(10.dp), color = StatusRedSoft, modifier = Modifier.fillMaxWidth()) {
                Text(pickBilingualMessage(currentLang, err), color = StatusRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.order_supplier_label, supplierLabel), fontWeight = FontWeight.Bold, color = TextMain, modifier = Modifier.weight(1f))
                    PillBadge(stringResource(R.string.order_pep_badge), BrandBlueSoft, BrandBlue)
                }
                if (offer != null) {
                    Text("${offer.incoterms} · MOQ ${offer.moq} · ${stringResource(R.string.lead_days_short, offer.leadDays)} · ${offer.validUntil}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider(color = CardBorder, modifier = Modifier.padding(vertical = 4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.order_total_label), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(
                        text = offer?.let { "${it.price} ${it.currency}" } ?: "—",
                        color = BrandBlue,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // SHA-256 E-Signature preview card (63-FZ PEP)
        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.order_sha256_label), fontWeight = FontWeight.Bold, color = TextMain)
                    PillBadge("SHA-256", StatusGreenSoft, StatusGreen)
                }
                Surface(shape = RoundedCornerShape(8.dp), color = BrandBlueSoft.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = sha256.ifBlank { "—" },
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMain,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = BrandBlueSoft.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        Checkbox(checked = agreed, onCheckedChange = { agreed = it })
                        Text(stringResource(R.string.order_terms_agree), style = MaterialTheme.typography.bodySmall, color = TextMain, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        PrimaryBottomButton(
            text = stringResource(R.string.order_submit_btn),
            enabled = agreed && offer != null && !state.isLoading,
            onClick = {
                if (offer != null) {
                    viewModel.confirmOffer(offer.id, sha256, onOrderCreated = onSubmitted)
                }
            }
        )
        Spacer(Modifier.height(12.dp))
    }
}
