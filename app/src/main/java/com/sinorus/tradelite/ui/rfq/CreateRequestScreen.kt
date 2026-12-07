package com.sinorus.tradelite.ui.rfq

import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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

/** Figure 16: Create RFQ Screen with pure ZH/RU/EN i18n and adaptive multi-language layout (UC-03). */
@Composable
fun CreateRequestScreen(onBack: () -> Unit = {}, onNext: () -> Unit) {
    val defaultName = stringResource(R.string.rfq_item_default)
    val defaultCat = stringResource(R.string.order_cat_default)
    val defaultInco = stringResource(R.string.rfq_incoterms_default)
    var itemName by remember(defaultName) { mutableStateOf(defaultName) }
    var category by remember(defaultCat) { mutableStateOf(defaultCat) }
    var incoterms by remember(defaultInco) { mutableStateOf(defaultInco) }
    var shipDate by remember { mutableStateOf("2026-11-15") }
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
            PillBadge("RFQ", BrandBlueSoft, BrandBlue)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.weight(1f).height(4.dp).background(BrandBlue, RoundedCornerShape(2.dp)))
            Box(Modifier.weight(1f).height(4.dp).background(CardBorder, RoundedCornerShape(2.dp)))
            Box(Modifier.weight(1f).height(4.dp).background(CardBorder, RoundedCornerShape(2.dp)))
        }

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text(stringResource(R.string.rfq_item_label)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(stringResource(R.string.order_cat_label)) }, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.rfq_qty_range, range.start.toInt(), range.endInclusive.toInt()), color = BrandBlue, fontWeight = FontWeight.Bold)
                RangeSlider(value = range, onValueChange = { range = it }, valueRange = 100f..5000f)
                OutlinedTextField(value = incoterms, onValueChange = { incoterms = it }, label = { Text(stringResource(R.string.rfq_incoterms_label)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = shipDate, onValueChange = { shipDate = it }, label = { Text(stringResource(R.string.order_ship_date_label)) }, modifier = Modifier.fillMaxWidth())

                Surface(shape = RoundedCornerShape(10.dp), color = BrandBlueSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.rfq_translate_banner),
                        color = BrandBlue,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(stringResource(R.string.rfq_draft_hint), color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
        PrimaryBottomButton(text = stringResource(R.string.rfq_next_btn), onClick = onNext)
        Spacer(Modifier.height(12.dp))
    }
}
