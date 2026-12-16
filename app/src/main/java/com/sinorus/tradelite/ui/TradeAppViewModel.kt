package com.sinorus.tradelite.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinorus.tradelite.core.data.TradeRepository
import com.sinorus.tradelite.core.database.SyncLogEntity
import com.sinorus.tradelite.core.network.DashboardSummaryDto
import com.sinorus.tradelite.core.network.DocumentDto
import com.sinorus.tradelite.core.network.IncidentDto
import com.sinorus.tradelite.core.network.MessageThreadDto
import com.sinorus.tradelite.core.network.OfferDto
import com.sinorus.tradelite.core.network.OrderDto
import com.sinorus.tradelite.core.network.OrganizationDto
import com.sinorus.tradelite.core.network.PaymentDto
import com.sinorus.tradelite.core.network.ProductDto
import com.sinorus.tradelite.core.network.RequestDto
import com.sinorus.tradelite.core.network.ShipmentDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TradeUiState(
    val isLoading: Boolean = false,
    val isOnline: Boolean = true,
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
    val dashboard: DashboardSummaryDto = DashboardSummaryDto(),
    val catalog: List<ProductDto> = emptyList(),
    val requests: List<RequestDto> = emptyList(),
    val activeRequestId: Long? = null,
    val offers: List<OfferDto> = emptyList(),
    val selectedOffer: OfferDto? = null,
    val pendingSignatureSha256: String? = null,
    val lastSignatureSha256: String? = null,
    val orders: List<OrderDto> = emptyList(),
    val selectedOrderId: Long? = null,
    val incidents: List<IncidentDto> = emptyList(),
    val shipments: List<ShipmentDto> = emptyList(),
    val documents: List<DocumentDto> = emptyList(),
    val payments: List<PaymentDto> = emptyList(),
    val threads: List<MessageThreadDto> = emptyList(),
    val organizations: List<OrganizationDto> = emptyList(),
    val permissions: List<String> = emptyList()
)

@HiltViewModel
class TradeAppViewModel @Inject constructor(
    private val repo: TradeRepository
) : ViewModel() {

    val sessionFlow = repo.sessionFlow
    val baseUrlFlow = repo.baseUrlFlow
    val syncQueueFlow: StateFlow<List<SyncLogEntity>> = repo.syncQueueFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(TradeUiState())
    val uiState: StateFlow<TradeUiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    fun setBaseUrl(url: String) {
        repo.setBaseUrl(url)
        refreshAll()
    }

    fun logout() {
        repo.logout()
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val dashRes = repo.fetchDashboard()
            val catRes = repo.fetchCatalog()
            val reqRes = repo.fetchRequests()
            val ordRes = repo.fetchOrders()
            val incRes = repo.fetchIncidents()
            val shipRes = repo.fetchShipments()
            val docRes = repo.fetchDocuments()
            val payRes = repo.fetchPayments()
            val thrRes = repo.fetchThreads()
            val orgRes = repo.fetchOrganizations()

            val requests = reqRes.getOrDefault(_uiState.value.requests)
            val openRfq = requests.firstOrNull { it.status != "confirmed" } ?: requests.firstOrNull()
            val offers = if (openRfq != null) {
                repo.compareOffers(openRfq.id).getOrDefault(_uiState.value.offers)
            } else emptyList()

            val anyOk = dashRes.isSuccess || ordRes.isSuccess || reqRes.isSuccess
            val errMsg = if (!anyOk) dashRes.exceptionOrNull()?.message else null
            val orgData = orgRes.getOrNull()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    isOnline = anyOk,
                    errorMessage = errMsg,
                    dashboard = dashRes.getOrDefault(it.dashboard),
                    catalog = catRes.getOrDefault(it.catalog),
                    requests = requests,
                    activeRequestId = openRfq?.id,
                    offers = offers,
                    orders = ordRes.getOrDefault(it.orders),
                    incidents = incRes.getOrDefault(it.incidents),
                    shipments = shipRes.getOrDefault(it.shipments),
                    documents = docRes.getOrDefault(it.documents),
                    payments = payRes.getOrDefault(it.payments),
                    threads = thrRes.getOrDefault(it.threads),
                    organizations = orgData?.organizations ?: it.organizations,
                    permissions = orgData?.permissions ?: it.permissions
                )
            }
        }
    }

    fun selectRequest(requestId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(activeRequestId = requestId, isLoading = true, errorMessage = null) }
            val offers = repo.compareOffers(requestId).getOrDefault(emptyList())
            _uiState.update { it.copy(isLoading = false, offers = offers, activeRequestId = requestId) }
        }
    }

    fun submitOffer(
        requestId: Long,
        price: String,
        moq: String,
        leadDays: Int,
        incoterms: String,
        validUntil: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val res = repo.createOffer(
                requestId = requestId,
                price = price,
                currency = "CNY",
                moq = moq,
                leadDays = leadDays,
                incoterms = incoterms,
                validUntil = validUntil
            )
            res.onSuccess {
                val offers = repo.compareOffers(requestId).getOrDefault(_uiState.value.offers)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        offers = offers,
                        bannerMessage = "Offer submitted / 报价单已提交 (${it.activeRequestId ?: requestId})"
                    )
                }
                refreshAll()
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
            }
        }
    }

    fun switchOrganization(companyId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, bannerMessage = null) }
            repo.switchOrganization(companyId)
                .onSuccess { (_, detail) ->
                    _uiState.update { it.copy(bannerMessage = detail) }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Switch organization failed") }
                }
        }
    }

    fun createRequest(
        title: String,
        categoryCode: String,
        qty: String,
        unit: String,
        targetPrice: String?,
        currency: String,
        incoterms: String,
        deadline: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.createRequest(title, categoryCode, qty, unit, targetPrice, currency, incoterms, deadline)
                .onSuccess { created ->
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "RFQ ${created.number} created on Django API") }
                    refreshAll()
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "Saved to offline queue (${err.message})") }
                    onDone()
                }
        }
    }

    fun selectOfferForSigning(offer: OfferDto) {
        val sup = offer.supplierCompanyRu ?: offer.supplierCompanyCn ?: "Supplier-${offer.supplierCompany}"
        val digest = repo.computeOrderSignatureSha256(offer.id, sup, offer.price, offer.currency)
        _uiState.update {
            it.copy(
                selectedOffer = offer,
                pendingSignatureSha256 = digest,
                errorMessage = null
            )
        }
    }

    fun confirmOffer(offerId: Long, signatureSha256: String, onOrderCreated: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.confirmOffer(offerId, signatureSha256)
                .onSuccess { order ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            lastSignatureSha256 = signatureSha256,
                            bannerMessage = "Order ${order.number} signed (SHA-256 ${signatureSha256.take(12)})"
                        )
                    }
                    refreshAll()
                    onOrderCreated()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun selectOrder(orderId: Long) {
        _uiState.update { it.copy(selectedOrderId = orderId) }
    }

    fun completeStage(
        orderId: Long,
        orderNumber: String,
        stageCode: String,
        actualDate: String? = null,
        note: String = "",
        photoUrl: String = ""
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.completeStage(orderId, orderNumber, stageCode, actualDate, note, photoUrl)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "Этап $stageCode выполнен / 阶段 $stageCode 已完成") }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun createShipment(
        orderId: Long,
        vehicleNo: String,
        trackingNo: String?,
        departureDate: String?,
        shippedQty: String,
        docRef: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.createShipment(orderId, vehicleNo, trackingNo, departureDate, shippedQty, docRef)
                .onSuccess { shp ->
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "Партия ${shp.number} отгружена / 批次 ${shp.number} 已发货") }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun reportIncident(
        orderId: Long,
        incidentType: String,
        description: String,
        photoUrl: String,
        affectedItem: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.createIncident(orderId, incidentType, description, photoUrl, affectedItem)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "Инцидент зарегистрирован / 异常事件已登记并通知负责人") }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun addTrackingEvent(shipmentId: Long, orderNumber: String, location: String, statusCode: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.addTrackingEvent(shipmentId, orderNumber, location, statusCode)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "Tracking event recorded") }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "Queued offline: ${err.message}") }
                }
        }
    }

    fun recordBarcodeScan(barcode: String, onDone: () -> Unit) {
        val orderNo = _uiState.value.orders.firstOrNull()?.number ?: "TR-2026-0418"
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repo.recordBarcodeScan(barcode, orderNo)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isLoading = false, bannerMessage = msg) }
                    refreshAll()
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "Queued offline: ${err.message}") }
                    onDone()
                }
        }
    }

    fun uploadDocument(orderId: Long, orderNumber: String, typeId: Long, fileName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repo.uploadDocumentRecord(orderId, orderNumber, typeId, fileName)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "Document $fileName uploaded (SHA-256)") }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "Queued offline: ${err.message}") }
                }
        }
    }

    fun confirmPayment(paymentId: Long, orderNumber: String, bankRef: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repo.confirmPayment(paymentId, orderNumber, bankRef)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "Payment confirmed ($bankRef)") }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "Queued offline: ${err.message}") }
                }
        }
    }

    fun sendMessage(threadId: Long, text: String, srcLang: String = "ru-RU", dstLang: String = "zh-CN") {
        if (text.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repo.sendMessage(threadId, text.trim(), srcLang, dstLang)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "Message sent & translated") }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, bannerMessage = "Queued offline: ${err.message}") }
                }
        }
    }

    fun enqueueDemoOfflineOp() {
        viewModelScope.launch {
            val orderNo = _uiState.value.orders.firstOrNull()?.number ?: "TR-2026-0418"
            repo.enqueueOffline(
                entity = "order_stages",
                orderNumber = orderNo,
                operation = "update",
                summary = "Checkpoint scan at Zabaikalsk (offline queue test)"
            )
            _uiState.update { it.copy(bannerMessage = "Added operation to Room sync_log") }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.syncPendingNow()
                .onSuccess { count ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isOnline = true,
                            bannerMessage = "Batch sync complete: $count applied"
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isOnline = false,
                            errorMessage = "Sync failed: ${err.message}"
                        )
                    }
                }
        }
    }
}
