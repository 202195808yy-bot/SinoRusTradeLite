package com.sinorus.tradelite.ui.rfq

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.PrimaryBottomButton
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.ui.TradeAppViewModel

@Composable
fun CreateRequestScreen(
    viewModel: TradeAppViewModel,
    onBack: () -> Unit = {},
    onNext: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val defaultName = stringResource(R.string.rfq_item_default)
    val defaultInco = stringResource(R.string.rfq_incoterms_default)
    var itemName by remember(defaultName) { mutableStateOf(defaultName) }
    var category by remember { mutableStateOf("TEXTILE_RAW") }
    var unit by remember { mutableStateOf("kg") }
    var selectedProductId by remember { mutableStateOf<Long?>(null) }
    var incoterms by remember(defaultInco) { mutableStateOf(defaultInco.take(8)) }
    var targetPrice by remember { mutableStateOf("75000.00") }
    var shipDate by remember { mutableStateOf("2026-12-30") }
    var range by remember { mutableStateOf(500f..2500f) }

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
                Text(stringResource(R.string.rfq_title), color = TextMain, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.rfq_step_sub), color = TextMuted, style = MaterialTheme.typography.labelSmall, maxLines = 2)
            }
            PillBadge("UC-03", BrandBlueSoft, BrandBlue)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.weight(1f).height(4.dp).background(BrandBlue, RoundedCornerShape(2.dp)))
            Box(Modifier.weight(1f).height(4.dp).background(CardBorder, RoundedCornerShape(2.dp)))
            Box(Modifier.weight(1f).height(4.dp).background(CardBorder, RoundedCornerShape(2.dp)))
        }

        if (uiState.catalog.isNotEmpty()) {
            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.rfq_catalog_pick_title),
                        color = BrandBlue,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.catalog.forEach { prod ->
                            val label = pickByLang(currentLang, prod.titleCn, prod.titleRu, prod.titleRu)
                            FilterChip(
                                selected = selectedProductId == prod.id,
                                onClick = {
                                    selectedProductId = prod.id
                                    itemName = label
                                    category = prod.categoryCode.ifBlank { "TEXTILE_RAW" }
                                    unit = prod.unit.ifBlank { "kg" }
                                },
                                label = { Text("$label (${prod.hsCode})", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text(stringResource(R.string.rfq_item_label)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(stringResource(R.string.order_cat_label)) }, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.rfq_qty_range, range.start.toInt(), range.endInclusive.toInt()), color = BrandBlue, fontWeight = FontWeight.Bold)
                RangeSlider(value = range, onValueChange = { range = it }, valueRange = 100f..5000f)
                OutlinedTextField(value = targetPrice, onValueChange = { targetPrice = it }, label = { Text(stringResource(R.string.rfq_target_price_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = incoterms, onValueChange = { incoterms = it.take(8) }, label = { Text(stringResource(R.string.rfq_incoterms_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = shipDate, onValueChange = { shipDate = it }, label = { Text(stringResource(R.string.order_ship_date_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Surface(shape = RoundedCornerShape(10.dp), color = BrandBlueSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.rfq_translate_banner),
                        color = BrandBlue,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
        PrimaryBottomButton(
            text = stringResource(R.string.rfq_next_btn),
            onClick = {
                viewModel.createRequest(
                    title = itemName,
                    categoryCode = category.ifBlank { "TEXTILE_RAW" },
                    qty = "${range.endInclusive.toInt()}.000",
                    unit = unit,
                    targetPrice = targetPrice.ifBlank { null },
                    currency = "CNY",
                    incoterms = incoterms.ifBlank { "CIF" },
                    deadline = shipDate.ifBlank { null },
                    onDone = onNext
                )
            }
        )
        Spacer(Modifier.height(12.dp))
    }
}
