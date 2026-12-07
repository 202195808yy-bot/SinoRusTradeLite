package com.sinorus.tradelite.ui.rfq

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.sinorus.tradelite.core.designsystem.CardWhite
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.PrimaryBottomButton
import com.sinorus.tradelite.core.designsystem.StatusAmber
import com.sinorus.tradelite.core.designsystem.StatusAmberSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted

/** Figure 17: Supplier Offers Comparison Screen with multi-language adaptive rows (UC-04). */
@Composable
fun OfferCompareScreen(onBack: () -> Unit = {}, onConfirmOffer: () -> Unit) {
    var selectedIndex by remember { mutableIntStateOf(0) }
    val offers = listOf(
        Triple(stringResource(R.string.compare_sup_1), "¥ 82 300", stringResource(R.string.compare_meta_1)),
        Triple(stringResource(R.string.compare_sup_2), "¥ 86 400", stringResource(R.string.compare_meta_2)),
        Triple(stringResource(R.string.compare_sup_3), "¥ 88 100", stringResource(R.string.compare_meta_3))
    )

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
                Text(stringResource(R.string.compare_title), color = TextMain, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.compare_sub), color = TextMuted, style = MaterialTheme.typography.labelSmall)
            }
            PillBadge("UC-04", BrandBlueSoft, BrandBlue)
        }

        offers.forEachIndexed { idx, (supplier, price, meta) ->
            val isSelected = selectedIndex == idx
            Card(
                onClick = { selectedIndex = idx },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = if (isSelected) BrandBlueSoft.copy(alpha = 0.35f) else CardWhite),
                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) BrandBlue else CardBorder)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selectedIndex = idx },
                            colors = RadioButtonDefaults.colors(selectedColor = BrandBlue)
                        )
                        Text(supplier, color = TextMain, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (idx == 0) PillBadge(stringResource(R.string.compare_best_badge), BrandBlue, CardWhite)
                    }
                    Text(price, color = BrandBlue, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    PillBadge(meta, StatusAmberSoft, StatusAmber)
                }
            }
        }
        PrimaryBottomButton(text = stringResource(R.string.compare_confirm_btn), onClick = onConfirmOffer)
        Spacer(Modifier.height(12.dp))
    }
}
