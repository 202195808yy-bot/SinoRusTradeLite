package com.sinorus.tradelite.ui.order

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.PrimaryBottomButton
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted

/** Figures 18–20: Order Confirmation Screen with pure i18n and adaptive layout (¥ 82 300). */
@Composable
fun OrderCreateScreen(onBack: () -> Unit = {}, onSubmitted: () -> Unit) {
    val defaultCat = stringResource(R.string.order_cat_default)
    var category by remember(defaultCat) { mutableStateOf(defaultCat) }
    var shipDate by remember { mutableStateOf("2026-11-15") }
    var qtyRange by remember { mutableStateOf(500f..2500f) }
    var agreed by remember { mutableStateOf(true) }
    var showCatDialog by remember { mutableStateOf(false) }

    val categories = listOf(
        defaultCat,
        "CAT-02 · Food & Agro",
        "CAT-03 · Construction Materials",
        "CAT-04 · Industrial Electronics",
        "CAT-05 · Cross-Border Logistics"
    )

    if (showCatDialog) {
        AlertDialog(
            onDismissRequest = { showCatDialog = false },
            title = { Text(stringResource(R.string.order_cat_label), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { cat ->
                        Text(
                            text = cat,
                            color = TextMain,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    category = cat
                                    showCatDialog = false
                                }
                                .padding(vertical = 8.dp)
                        )
                        HorizontalDivider(color = CardBorder)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCatDialog = false }) { Text("OK") } }
        )
    }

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
                Text(stringResource(R.string.order_sub), color = TextMuted, style = MaterialTheme.typography.labelSmall, maxLines = 2)
            }
            PillBadge("UC-04/05", BrandBlueSoft, BrandBlue)
        }

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(stringResource(R.string.order_cat_label)) },
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().clickable { showCatDialog = true }
                )
                TextButton(onClick = { showCatDialog = true }) { Text(stringResource(R.string.order_pick_cat)) }
                Text(stringResource(R.string.order_qty_label, qtyRange.start.toInt(), qtyRange.endInclusive.toInt()), color = BrandBlue, fontWeight = FontWeight.SemiBold)
                RangeSlider(value = qtyRange, onValueChange = { qtyRange = it }, valueRange = 100f..3000f)
                OutlinedTextField(value = shipDate, onValueChange = { shipDate = it }, label = { Text(stringResource(R.string.order_ship_date_label)) }, modifier = Modifier.fillMaxWidth())
                Surface(shape = RoundedCornerShape(10.dp), color = BrandBlueSoft.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        Checkbox(checked = agreed, onCheckedChange = { agreed = it })
                        Text(stringResource(R.string.order_terms_agree), style = MaterialTheme.typography.bodySmall, color = TextMain, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("TR-2026-0418", fontWeight = FontWeight.Bold, color = TextMain)
                    PillBadge(stringResource(R.string.order_pep_badge), BrandBlueSoft, BrandBlue)
                }
                Text(category, color = TextMuted, style = MaterialTheme.typography.bodySmall)
                Text("FOB Dalian · $shipDate", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                HorizontalDivider(color = CardBorder, modifier = Modifier.padding(vertical = 4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.order_total_label), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("¥ 82 300", color = BrandBlue, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        PrimaryBottomButton(text = stringResource(R.string.order_submit_btn), enabled = agreed, onClick = onSubmitted)
        Spacer(Modifier.height(12.dp))
    }
}
