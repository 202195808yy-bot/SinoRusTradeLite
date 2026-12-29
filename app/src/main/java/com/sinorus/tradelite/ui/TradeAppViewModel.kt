package com.sinorus.tradelite.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.data.TradeRepository
import com.sinorus.tradelite.core.localizeThrowable
import com.sinorus.tradelite.core.needsDynamicTranslation
import com.sinorus.tradelite.core.database.SyncLogEntity
import com.sinorus.tradelite.core.network.DashboardSummaryDto
import com.sinorus.tradelite.core.network.FxRatesDto
import com.sinorus.tradelite.core.network.DocumentCompletenessDto
import com.sinorus.tradelite.core.network.DocumentDto
import com.sinorus.tradelite.core.network.DocumentTypeDto
import com.sinorus.tradelite.core.network.ScanResolveResponseDto
import com.sinorus.tradelite.core.network.IncidentDto
import com.sinorus.tradelite.core.network.MessageDto
import com.sinorus.tradelite.core.network.MessageThreadDto
import com.sinorus.tradelite.core.translate.ChatTranslator
import com.sinorus.tradelite.core.network.OfferDto
import com.sinorus.tradelite.core.network.OrderDto
import com.sinorus.tradelite.core.network.OrganizationDto
import com.sinorus.tradelite.core.network.PaymentDto
import com.sinorus.tradelite.core.network.ProductDto
import com.sinorus.tradelite.core.network.RequestDto
import com.sinorus.tradelite.core.network.ShipmentDto
import com.sinorus.tradelite.core.network.TradeWebSocketClient
import com.sinorus.tradelite.core.network.WsConnectionState
import com.sinorus.tradelite.core.network.WsTradeEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TradeUiState(
    val isLoading: Boolean = false,
    val isManualRefreshing: Boolean = false,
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
    val documentTypes: List<DocumentTypeDto> = emptyList(),
    val completeness: DocumentCompletenessDto? = null,
    val selectedDocOrderId: Long? = null,
    val selectedPaymentOrderId: Long? = null,
    val pendingChatOrderId: Long? = null,
    val lastScanResult: ScanResolveResponseDto? = null,
    val payments: List<PaymentDto> = emptyList(),
    val threads: List<MessageThreadDto> = emptyList(),
    val readWatermarks: Map<Long, Long> = emptyMap(),
    val clientTranslations: Map<Long, String> = emptyMap(),
    val dynamicTranslations: Map<String, String> = emptyMap(),
    val organizations: List<OrganizationDto> = emptyList(),
    val permissions: List<String> = emptyList(),
    val fxRates: FxRatesDto = FxRatesDto()
)

data class PushDeepLink(
    val orderId: Long?,
    val ntype: String,
    val ts: Long = System.currentTimeMillis()
)

data class InAppAlertPopup(
    val id: Long,
    val title: String,
    val body: String,
    val orderId: Long?,
    val ntype: String
)

@HiltViewModel
class TradeAppViewModel @Inject constructor(
    private val repo: TradeRepository,
    private val wsClient: TradeWebSocketClient,
    private val pushManager: com.sinorus.tradelite.core.push.TradePushManager,
    private val chatTranslator: ChatTranslator
) : ViewModel() {

    val sessionFlow = repo.sessionFlow
    val baseUrlFlow = repo.baseUrlFlow
    val wsStateFlow: StateFlow<WsConnectionState> = wsClient.state
    val pushStatusFlow = pushManager.statusFlow
    private val _pendingPushNav = MutableStateFlow<PushDeepLink?>(null)
    val pendingPushNav: StateFlow<PushDeepLink?> = _pendingPushNav.asStateFlow()
    private val _inAppPopup = MutableStateFlow<InAppAlertPopup?>(null)
    val inAppPopup: StateFlow<InAppAlertPopup?> = _inAppPopup.asStateFlow()
    val syncQueueFlow: StateFlow<List<SyncLogEntity>> = repo.syncQueueFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(
        TradeUiState(
            readWatermarks = repo.sessionFlow.value?.let { repo.getChatReadWatermarks(it.userId) } ?: emptyMap()
        )
    )
    val uiState: StateFlow<TradeUiState> = _uiState.asStateFlow()

    private var bannerAutoDismissJob: Job? = null
    private var errorAutoDismissJob: Job? = null
    private var popupAutoDismissJob: Job? = null
    private val translatingMsgIds = java.util.Collections.synchronizedSet(mutableSetOf<Long>())
    private val translatingDynamicKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val notifiedMessageIds = java.util.Collections.synchronizedSet(mutableSetOf<Long>())
    @Volatile
    private var hasBaselineThreads: Boolean = false
    @Volatile
    private var isChatTabActive: Boolean = false
    @Volatile
    private var activeChatOrderId: Long? = null
    private var lastRefreshedAtMs: Long = 0L
    private var hasLoadedOnce: Boolean = false

    init {
        viewModelScope.launch {
            _uiState.map { it.bannerMessage }.distinctUntilChanged().collect { msg ->
                bannerAutoDismissJob?.cancel()
                if (!msg.isNullOrBlank()) {
                    bannerAutoDismissJob = viewModelScope.launch {
                        delay(3500L)
                        _uiState.update { state ->
                            if (state.bannerMessage == msg) state.copy(bannerMessage = null) else state
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            _uiState.map { it.errorMessage }.distinctUntilChanged().collect { err ->
                errorAutoDismissJob?.cancel()
                if (!err.isNullOrBlank()) {
                    errorAutoDismissJob = viewModelScope.launch {
                        delay(5000L)
                        _uiState.update { state ->
                            if (state.errorMessage == err) state.copy(errorMessage = null) else state
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            repo.sessionFlow.collect { session ->
                if (session != null) {
                    _uiState.update {
                        it.copy(readWatermarks = repo.getChatReadWatermarks(session.userId))
                    }
                    wsClient.connect()
                    pushManager.registerCurrentToken(session.userId)
                } else {
                    wsClient.disconnect()
                }
            }
        }
        viewModelScope.launch {
            pushManager.incomingEvents.collect { evt ->
                if (repo.sessionFlow.value != null) {
                    pollThreadsSilently()
                    if (!evt.ntype.equals("new_message", ignoreCase = true)) {
                        refreshAll()
                    }
                    dispatchIncomingAlert(evt.title, evt.body, evt.orderId, evt.ntype)
                }
            }
        }
        viewModelScope.launch {
            wsClient.events.collect { event ->
                when (event) {
                    is WsTradeEvent.NewMessage -> {
                        val currentUid = repo.sessionFlow.value?.userId ?: -1L
                        val isOwn = currentUid > 0L && event.senderId == currentUid
                        val isNew = event.messageId <= 0L || notifiedMessageIds.add(event.messageId)
                        val threadsRes = repo.fetchThreads()
                        if (threadsRes.isSuccess) {
                            val fresh = threadsRes.getOrDefault(_uiState.value.threads)
                            fresh.forEach { t -> t.messages.forEach { m -> if (m.id > 0L) notifiedMessageIds.add(m.id) } }
                            hasBaselineThreads = true
                            _uiState.update { it.copy(threads = fresh) }
                        }
                        if (!isOwn && isNew) {
                            val title = event.senderName.ifBlank { "SinoRus TradeLite" }
                            val body = event.bodyOriginal.ifBlank { event.bodyTranslated }
                            val oid = event.orderId.takeIf { it > 0L }
                            dispatchIncomingAlert(title, body, oid, "new_message")
                        }
                    }
                    is WsTradeEvent.Notification -> {
                        val oid = event.orderId.takeIf { it > 0L }
                        val ntype = event.ntype.ifBlank { "order_update" }
                        if (ntype.equals("new_message", ignoreCase = true)) {
                            pollThreadsSilently()
                        } else {
                            refreshAll()
                        }
                        dispatchIncomingAlert(event.title, event.body, oid, ntype)
                    }
                    else -> Unit
                }
            }
        }
        // Lightweight live sync fallback so messages appear automatically even if WSS drops or runs on multi-worker proxy
        viewModelScope.launch {
            while (true) {
                delay(if (isChatTabActive) 3500L else 8000L)
                if (
                    repo.sessionFlow.value != null &&
                    _uiState.value.isOnline &&
                    (pushManager.isAppInForeground || !pushManager.isRealFcmActive())
                ) {
                    pollThreadsSilently()
                }
            }
        }
        if (repo.sessionFlow.value != null) {
            viewModelScope.launch { hydrateFromLocalCache() }
            refreshAll()
        }
    }

    private suspend fun hydrateFromLocalCache() {
        val snap = repo.loadLocalCacheSnapshot()
        if (
            snap.requests.isEmpty() &&
            snap.orders.isEmpty() &&
            snap.documents.isEmpty() &&
            snap.threads.isEmpty()
        ) return
        _uiState.update { st ->
            val reqs = if (st.requests.isEmpty()) snap.requests else st.requests
            val ords = if (st.orders.isEmpty()) snap.orders else st.orders
            val docs = if (st.documents.isEmpty()) snap.documents else st.documents
            val thrs = if (st.threads.isEmpty()) snap.threads else st.threads
            st.copy(
                requests = reqs,
                activeRequestId = st.activeRequestId ?: reqs.firstOrNull { it.status != "confirmed" }?.id ?: reqs.firstOrNull()?.id,
                orders = ords,
                selectedOrderId = st.selectedOrderId ?: ords.firstOrNull()?.id,
                documents = docs,
                selectedDocOrderId = st.selectedDocOrderId ?: ords.firstOrNull()?.id,
                threads = thrs
            )
        }
    }

    override fun onCleared() {
        wsClient.disconnect()
        super.onCleared()
    }

    private fun tr(zh: String, ru: String, en: String): String = when (LocaleHelper.currentLang.value) {
        "ru" -> ru
        "en" -> en
        else -> zh
    }

    private fun errText(err: Throwable?, fallback: String = tr("网络或服务异常，请稍后重试", "Ошибка сети или сервера", "Network or server error")): String =
        localizeThrowable(LocaleHelper.currentLang.value, err, fallback)

    private fun stageLabel(stageCode: String): String = when (stageCode.uppercase()) {
        "RFQ_CONFIRMED" -> tr("规格确认与签约", "Подтверждение и подписание", "Confirmation & Signing")
        "PRODUCTION" -> tr("生产备货", "Производство", "Production")
        "PACKAGING" -> tr("打包贴标", "Упаковка и маркировка", "Packaging & Labeling")
        "DISPATCHED" -> tr("批次发运", "Отгрузка партии", "Batch Dispatched")
        "CUSTOMS" -> tr("口岸报关", "Таможенная очистка", "Customs Clearance")
        "DELIVERED" -> tr("仓库签收", "Доставка на склад", "Warehouse Delivery")
        "SETTLED" -> tr("财务结算与归档", "Финансовый расчёт", "Settlement & Archiving")
        else -> stageCode
    }

    fun clearBanner() {
        bannerAutoDismissJob?.cancel()
        errorAutoDismissJob?.cancel()
        _uiState.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    fun openChatForOrder(orderId: Long?) {
        _uiState.update { it.copy(pendingChatOrderId = orderId) }
    }

    fun clearPendingChatOrder() {
        _uiState.update { it.copy(pendingChatOrderId = null) }
    }

    fun showToastBanner(message: String) {
        _uiState.update { it.copy(bannerMessage = message) }
    }

    fun setBaseUrl(url: String) {
        repo.setBaseUrl(url)
        wsClient.disconnect()
        if (repo.sessionFlow.value != null) wsClient.connect()
        refreshAll()
    }

    private fun resolveOrderNumber(orderId: Long?): String? {
        val valid = orderId?.takeIf { it > 0L } ?: return null
        val st = _uiState.value
        return st.orders.firstOrNull { it.id == valid }?.number?.takeIf { it.isNotBlank() }
            ?: st.threads.firstOrNull { it.order == valid }?.orderNumber?.takeIf { it.isNotBlank() }
    }

    fun clearOrderNotifications(orderId: Long?, orderNumber: String? = null) {
        val resolvedNumber = orderNumber?.takeIf { it.isNotBlank() } ?: resolveOrderNumber(orderId)
        pushManager.clearNotificationsForOrder(orderId, resolvedNumber)
        val popup = _inAppPopup.value
        if (popup != null && (orderId == null || popup.orderId == orderId)) {
            dismissInAppPopup()
        }
    }

    fun onPushNotificationOpened(orderId: Long?, ntype: String) {
        dismissInAppPopup()
        clearOrderNotifications(orderId)
        _pendingPushNav.value = PushDeepLink(orderId = orderId, ntype = ntype)
    }

    fun consumePendingPushNav() {
        _pendingPushNav.value = null
    }

    fun refreshPushStatus() {
        pushManager.refreshPermissionStatus()
    }

    fun setNotifyMessages(enabled: Boolean) {
        pushManager.setNotifyMessages(enabled)
    }

    fun setNotifyOrders(enabled: Boolean) {
        pushManager.setNotifyOrders(enabled)
    }

    fun setQuietHoursEnabled(enabled: Boolean) {
        pushManager.setQuietHoursEnabled(enabled)
    }

    fun setQuietHoursRange(startMinutes: Int, endMinutes: Int) {
        pushManager.setQuietHoursRange(startMinutes, endMinutes)
    }

    fun syncPushTokenNow() {
        val uid = repo.sessionFlow.value?.userId
        viewModelScope.launch {
            val ok = pushManager.registerCurrentToken(uid)
            _uiState.update {
                if (ok) {
                    it.copy(
                        bannerMessage = tr(
                            "推送 Token 已同步到服务器",
                            "Токен уведомлений синхронизирован с сервером",
                            "Push token synced with server"
                        )
                    )
                } else {
                    it.copy(
                        errorMessage = tr(
                            "Token 同步未成功，请检查网络或服务地址",
                            "Не удалось синхронизировать токен уведомлений",
                            "Push token sync failed"
                        )
                    )
                }
            }
        }
    }

    fun sendTestPushNotification(): Boolean {
        val lang = LocaleHelper.currentLang.value
        val orderId = _uiState.value.selectedOrderId ?: _uiState.value.orders.firstOrNull()?.id
        val sent = pushManager.sendTestNotification(lang = lang, orderId = orderId)
        _uiState.update {
            if (sent) {
                it.copy(
                    bannerMessage = tr(
                        "已发送测试通知，请在通知栏查看",
                        "Тестовое уведомление отправлено",
                        "Test notification sent"
                    )
                )
            } else {
                it.copy(
                    errorMessage = tr(
                        "请先授予系统通知权限",
                        "Сначала разрешите уведомления",
                        "Please grant notification permission first"
                    )
                )
            }
        }
        return sent
    }

    fun setAppInForeground(inForeground: Boolean) {
        pushManager.setAppInForeground(inForeground)
        if (inForeground && repo.sessionFlow.value != null) {
            viewModelScope.launch { pollThreadsSilently() }
        }
    }

    fun setChatTabActive(active: Boolean) {
        isChatTabActive = active
    }

    fun setActiveChatOrderId(orderId: Long?) {
        activeChatOrderId = orderId?.takeIf { it > 0L }
    }

    private fun dispatchIncomingAlert(title: String, body: String, orderId: Long?, ntype: String) {
        val cleanTitle = title.ifBlank { "SinoRus TradeLite" }
        val cleanBody = body.ifBlank { return }
        if (!pushManager.shouldEmitAlert(orderId, ntype, cleanBody)) return
        if (!pushManager.shouldAllowAlert(ntype)) return

        val isChat = ntype.equals("new_message", ignoreCase = true)
        if (pushManager.isAppInForeground) {
            if (isChat && isChatTabActive && activeChatOrderId != null && activeChatOrderId == orderId) {
                return
            }
            triggerIncomingPopup(cleanTitle, cleanBody, orderId, ntype)
        } else if (!pushManager.isRealFcmActive()) {
            pushManager.showSystemNotification(
                title = cleanTitle,
                body = cleanBody,
                orderId = orderId,
                ntype = ntype
            )
        }
    }

    fun dismissInAppPopup() {
        popupAutoDismissJob?.cancel()
        _inAppPopup.value = null
    }

    private fun triggerIncomingPopup(title: String, body: String, orderId: Long?, ntype: String) {
        val cleanTitle = title.ifBlank { "SinoRus TradeLite" }
        val cleanBody = body.ifBlank { return }
        _inAppPopup.value = InAppAlertPopup(
            id = System.currentTimeMillis(),
            title = cleanTitle,
            body = cleanBody,
            orderId = orderId,
            ntype = ntype
        )
        popupAutoDismissJob?.cancel()
        popupAutoDismissJob = viewModelScope.launch {
            delay(4500L)
            _inAppPopup.value = null
        }
    }

    private suspend fun pollThreadsSilently() {
        val currentUid = repo.sessionFlow.value?.userId ?: return
        val res = repo.fetchThreads()
        if (!res.isSuccess) return
        val fresh = res.getOrNull().orEmpty()

        if (!hasBaselineThreads) {
            fresh.forEach { t ->
                t.messages.forEach { m -> if (m.id > 0L) notifiedMessageIds.add(m.id) }
            }
            hasBaselineThreads = true
            _uiState.update { it.copy(threads = fresh) }
            return
        }

        val newIncoming = mutableListOf<Triple<MessageDto, Long?, String>>()
        fresh.forEach { t ->
            t.messages.forEach { m ->
                if (m.id > 0L && notifiedMessageIds.add(m.id) && (currentUid <= 0L || m.sender != currentUid)) {
                    newIncoming.add(Triple(m, t.order.takeIf { it > 0L }, t.orderNumber.orEmpty()))
                }
            }
        }

        val prevIds = _uiState.value.threads.map { t -> t.id to t.messages.lastOrNull()?.id }
        val freshIds = fresh.map { t -> t.id to t.messages.lastOrNull()?.id }
        if (prevIds != freshIds || fresh.size != _uiState.value.threads.size) {
            _uiState.update { it.copy(threads = fresh) }
        }

        val latest = newIncoming.maxByOrNull { it.first.id }
        if (latest != null) {
            val (msg, orderId, orderNumber) = latest
            val senderTitle = msg.senderName?.takeIf { it.isNotBlank() }
                ?: orderNumber.takeIf { it.isNotBlank() }
                ?: "SinoRus TradeLite"
            val body = msg.bodyOriginal.ifBlank { msg.bodyTranslated.orEmpty() }
            dispatchIncomingAlert(senderTitle, body, orderId, "new_message")
        }
    }

    fun logout() {
        val uid = repo.sessionFlow.value?.userId
        wsClient.disconnect()
        refreshJob?.cancel()
        popupAutoDismissJob?.cancel()
        lastRefreshedAtMs = 0L
        hasLoadedOnce = false
        hasBaselineThreads = false
        activeChatOrderId = null
        notifiedMessageIds.clear()
        _inAppPopup.value = null
        // Unregister device token while JWT Authorization header is still active, then clear session
        viewModelScope.launch {
            kotlinx.coroutines.withTimeoutOrNull(1500L) {
                pushManager.unregisterCurrentToken(uid)
            }
            repo.logout()
            _uiState.value = TradeUiState()
        }
    }

    fun onAccountSwitched() {
        wsClient.disconnect()
        refreshJob?.cancel()
        popupAutoDismissJob?.cancel()
        lastRefreshedAtMs = 0L
        hasLoadedOnce = false
        hasBaselineThreads = false
        activeChatOrderId = null
        notifiedMessageIds.clear()
        _inAppPopup.value = null
        val watermarks = repo.sessionFlow.value?.let { repo.getChatReadWatermarks(it.userId) } ?: emptyMap()
        _uiState.value = TradeUiState(isLoading = true, readWatermarks = watermarks)
        if (repo.sessionFlow.value != null) {
            wsClient.connect()
            refreshAll()
        }
    }

    private var refreshJob: Job? = null

    fun refreshIfNeeded(maxAgeMs: Long = 120_000L) {
        val st = _uiState.value
        val stale = System.currentTimeMillis() - lastRefreshedAtMs > maxAgeMs
        val isEmpty = st.orders.isEmpty() && st.requests.isEmpty()
        if (!st.isLoading && (!hasLoadedOnce || isEmpty || stale)) {
            refreshAll(manual = false)
        }
    }

    fun refreshAll(manual: Boolean = false) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isManualRefreshing = manual, errorMessage = null) }

            if (_uiState.value.orders.isEmpty() && _uiState.value.requests.isEmpty()) {
                hydrateFromLocalCache()
            }

            try {
                // Phase 1: Parallel fetch of Home-critical data so KPIs & tasks render in 1 RTT
                val (dashRes, reqRes, ordRes, docRes, payRes, orgRes) = coroutineScope {
                    val dashD = async { repo.fetchDashboard() }
                    val reqD = async { repo.fetchRequests() }
                    val ordD = async { repo.fetchOrders() }
                    val docD = async { repo.fetchDocuments() }
                    val payD = async { repo.fetchPayments() }
                    val orgD = async { repo.fetchOrganizations() }
                    PhaseOneResult(
                        dashD.await(),
                        reqD.await(),
                        ordD.await(),
                        docD.await(),
                        payD.await(),
                        orgD.await()
                    )
                }

                val requests = reqRes.getOrDefault(_uiState.value.requests)
                val orders = ordRes.getOrDefault(_uiState.value.orders)
                val currentReqId = _uiState.value.activeRequestId
                val targetRfq = requests.firstOrNull { it.id == currentReqId }
                    ?: requests.firstOrNull { it.status != "confirmed" }
                    ?: requests.firstOrNull()
                val prevDocOrderId = _uiState.value.selectedDocOrderId
                val targetDocOrder = if (prevDocOrderId != null && orders.any { it.id == prevDocOrderId }) {
                    prevDocOrderId
                } else {
                    orders.firstOrNull()?.id
                }
                val prevOrderId = _uiState.value.selectedOrderId
                val validSelectedOrderId = if (prevOrderId != null && orders.any { it.id == prevOrderId }) {
                    prevOrderId
                } else {
                    orders.firstOrNull()?.id
                }
                val anyOk = dashRes.isSuccess || ordRes.isSuccess || reqRes.isSuccess
                if (!anyOk) {
                    hydrateFromLocalCache()
                }
                val errMsg = null
                val orgData = orgRes.getOrNull()
                if (anyOk) {
                    hasLoadedOnce = true
                    lastRefreshedAtMs = System.currentTimeMillis()
                }

                _uiState.update {
                    val keepUserSelection = it.activeRequestId != null &&
                        it.activeRequestId != targetRfq?.id &&
                        requests.any { r -> r.id == it.activeRequestId }
                    it.copy(
                        isLoading = false,
                        isOnline = anyOk,
                        errorMessage = errMsg,
                        dashboard = dashRes.getOrDefault(it.dashboard),
                        requests = requests,
                        activeRequestId = if (keepUserSelection) it.activeRequestId else targetRfq?.id,
                        orders = orders,
                        selectedOrderId = validSelectedOrderId,
                        documents = docRes.getOrDefault(it.documents),
                        selectedDocOrderId = targetDocOrder,
                        completeness = if (targetDocOrder == null) null else it.completeness?.takeIf { c -> c.orderId == targetDocOrder },
                        payments = payRes.getOrDefault(it.payments),
                        organizations = orgData?.organizations ?: it.organizations,
                        permissions = orgData?.permissions ?: it.permissions
                    )
                }

                // Phase 2: Parallel background fetch of secondary modules (catalog, tracking, chat, FX, offers)
                val phaseTwo = coroutineScope {
                    val catD = async { repo.fetchCatalog() }
                    val incD = async { repo.fetchIncidents() }
                    val shipD = async { repo.fetchShipments() }
                    val docTypesD = async { repo.fetchDocumentTypes() }
                    val compD = async {
                        if (targetDocOrder != null) repo.fetchDocumentCompleteness(targetDocOrder)
                        else Result.failure(IllegalStateException("No orders"))
                    }
                    val thrD = async { repo.fetchThreads() }
                    val fxD = async { repo.fetchFxRates() }
                    val offersD = async {
                        if (targetRfq != null) repo.compareOffers(targetRfq.id).getOrDefault(_uiState.value.offers)
                        else emptyList()
                    }
                    PhaseTwoResult(
                        catD.await(),
                        incD.await(),
                        shipD.await(),
                        docTypesD.await(),
                        compD.await(),
                        thrD.await(),
                        fxD.await(),
                        offersD.await()
                    )
                }

                val fetchedThreads = phaseTwo.thrRes.getOrNull()
                if (fetchedThreads != null) {
                    fetchedThreads.forEach { t ->
                        t.messages.forEach { m -> if (m.id > 0L) notifiedMessageIds.add(m.id) }
                    }
                    hasBaselineThreads = true
                }
                _uiState.update {
                    val keepUserSelection = it.activeRequestId != null &&
                        it.activeRequestId != targetRfq?.id &&
                        requests.any { r -> r.id == it.activeRequestId }
                    it.copy(
                        catalog = phaseTwo.catRes.getOrDefault(it.catalog),
                        offers = if (keepUserSelection) it.offers else phaseTwo.offers,
                        incidents = phaseTwo.incRes.getOrDefault(it.incidents),
                        shipments = phaseTwo.shipRes.getOrDefault(it.shipments),
                        documentTypes = phaseTwo.docTypesRes.getOrDefault(it.documentTypes),
                        completeness = if (targetDocOrder == null) null else (phaseTwo.compRes.getOrNull() ?: it.completeness?.takeIf { c -> c.orderId == targetDocOrder }),
                        threads = fetchedThreads ?: it.threads,
                        fxRates = phaseTwo.fxRes.getOrDefault(it.fxRates)
                    )
                }
            } finally {
                _uiState.update { it.copy(isLoading = false, isManualRefreshing = false) }
            }
        }
    }

    private data class PhaseOneResult(
        val dashRes: Result<DashboardSummaryDto>,
        val reqRes: Result<List<RequestDto>>,
        val ordRes: Result<List<OrderDto>>,
        val docRes: Result<List<DocumentDto>>,
        val payRes: Result<List<PaymentDto>>,
        val orgRes: Result<com.sinorus.tradelite.core.network.OrganizationListResponseDto>
    )

    private data class PhaseTwoResult(
        val catRes: Result<List<ProductDto>>,
        val incRes: Result<List<IncidentDto>>,
        val shipRes: Result<List<ShipmentDto>>,
        val docTypesRes: Result<List<DocumentTypeDto>>,
        val compRes: Result<DocumentCompletenessDto>,
        val thrRes: Result<List<MessageThreadDto>>,
        val fxRes: Result<FxRatesDto>,
        val offers: List<OfferDto>
    )

    fun selectRequest(requestId: Long) {
        viewModelScope.launch {
            _uiState.update {
                val switched = it.activeRequestId != requestId
                it.copy(
                    activeRequestId = requestId,
                    offers = if (switched) emptyList() else it.offers,
                    isLoading = true,
                    errorMessage = null
                )
            }
            val offers = repo.compareOffers(requestId).getOrDefault(emptyList())
            _uiState.update {
                if (it.activeRequestId == requestId) {
                    it.copy(isLoading = false, offers = offers, activeRequestId = requestId)
                } else {
                    it
                }
            }
        }
    }

    fun submitOffer(
        requestId: Long,
        price: String,
        currency: String = "CNY",
        moq: String,
        leadDays: Int,
        incoterms: String,
        validUntil: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val reqNumber = _uiState.value.requests.firstOrNull { it.id == requestId }?.number ?: "#$requestId"
            val res = repo.createOffer(
                requestId = requestId,
                price = price,
                currency = currency,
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
                        bannerMessage = tr("报价单已提交（$reqNumber）", "Коммерческое предложение отправлено ($reqNumber)", "Offer submitted ($reqNumber)")
                    )
                }
                refreshAll()
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = errText(err)) }
            }
        }
    }

    fun switchOrganization(companyId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, bannerMessage = null) }
            repo.switchOrganization(companyId)
                .onSuccess { (_, detail) ->
                    _uiState.update {
                        it.copy(
                            bannerMessage = detail,
                            selectedOrderId = null,
                            selectedDocOrderId = null,
                            selectedPaymentOrderId = null,
                            activeRequestId = null,
                            completeness = null
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = errText(err, tr("切换企业失败", "Не удалось сменить организацию", "Switch organization failed"))) }
                }
        }
    }

    fun createRequest(
        title: String,
        categoryCode: String,
        qty: String,
        qtyMin: String? = null,
        qtyMax: String? = null,
        unit: String,
        targetPrice: String?,
        currency: String,
        incoterms: String,
        deadline: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.createRequest(title, categoryCode, qty, qtyMin, qtyMax, unit, targetPrice, currency, incoterms, deadline)
                .onSuccess { created ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            activeRequestId = created.id,
                            bannerMessage = tr("询价单 ${created.number} 已创建", "Запрос КП ${created.number} создан", "RFQ ${created.number} created")
                        )
                    }
                    refreshAll()
                    onDone()
                }
                .onFailure { err ->
                    if (err is IllegalArgumentException) {
                        _uiState.update { it.copy(isLoading = false, errorMessage = errText(err)) }
                    } else {
                        _uiState.update { it.copy(isLoading = false, bannerMessage = tr("已存入离线队列（${errText(err)}）", "Сохранено в офлайн-очередь (${errText(err)})", "Saved to offline queue (${errText(err)})")) }
                        onDone()
                    }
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
                            bannerMessage = tr("订单 ${order.number} 已签署（SHA-256 ${signatureSha256.take(12)}）", "Заказ ${order.number} подписан (SHA-256 ${signatureSha256.take(12)})", "Order ${order.number} signed (SHA-256 ${signatureSha256.take(12)})")
                        )
                    }
                    refreshAll()
                    onOrderCreated()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = errText(err)) }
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
                    val stageName = stageLabel(stageCode)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            bannerMessage = tr("阶段「$stageName」已完成", "Этап «$stageName» выполнен", "Stage \"$stageName\" completed")
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = errText(err)) }
                }
        }
    }

    fun createShipment(
        orderId: Long,
        vehicleNo: String,
        trackingNo: String?,
        departureDate: String?,
        shippedQty: String,
        docRef: String,
        transportMode: String = "truck",
        freightCost: String = "",
        freightCurrency: String = "CNY",
        freightPayer: String = "supplier",
        createFreightInvoice: Boolean = false,
        onSuccess: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.createShipment(
                orderId = orderId,
                vehicleNo = vehicleNo,
                trackingNo = trackingNo,
                departureDate = departureDate,
                shippedQty = shippedQty,
                docRef = docRef,
                transportMode = transportMode,
                freightCost = freightCost,
                freightCurrency = freightCurrency,
                freightPayer = freightPayer,
                createFreightInvoice = createFreightInvoice
            )
                .onSuccess { shp ->
                    val invoiceHint = if (createFreightInvoice && shp.freightCost.isNotBlank()) {
                        tr("（已同步生成运费单）", " (счёт за фрахт создан)", " (freight invoice created)")
                    } else ""
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            bannerMessage = tr(
                                "第 ${shp.batchIndex} 批 (${shp.number}) 已发运$invoiceHint，可返回阶段页标记完成",
                                "Партия #${shp.batchIndex} (${shp.number}) отгружена$invoiceHint",
                                "Batch #${shp.batchIndex} (${shp.number}) dispatched$invoiceHint"
                            )
                        )
                    }
                    refreshAll()
                    onSuccess?.invoke()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = errText(err)) }
                }
        }
    }

    fun reportIncident(
        orderId: Long,
        incidentType: String,
        description: String,
        photoUrl: String = "",
        affectedItem: String = "",
        photoBytes: ByteArray? = null,
        photoFileName: String? = null,
        photoMimeType: String = "image/jpeg"
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.createIncident(
                orderId = orderId,
                incidentType = incidentType,
                description = description,
                photoUrl = photoUrl,
                affectedItem = affectedItem,
                photoBytes = photoBytes,
                photoFileName = photoFileName,
                photoMimeType = photoMimeType
            )
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, bannerMessage = tr("异常事件已登记并通知负责人", "Инцидент зарегистрирован, ответственный уведомлён", "Incident reported & responsible notified")) }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = errText(err)) }
                }
        }
    }

    fun updateIncidentStatus(
        incidentId: Long,
        status: String,
        resolutionNote: String = ""
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.updateIncidentStatus(incidentId, status, resolutionNote)
                .onSuccess { updated ->
                    val banner = if (status.equals("resolved", ignoreCase = true)) {
                        tr("异常已确认解决并结案", "Инцидент решён и закрыт", "Incident resolved and closed")
                    } else {
                        tr("异常已转入处理中", "Инцидент переведён в работу", "Incident marked in progress")
                    }
                    _uiState.update { st ->
                        st.copy(
                            isLoading = false,
                            incidents = st.incidents.map { if (it.id == updated.id) updated else it },
                            bannerMessage = banner
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = errText(err)) }
                }
        }
    }

    fun addTrackingEvent(shipmentId: Long, orderNumber: String, location: String, statusCode: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.addTrackingEvent(shipmentId, orderNumber, location, statusCode)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, bannerMessage = tr("物流节点已更新", "Событие отслеживания записано", "Tracking event recorded")) }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, bannerMessage = tr("已加入离线队列：${errText(err)}", "В офлайн-очереди: ${errText(err)}", "Queued offline: ${errText(err)}")) }
                }
        }
    }

    fun syncCarrierTracking(shipmentId: Long, provider: String, trackingNo: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.syncCarrierTracking(shipmentId, provider, trackingNo)
                .onSuccess { res ->
                    val fallback = tr("运单同步请求已处理", "Запрос синхронизации обработан", "Carrier sync processed")
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            bannerMessage = res.detail.ifBlank { fallback }
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = errText(err, tr("第三方运单同步失败", "Ошибка синхронизации трек-номера", "Carrier sync failed"))
                        )
                    }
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
                    _uiState.update { it.copy(isLoading = false, bannerMessage = tr("已加入离线队列：${errText(err)}", "В офлайн-очереди: ${errText(err)}", "Queued offline: ${errText(err)}")) }
                    onDone()
                }
        }
    }

    fun selectDocOrder(orderId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(selectedDocOrderId = orderId, isLoading = true) }
            val docRes = repo.fetchDocuments()
            val compRes = repo.fetchDocumentCompleteness(orderId)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    selectedDocOrderId = orderId,
                    documents = docRes.getOrDefault(it.documents),
                    completeness = compRes.getOrNull() ?: it.completeness
                )
            }
        }
    }

    fun selectPaymentOrder(orderId: Long?) {
        viewModelScope.launch {
            _uiState.update { it.copy(selectedPaymentOrderId = orderId, isLoading = true) }
            val payRes = repo.fetchPayments()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    selectedPaymentOrderId = orderId,
                    payments = payRes.getOrDefault(it.payments)
                )
            }
        }
    }

    fun uploadDocument(
        orderId: Long,
        orderNumber: String,
        typeId: Long,
        fileName: String,
        fileBytes: ByteArray? = null,
        mimeType: String = "application/octet-stream",
        expiresAt: String? = null,
        onUploaded: (DocumentDto) -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.uploadDocumentRecord(orderId, orderNumber, typeId, fileName, fileBytes, mimeType, expiresAt)
                .onSuccess { doc ->
                    _uiState.update { it.copy(isLoading = false, bannerMessage = tr("单证 $fileName 已上传（SHA-256 ${doc.fileHash.take(8)}）", "Документ $fileName загружен (SHA-256 ${doc.fileHash.take(8)})", "Document $fileName uploaded (SHA-256 ${doc.fileHash.take(8)})")) }
                    onUploaded(doc)
                    refreshAll()
                }
                .onFailure { err ->
                    val msg = errText(err, tr("上传失败", "Ошибка загрузки", "Upload failed"))
                    if (msg.contains("queued offline", ignoreCase = true)) {
                        _uiState.update { it.copy(isLoading = false, bannerMessage = msg) }
                    } else {
                        _uiState.update { it.copy(isLoading = false, errorMessage = msg) }
                    }
                }
        }
    }

    fun verifyDocument(docId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.verifyDocument(docId)
                .onSuccess { doc ->
                    val nameZh = doc.typeNameCn?.takeIf { it.isNotBlank() } ?: doc.typeCode ?: "单证"
                    val nameRu = doc.typeNameRu?.takeIf { it.isNotBlank() } ?: doc.typeCode ?: "Документ"
                    val nameEn = doc.typeCode?.takeIf { it.isNotBlank() } ?: nameRu
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            bannerMessage = tr("「$nameZh」已核验通过", "Документ «$nameRu» проверен", "\"$nameEn\" verified")
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = errText(err)) }
                }
        }
    }

    fun rejectDocument(docId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.rejectDocument(docId)
                .onSuccess { doc ->
                    val nameZh = doc.typeNameCn?.takeIf { it.isNotBlank() } ?: doc.typeCode ?: "单证"
                    val nameRu = doc.typeNameRu?.takeIf { it.isNotBlank() } ?: doc.typeCode ?: "Документ"
                    val nameEn = doc.typeCode?.takeIf { it.isNotBlank() } ?: nameRu
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            bannerMessage = tr("「$nameZh」已退回", "Документ «$nameRu» отклонён", "\"$nameEn\" rejected")
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = errText(err)) }
                }
        }
    }

    fun resolveBarcode(code: String, orderId: Long? = null, onResolved: (ScanResolveResponseDto) -> Unit = {}) {
        val targetOrder = _uiState.value.orders.firstOrNull { it.id == orderId } ?: _uiState.value.orders.firstOrNull()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.resolveBarcodeScan(code, targetOrder?.id, targetOrder?.number ?: "TR-2026-0418")
                .onSuccess { res ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            lastScanResult = res,
                            selectedOrderId = res.orderId ?: it.selectedOrderId,
                            selectedDocOrderId = res.orderId ?: it.selectedDocOrderId,
                            bannerMessage = tr(res.titleZh.ifBlank { res.titleRu }, res.titleRu.ifBlank { res.titleZh }, res.titleEn.ifBlank { res.titleZh })
                        )
                    }
                    refreshAll()
                    onResolved(res)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            lastScanResult = null,
                            errorMessage = errText(err, tr("未识别到有效的条码或二维码", "Код не распознан", "Unrecognized barcode or QR"))
                        )
                    }
                }
        }
    }

    fun submitPayment(
        paymentId: Long,
        orderNumber: String,
        bankRef: String,
        orderId: Long? = null,
        receiptFileName: String? = null,
        receiptBytes: ByteArray? = null,
        receiptMimeType: String = "application/octet-stream"
    ) {
        val cleanRef = bankRef.trim()
        if (cleanRef.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = tr("请先填写银行付款流水号（SWIFT / CIPS）", "Укажите банковский референс (SWIFT / CIPS)", "Please enter the bank reference (SWIFT / CIPS)"))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.submitPayment(paymentId, orderNumber, cleanRef)
                .onSuccess { updated ->
                    var receiptUploaded = false
                    if (orderId != null && !receiptFileName.isNullOrBlank() && receiptBytes != null && receiptBytes.isNotEmpty()) {
                        val types = _uiState.value.documentTypes.ifEmpty { repo.fetchDocumentTypes().getOrDefault(emptyList()) }
                        val preferredTypeId = types.firstOrNull {
                            it.code.equals("PAYMENT_RECEIPT", ignoreCase = true) ||
                                it.code.equals("INVOICE", ignoreCase = true) ||
                                it.code.contains("INV", ignoreCase = true) ||
                                it.code.contains("PAY", ignoreCase = true)
                        }?.id ?: types.firstOrNull()?.id ?: 1L
                        val uploadRes = repo.uploadDocumentRecord(
                            orderId = orderId,
                            orderNumber = orderNumber,
                            typeId = preferredTypeId,
                            fileName = receiptFileName,
                            fileBytes = receiptBytes,
                            mimeType = receiptMimeType,
                            expiresAt = null
                        )
                        receiptUploaded = uploadRes.isSuccess
                    }
                    _uiState.update { st ->
                        st.copy(
                            isLoading = false,
                            payments = st.payments.map { if (it.id == updated.id) updated else it },
                            bannerMessage = if (receiptUploaded) {
                                tr(
                                    "已提交付款凭证（$cleanRef）并归档银行水单，已通知卖方财务核销",
                                    "Платёж ($cleanRef) и квитанция отправлены, поставщик уведомлён",
                                    "Payment proof ($cleanRef) & bank receipt uploaded; supplier notified"
                                )
                            } else {
                                tr(
                                    "已提交付款凭证（$cleanRef），已通知卖方财务查账核销",
                                    "Платёж отправлен ($cleanRef), поставщик уведомлён",
                                    "Payment proof submitted ($cleanRef); supplier notified"
                                )
                            }
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = errText(err, tr("提交失败", "Ошибка отправки", "Submit failed"))) }
                }
        }
    }

    fun confirmPayment(paymentId: Long, orderNumber: String, bankRef: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.confirmPayment(paymentId, orderNumber, bankRef)
                .onSuccess { updated ->
                    _uiState.update { st ->
                        st.copy(
                            isLoading = false,
                            payments = st.payments.map { if (it.id == updated.id) updated else it },
                            bannerMessage = tr("已确认收款核销（${updated.bankRef ?: bankRef}）", "Поступление подтверждено (${updated.bankRef ?: bankRef})", "Receipt confirmed (${updated.bankRef ?: bankRef})")
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = errText(err, tr("收款确认失败", "Ошибка подтверждения", "Confirmation failed"))) }
                }
        }
    }

    fun disputePayment(paymentId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repo.disputePayment(paymentId)
                .onSuccess { updated ->
                    _uiState.update { st ->
                        st.copy(
                            isLoading = false,
                            payments = st.payments.map { if (it.id == updated.id) updated else it },
                            bannerMessage = tr("已标记为未到账争议，请买方核对水单", "Отмечено как спор по оплате", "Marked as payment dispute")
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = errText(err, tr("操作失败", "Ошибка", "Action failed"))) }
                }
        }
    }

    fun ensureDynamicTranslations(texts: List<String>, targetLang: String) {
        if (texts.isEmpty()) return
        val existing = _uiState.value.dynamicTranslations
        val dstHint = when {
            targetLang.startsWith("zh", ignoreCase = true) -> "zh-CN"
            targetLang.startsWith("en", ignoreCase = true) -> "en"
            else -> "ru-RU"
        }
        val prefixRegex = Regex("""^(\[(?:Решение|Resolution|结论)]\s+|(?:Инцидент[^:]*|Incident[^:]*|Трекинг|Tracking):\s*)""")
        texts.distinct().forEach { raw ->
            val clean = raw.trim()
            if (!needsDynamicTranslation(clean, targetLang)) return@forEach
            val key = "$targetLang|$clean"
            if (existing.containsKey(key)) return@forEach
            if (!translatingDynamicKeys.add(key)) return@forEach

            viewModelScope.launch {
                try {
                    val lines = clean.split("\n")
                    var changed = false
                    val translatedLines = lines.map { line ->
                        if (!needsDynamicTranslation(line, targetLang)) {
                            line
                        } else {
                            val prefixMatch = prefixRegex.find(line)
                            val prefix = prefixMatch?.value.orEmpty()
                            val body = if (prefix.isNotEmpty()) line.removePrefix(prefix).trim() else line.trim()
                            if (body.isEmpty() || !needsDynamicTranslation(body, targetLang)) {
                                line
                            } else {
                                val tr = chatTranslator.translate(
                                    text = body,
                                    srcHint = null,
                                    dstHint = dstHint,
                                    uiLang = targetLang
                                )
                                if (!tr.isNullOrBlank() && tr != body) {
                                    changed = true
                                    "$prefix$tr"
                                } else {
                                    line
                                }
                            }
                        }
                    }
                    if (changed) {
                        val joined = translatedLines.joinToString("\n")
                        _uiState.update { st ->
                            st.copy(dynamicTranslations = st.dynamicTranslations + (key to joined))
                        }
                    }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    // non-fatal translation error
                } finally {
                    translatingDynamicKeys.remove(key)
                }
            }
        }
    }

    fun ensureMessageTranslations(messages: List<MessageDto>) {
        if (messages.isEmpty()) return
        val existing = _uiState.value.clientTranslations
        val uiLang = LocaleHelper.currentLang.value
        val toTranslate = messages.takeLast(25).filter { msg ->
            val raw = msg.bodyTranslated?.trim().orEmpty()
            val orig = msg.bodyOriginal.trim()
            val needsTranslation = orig.isNotEmpty() && (
                raw.isEmpty() ||
                    raw.equals(orig, ignoreCase = true) ||
                    raw.startsWith("[Auto ")
                )
            needsTranslation && !existing.containsKey(msg.id) && translatingMsgIds.add(msg.id)
        }
        if (toTranslate.isEmpty()) return

        viewModelScope.launch {
            toTranslate.forEach { msg ->
                try {
                    val translated = chatTranslator.translate(
                        text = msg.bodyOriginal.trim(),
                        srcHint = msg.srcLang,
                        dstHint = msg.dstLang,
                        uiLang = uiLang
                    )
                    if (!translated.isNullOrBlank()) {
                        _uiState.update { st ->
                            st.copy(clientTranslations = st.clientTranslations + (msg.id to translated))
                        }
                    }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    // non-fatal translation error
                } finally {
                    translatingMsgIds.remove(msg.id)
                }
            }
        }
    }

    fun markThreadRead(threadId: Long, lastMessageId: Long) {
        val thread = _uiState.value.threads.firstOrNull { it.id == threadId }
        if (thread != null) {
            clearOrderNotifications(thread.order.takeIf { it > 0L }, thread.orderNumber)
        }
        val uid = repo.sessionFlow.value?.userId ?: return
        if (lastMessageId <= 0L) return
        val existing = _uiState.value.readWatermarks[threadId] ?: 0L
        if (lastMessageId <= existing) return
        val updated = repo.markThreadRead(uid, threadId, lastMessageId)
        _uiState.update { it.copy(readWatermarks = updated) }
    }

    fun markAllThreadsRead() {
        dismissInAppPopup()
        pushManager.clearAllSystemNotifications()
        val uid = repo.sessionFlow.value?.userId ?: return
        val threadMaxIds = _uiState.value.threads
            .mapNotNull { t -> t.messages.maxOfOrNull { it.id }?.let { t.id to it } }
            .toMap()
        if (threadMaxIds.isEmpty()) return
        val updated = repo.markAllThreadsRead(uid, threadMaxIds)
        _uiState.update { it.copy(readWatermarks = updated) }
    }

    fun sendMessage(threadId: Long, text: String, srcLang: String = "ru-RU", dstLang: String = "zh-CN") {
        if (text.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repo.sendMessage(threadId, text.trim(), srcLang, dstLang)
                .onSuccess { sentMsg ->
                    _uiState.update { st ->
                        val updatedThreads = st.threads.map { t ->
                            if (t.id == threadId && t.messages.none { it.id == sentMsg.id }) {
                                t.copy(messages = t.messages + sentMsg)
                            } else {
                                t
                            }
                        }
                        st.copy(
                            isLoading = false,
                            threads = updatedThreads,
                            bannerMessage = tr("消息已发送并完成翻译", "Сообщение отправлено и переведено", "Message sent & translated")
                        )
                    }
                    markThreadRead(threadId, sentMsg.id)
                    ensureMessageTranslations(listOf(sentMsg))
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, bannerMessage = tr("已加入离线队列：${errText(err)}", "В офлайн-очереди: ${errText(err)}", "Queued offline: ${errText(err)}")) }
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
            _uiState.update { it.copy(bannerMessage = tr("已写入本地离线同步队列", "Операция добавлена в локальную очередь синхронизации", "Added operation to offline sync queue")) }
        }
    }

    fun clearSyncedHistory() {
        viewModelScope.launch {
            val deleted = repo.clearAppliedSyncLogs()
            _uiState.update {
                it.copy(
                    bannerMessage = tr(
                        "已清理 $deleted 条已同步记录",
                        "Очищено синхронизированных записей: $deleted",
                        "Cleared $deleted synced records"
                    )
                )
            }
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
                            bannerMessage = if (count > 0) {
                                tr(
                                    "离线批量同步完成：已同步 $count 条",
                                    "Синхронизация завершена: применено $count",
                                    "Batch sync complete: $count applied"
                                )
                            } else {
                                tr(
                                    "当前没有待同步的操作",
                                    "Нет ожидающих операций",
                                    "No pending operations to sync"
                                )
                            }
                        )
                    }
                    refreshAll()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isOnline = false,
                            errorMessage = tr("同步失败：${errText(err)}", "Ошибка синхронизации: ${errText(err)}", "Sync failed: ${errText(err)}")
                        )
                    }
                }
        }
    }
}
