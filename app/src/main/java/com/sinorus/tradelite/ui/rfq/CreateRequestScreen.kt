package com.sinorus.tradelite.ui.rfq

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import com.sinorus.tradelite.core.network.ProductDto
import java.util.Locale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sinorus.tradelite.R
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.formatQtyDisplay
import com.sinorus.tradelite.core.localizedIncotermsChip
import com.sinorus.tradelite.core.localizedIncotermsHint
import com.sinorus.tradelite.core.localizedUnit
import com.sinorus.tradelite.core.pickBilingualMessage
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.designsystem.BrandBlue
import com.sinorus.tradelite.core.designsystem.BrandBlueSoft
import com.sinorus.tradelite.core.designsystem.CardBorder
import com.sinorus.tradelite.core.designsystem.CardWhite
import com.sinorus.tradelite.core.designsystem.CleanWhiteCard
import com.sinorus.tradelite.core.designsystem.PillBadge
import com.sinorus.tradelite.core.designsystem.PrimaryBottomButton
import com.sinorus.tradelite.core.designsystem.StatusGreen
import com.sinorus.tradelite.core.designsystem.StatusGreenSoft
import com.sinorus.tradelite.core.designsystem.StatusRed
import com.sinorus.tradelite.core.designsystem.StatusRedSoft
import com.sinorus.tradelite.core.designsystem.TextMain
import com.sinorus.tradelite.core.designsystem.TextMuted
import com.sinorus.tradelite.ui.TradeAppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import java.time.LocalDate

private object CatalogThumbCache {
    private val cache = LruCache<String, ImageBitmap>(32)
    fun get(url: String): ImageBitmap? = cache.get(url)
    fun put(url: String, bmp: ImageBitmap) { cache.put(url, bmp) }
}

@Composable
private fun ProductThumbImage(url: String, modifier: Modifier = Modifier) {
    var bitmap by remember(url) { mutableStateOf(CatalogThumbCache.get(url)) }
    LaunchedEffect(url) {
        if (url.isBlank() || bitmap != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                URL(url).openStream().use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
        if (loaded != null) {
            CatalogThumbCache.put(url, loaded)
            bitmap = loaded
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(BrandBlueSoft.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(4.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Inventory2,
                contentDescription = null,
                tint = BrandBlue,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun CreateRequestScreen(
    viewModel: TradeAppViewModel,
    onBack: () -> Unit = {},
    onNext: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentLang by LocaleHelper.currentLang.collectAsState()
    val defaultName = stringResource(R.string.rfq_item_default)
    val titleRequiredError = stringResource(R.string.rfq_title_required_error)
    val priceInvalidError = stringResource(R.string.rfq_price_invalid_error)
    val dateInvalidError = stringResource(R.string.rfq_date_invalid_error)
    var itemName by remember(defaultName) { mutableStateOf(defaultName) }
    var category by remember { mutableStateOf("CAT-01-A") }
    var unit by remember { mutableStateOf("kg") }
    var selectedProductId by remember { mutableStateOf<Long?>(null) }
    var previewProduct by remember { mutableStateOf<ProductDto?>(null) }
    var selectedParentCat by remember { mutableStateOf("ALL") }
    var selectedSubCat by remember { mutableStateOf("ALL") }
    var incoterms by remember { mutableStateOf("CIF") }
    var currency by remember { mutableStateOf("CNY") }
    var targetPrice by remember { mutableStateOf("75000.00") }
    var shipDate by remember { mutableStateOf(LocalDate.now().plusDays(14).toString()) }
    var range by remember { mutableStateOf(500f..2500f) }
    var localError by remember { mutableStateOf<String?>(null) }

    fun currencySymbol(cur: String): String = when (cur.uppercase()) {
        "RUB" -> "₽"
        "USD" -> "$"
        else -> "¥"
    }

    fun applyProductToForm(prod: ProductDto) {
        val label = pickByLang(currentLang, prod.titleCn, prod.titleRu, prod.titleRu)
        selectedProductId = prod.id
        itemName = label
        category = prod.categoryCode.ifBlank { "CAT-01-A" }
        unit = prod.unit.ifBlank { "kg" }
        val moqNum = prod.moq.toDoubleOrNull()
        val moqFloat = moqNum?.toFloat()?.coerceIn(100f, 4500f)
        if (moqFloat != null) {
            range = moqFloat..(moqFloat * 2f).coerceAtMost(5000f).coerceAtLeast(moqFloat)
        }
        val refP = prod.refPrice?.toDoubleOrNull()
        if (refP != null && refP > 0.0) {
            currency = prod.refCurrency.ifBlank { "CNY" }
            val baseQty = moqNum ?: range.start.toDouble()
            targetPrice = String.format(Locale.US, "%.2f", refP * baseQty)
        }
        localError = null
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
            val parentCategories = uiState.catalog
                .map { prod ->
                    val pCode = prod.parentCategoryCode.ifBlank { prod.categoryCode }
                    val pName = pickByLang(
                        currentLang,
                        prod.parentCategoryNameCn.ifBlank { prod.categoryNameCn },
                        prod.parentCategoryNameRu.ifBlank { prod.categoryNameRu },
                        pCode
                    )
                    pCode to pName
                }
                .distinctBy { it.first }

            val byParent = if (selectedParentCat == "ALL") uiState.catalog else {
                uiState.catalog.filter { (it.parentCategoryCode.ifBlank { it.categoryCode }) == selectedParentCat }
            }

            val subCategories = byParent
                .filter { it.parentCategoryCode.isNotBlank() && it.categoryCode != it.parentCategoryCode }
                .map { prod ->
                    prod.categoryCode to pickByLang(currentLang, prod.categoryNameCn, prod.categoryNameRu, prod.categoryCode)
                }
                .distinctBy { it.first }

            val visibleProducts = if (selectedSubCat == "ALL") byParent else {
                byParent.filter { it.categoryCode == selectedSubCat }
            }

            CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.rfq_catalog_pick_title),
                        color = BrandBlue,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    // Level 1: Parent categories
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedParentCat == "ALL",
                            onClick = {
                                selectedParentCat = "ALL"
                                selectedSubCat = "ALL"
                            },
                            label = { Text(stringResource(R.string.status_all), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        )
                        parentCategories.forEach { (code, name) ->
                            FilterChip(
                                selected = selectedParentCat == code,
                                onClick = {
                                    selectedParentCat = code
                                    selectedSubCat = "ALL"
                                },
                                label = { Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                    // Level 2: Subcategories inside selected parent
                    if (selectedParentCat != "ALL" && subCategories.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedSubCat == "ALL",
                                onClick = { selectedSubCat = "ALL" },
                                label = { Text(stringResource(R.string.status_all), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                            )
                            subCategories.forEach { (scode, sname) ->
                                FilterChip(
                                    selected = selectedSubCat == scode,
                                    onClick = { selectedSubCat = scode },
                                    label = { Text(sname, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    }
                    // Rich product cards with tap-to-zoom thumbnail, reference price, lead time, quality badge & supplier
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        visibleProducts.forEach { prod ->
                            val isPicked = selectedProductId == prod.id
                            val label = pickByLang(currentLang, prod.titleCn, prod.titleRu, prod.titleRu)
                            val specText = pickByLang(currentLang, prod.specsCn, prod.specsRu, "")
                            val subName = pickByLang(currentLang, prod.categoryNameCn, prod.categoryNameRu, prod.categoryCode)
                            val supplierName = pickByLang(currentLang, prod.supplierNameCn, prod.supplierNameRu, "")
                            val unitDisp = localizedUnit(currentLang, prod.unit)
                            val moqPrefix = when (currentLang) {
                                "zh" -> "起订"
                                "ru" -> "Мин."
                                else -> "MOQ"
                            }
                            val moqText = "$moqPrefix ${formatQtyDisplay(prod.moq)} $unitDisp"
                            val priceText = prod.refPrice?.takeIf { it.isNotBlank() }?.let {
                                "${currencySymbol(prod.refCurrency)}$it / $unitDisp"
                            }
                            val leadText = prod.leadDays?.let { d ->
                                when (currentLang) {
                                    "zh" -> "交期 ${d}天"
                                    "ru" -> "${d} дн."
                                    else -> "${d}d"
                                }
                            }
                            Card(
                                onClick = { applyProductToForm(prod) },
                                modifier = Modifier.width(240.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = if (isPicked) BrandBlueSoft.copy(alpha = 0.25f) else CardWhite),
                                border = BorderStroke(if (isPicked) 2.dp else 1.dp, if (isPicked) BrandBlue else CardBorder)
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.fillMaxWidth().height(112.dp)) {
                                        ProductThumbImage(url = prod.photoUrl, modifier = Modifier.fillMaxSize())
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = CardWhite.copy(alpha = 0.92f),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                                .clickable { previewProduct = prod }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(Icons.Outlined.ZoomIn, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
                                                Text(
                                                    text = when (currentLang) {
                                                        "zh" -> "大图"
                                                        "ru" -> "Фото"
                                                        else -> "Zoom"
                                                    },
                                                    color = BrandBlue,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                    Text(label, color = TextMain, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (prod.qualityGrade.isNotBlank()) {
                                        PillBadge(prod.qualityGrade, StatusGreenSoft, StatusGreen)
                                    }
                                    if (priceText != null || leadText != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (priceText != null) {
                                                Text(priceText, color = BrandBlue, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            }
                                            if (leadText != null) {
                                                PillBadge(leadText, BrandBlueSoft, BrandBlue)
                                            }
                                        }
                                    }
                                    if (specText.isNotBlank()) {
                                        Text(specText, color = TextMuted, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text("$subName · HS ${prod.hsCode}", color = BrandBlue, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    HorizontalDivider(color = CardBorder)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(moqText, color = TextMain, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        if (supplierName.isNotBlank()) {
                                            Text(
                                                supplierName,
                                                color = TextMuted,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(start = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        (localError ?: uiState.errorMessage)?.let { err ->
            Surface(shape = RoundedCornerShape(10.dp), color = StatusRedSoft, modifier = Modifier.fillMaxWidth()) {
                Text(pickBilingualMessage(currentLang, err), color = StatusRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }

        CleanWhiteCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = itemName, onValueChange = { itemName = it; localError = null }, label = { Text(stringResource(R.string.rfq_item_label)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(stringResource(R.string.order_cat_label)) }, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.rfq_qty_range, range.start.toInt(), range.endInclusive.toInt(), localizedUnit(currentLang, unit)), color = BrandBlue, fontWeight = FontWeight.Bold)
                RangeSlider(value = range, onValueChange = { range = it }, valueRange = 100f..5000f)
                OutlinedTextField(value = targetPrice, onValueChange = { targetPrice = it; localError = null }, label = { Text(stringResource(R.string.rfq_target_price_label, currency)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.rfq_currency_label), style = MaterialTheme.typography.labelMedium, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("CNY", "RUB", "USD").forEach { cur ->
                        FilterChip(selected = currency == cur, onClick = { currency = cur }, label = { Text(cur, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) })
                    }
                }
                Text(stringResource(R.string.rfq_incoterms_label), style = MaterialTheme.typography.labelMedium, color = TextMuted)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CIF", "FOB", "EXW", "DAP", "DDP").forEach { term ->
                        FilterChip(
                            selected = incoterms == term,
                            onClick = { incoterms = term },
                            label = { Text(localizedIncotermsChip(currentLang, term), style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                        )
                    }
                }
                val incotermsHint = localizedIncotermsHint(currentLang, incoterms)
                if (incotermsHint.isNotBlank()) {
                    Text(incotermsHint, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                OutlinedTextField(value = shipDate, onValueChange = { shipDate = it; localError = null }, label = { Text(stringResource(R.string.order_ship_date_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())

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
            text = if (uiState.isLoading) stringResource(R.string.connecting_label) else stringResource(R.string.rfq_next_btn),
            enabled = !uiState.isLoading,
            onClick = {
                if (itemName.isBlank()) {
                    localError = titleRequiredError
                    return@PrimaryBottomButton
                }
                val trimmedPrice = targetPrice.trim()
                if (trimmedPrice.isNotEmpty()) {
                    val parsedPrice = trimmedPrice.toDoubleOrNull()
                    if (parsedPrice == null || parsedPrice <= 0.0) {
                        localError = priceInvalidError
                        return@PrimaryBottomButton
                    }
                }
                val trimmedDate = shipDate.trim()
                if (trimmedDate.isNotEmpty()) {
                    val validDate = runCatching { LocalDate.parse(trimmedDate) }.isSuccess
                    if (!validDate) {
                        localError = dateInvalidError
                        return@PrimaryBottomButton
                    }
                }
                localError = null
                viewModel.createRequest(
                    title = itemName.trim(),
                    categoryCode = category.ifBlank { "CAT-01-A" },
                    qty = "${range.endInclusive.toInt()}.000",
                    qtyMin = "${range.start.toInt()}.000",
                    qtyMax = "${range.endInclusive.toInt()}.000",
                    unit = unit,
                    targetPrice = trimmedPrice.ifEmpty { null },
                    currency = currency,
                    incoterms = incoterms.ifBlank { "CIF" },
                    deadline = trimmedDate.ifEmpty { null },
                    onDone = onNext
                )
            }
        )
        Spacer(Modifier.height(12.dp))
    }

    previewProduct?.let { prod ->
        val pTitle = pickByLang(currentLang, prod.titleCn, prod.titleRu, prod.titleRu)
        val pSub = if (currentLang == "zh") prod.titleRu else prod.titleCn
        val pSpecs = pickByLang(currentLang, prod.specsCn, prod.specsRu, "")
        val pCat = buildString {
            val parentName = pickByLang(currentLang, prod.parentCategoryNameCn, prod.parentCategoryNameRu, "")
            val childName = pickByLang(currentLang, prod.categoryNameCn, prod.categoryNameRu, prod.categoryCode)
            if (parentName.isNotBlank() && parentName != childName) append("$parentName / ")
            append(childName)
        }
        val pSupplier = pickByLang(currentLang, prod.supplierNameCn, prod.supplierNameRu, "—")
        val pUnit = localizedUnit(currentLang, prod.unit)
        val pPrice = prod.refPrice?.takeIf { it.isNotBlank() }?.let { "${currencySymbol(prod.refCurrency)}$it / $pUnit" } ?: "—"
        val pLead = prod.leadDays?.let { d ->
            when (currentLang) {
                "zh" -> "$d 天"
                "ru" -> "$d дн."
                else -> "${d}d"
            }
        } ?: "—"
        val pMoq = "${formatQtyDisplay(prod.moq)} $pUnit"

        Dialog(onDismissRequest = { previewProduct = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandBlueSoft.copy(alpha = 0.25f))
                    ) {
                        ProductThumbImage(url = prod.photoUrl, modifier = Modifier.fillMaxSize())
                    }
                    Text(pTitle, color = TextMain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (prod.qualityGrade.isNotBlank()) {
                        PillBadge(prod.qualityGrade, StatusGreenSoft, StatusGreen)
                    }
                    if (pSub.isNotBlank() && pSub != pTitle) {
                        Text(pSub, color = TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    if (pSpecs.isNotBlank()) {
                        Text(pSpecs, color = TextMain, style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider(color = CardBorder)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = when (currentLang) { "zh" -> "参考单价"; "ru" -> "Ориент. цена"; else -> "Ref. Price" },
                                color = TextMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(pPrice, color = BrandBlue, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = when (currentLang) { "zh" -> "最小起订量"; "ru" -> "Мин. заказ"; else -> "MOQ" },
                                color = TextMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(pMoq, color = TextMain, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = when (currentLang) { "zh" -> "常规交期"; "ru" -> "Срок"; else -> "Lead Time" },
                                color = TextMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(pLead, color = TextMain, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = when (currentLang) { "zh" -> "HS 编码"; "ru" -> "Код ТН ВЭД"; else -> "HS Code" },
                                color = TextMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(prod.hsCode.ifBlank { "—" }, color = BrandBlue, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(
                        text = "${when (currentLang) { "zh" -> "分类"; "ru" -> "Категория"; else -> "Category" }}: $pCat",
                        color = TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = "${when (currentLang) { "zh" -> "供应商"; "ru" -> "Поставщик"; else -> "Supplier" }}: $pSupplier",
                        color = TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { previewProduct = null }) {
                            Text(when (currentLang) { "zh" -> "关闭"; "ru" -> "Закрыть"; else -> "Close" })
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = {
                            applyProductToForm(prod)
                            previewProduct = null
                        }) {
                            Text(when (currentLang) { "zh" -> "选择并填入询价"; "ru" -> "Выбрать для RFQ"; else -> "Use for RFQ" })
                        }
                    }
                }
            }
        }
    }
}
