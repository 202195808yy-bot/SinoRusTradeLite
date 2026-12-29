package com.sinorus.tradelite.core.data

import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.pickByLang
import com.sinorus.tradelite.core.auth.OfflineLoginCheck
import com.sinorus.tradelite.core.auth.SessionManager
import com.sinorus.tradelite.core.auth.UserSession
import com.sinorus.tradelite.core.database.DocumentEntity
import com.sinorus.tradelite.core.database.MessageEntity
import com.sinorus.tradelite.core.database.MessageThreadEntity
import com.sinorus.tradelite.core.database.OrderEntity
import com.sinorus.tradelite.core.database.OrderStageEntity
import com.sinorus.tradelite.core.database.RequestEntity
import com.sinorus.tradelite.core.database.SyncLogDao
import com.sinorus.tradelite.core.database.SyncLogEntity
import com.sinorus.tradelite.core.database.TradeDao
import com.sinorus.tradelite.core.network.DashboardSummaryDto
import com.sinorus.tradelite.core.network.FxRatesDto
import com.sinorus.tradelite.core.network.DocumentCompletenessDto
import com.sinorus.tradelite.core.network.DocumentCreateBody
import com.sinorus.tradelite.core.network.DocumentDto
import com.sinorus.tradelite.core.network.DocumentTypeDto
import com.sinorus.tradelite.core.network.ScanResolveRequestDto
import com.sinorus.tradelite.core.network.ScanResolveResponseDto
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import com.sinorus.tradelite.core.network.IncidentCreateBody
import com.sinorus.tradelite.core.network.IncidentDto
import com.sinorus.tradelite.core.network.IncidentStatusUpdateBody
import com.sinorus.tradelite.core.network.LoginRequestDto
import com.sinorus.tradelite.core.network.LoginResponseDto
import com.sinorus.tradelite.core.network.OtpRequestDto
import com.sinorus.tradelite.core.network.OtpRequestResponseDto
import com.sinorus.tradelite.core.network.OtpVerifyDto
import org.json.JSONObject
import com.sinorus.tradelite.core.network.MessageCreateBody
import com.sinorus.tradelite.core.network.MessageDto
import com.sinorus.tradelite.core.network.MessageThreadDto
import com.sinorus.tradelite.core.network.OfferConfirmBody
import com.sinorus.tradelite.core.network.OfferCreateBody
import com.sinorus.tradelite.core.network.OfferDto
import com.sinorus.tradelite.core.network.OrderDto
import com.sinorus.tradelite.core.network.OrderStageDto
import com.sinorus.tradelite.core.network.OrganizationDto
import com.sinorus.tradelite.core.network.OrganizationListResponseDto
import com.sinorus.tradelite.core.network.SwitchOrganizationRequestDto
import com.sinorus.tradelite.core.network.PaymentConfirmBody
import com.sinorus.tradelite.core.network.PaymentDto
import com.sinorus.tradelite.core.network.ProductDto
import com.sinorus.tradelite.core.network.RequestCreateBody
import com.sinorus.tradelite.core.network.RequestDto
import com.sinorus.tradelite.core.network.ShipmentCreateBody
import com.sinorus.tradelite.core.network.StageCompleteBody
import com.sinorus.tradelite.core.network.ShipmentDto
import com.sinorus.tradelite.core.network.SyncBatchRequestDto
import com.sinorus.tradelite.core.network.SyncCarrierBody
import com.sinorus.tradelite.core.network.SyncCarrierResponseDto
import com.sinorus.tradelite.core.network.SyncOpDto
import com.sinorus.tradelite.core.network.TrackingEventCreateBody
import com.sinorus.tradelite.core.network.TrackingEventDto
import com.sinorus.tradelite.core.network.TradeLiteApi
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class LocalCacheSnapshot(
    val requests: List<RequestDto> = emptyList(),
    val orders: List<OrderDto> = emptyList(),
    val documents: List<DocumentDto> = emptyList(),
    val threads: List<MessageThreadDto> = emptyList()
)

@Singleton
class TradeRepository @Inject constructor(
    private val api: TradeLiteApi,
    private val tradeDao: TradeDao,
    private val syncLogDao: SyncLogDao,
    private val sessionManager: SessionManager
) {
    val sessionFlow = sessionManager.session
    val cachedOfflineSessionFlow = sessionManager.cachedOfflineSession
    val baseUrlFlow = sessionManager.baseUrl
    val requestsFlow: Flow<List<RequestEntity>> = tradeDao.observeRequests()
    val ordersFlow: Flow<List<OrderEntity>> = tradeDao.observeOrders()
    val syncQueueFlow: Flow<List<SyncLogEntity>> = syncLogDao.observeQueue()

    fun setBaseUrl(url: String) = sessionManager.setBaseUrl(url)
    fun logout() = sessionManager.clearSession()

    fun getChatReadWatermarks(userId: Long): Map<Long, Long> =
        sessionManager.getChatReadWatermarks(userId)

    fun markThreadRead(userId: Long, threadId: Long, lastMessageId: Long): Map<Long, Long> =
        sessionManager.markThreadRead(userId, threadId, lastMessageId)

    fun markAllThreadsRead(userId: Long, threadMaxIds: Map<Long, Long>): Map<Long, Long> =
        sessionManager.markAllThreadsRead(userId, threadMaxIds)

    suspend fun checkHealth(): Result<String> = runCatching {
        val res = api.health()
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        val body = res.body() ?: error("Empty health response")
        "${body.service} v${body.version} (${body.status})"
    }

    private fun localizeServerMessage(message: String): String {
        val trimmed = message.trim()
        if (!trimmed.contains(" / ")) return trimmed
        val parts = trimmed.split(" / ").map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size < 2) return trimmed
        val cjkRegex = Regex("[\\u4E00-\\u9FFF]")
        val cyrRegex = Regex("[\\u0400-\\u04FF]")
        return when (LocaleHelper.currentLang.value) {
            "zh" -> parts.firstOrNull { cjkRegex.containsMatchIn(it) } ?: parts.last()
            "ru" -> parts.firstOrNull { cyrRegex.containsMatchIn(it) } ?: parts.first()
            else -> parts.firstOrNull { !cjkRegex.containsMatchIn(it) && !cyrRegex.containsMatchIn(it) }
                ?: parts.first()
        }
    }

    private fun extractErrorDetail(raw: String?, fallback: String): String {
        if (raw.isNullOrBlank()) return localizeServerMessage(fallback)
        val extracted = runCatching {
            JSONObject(raw).optString("detail").takeIf { it.isNotBlank() } ?: raw.take(180)
        }.getOrDefault(raw.take(180))
        return localizeServerMessage(extracted)
    }

    private suspend fun saveLoginSession(loginInput: String, body: LoginResponseDto): UserSession {
        val previousUserId = sessionManager.session.value?.userId
            ?: sessionManager.cachedOfflineSession.value?.userId
        val previousCompanyId = sessionManager.session.value?.companyId
            ?: sessionManager.cachedOfflineSession.value?.companyId
        val p = body.profile
        val userSession = UserSession(
            userId = p.id,
            login = p.username ?: p.login ?: loginInput.trim(),
            fullName = p.fullName.ifBlank { p.username ?: loginInput.trim() },
            roleCode = p.roleCode,
            companyId = p.company ?: 1L,
            companyName = p.companyNameRu?.takeIf { it.isNotBlank() } ?: p.companyNameCn?.takeIf { it.isNotBlank() } ?: "SinoRus TradeLite",
            accessToken = body.access,
            refreshToken = body.refresh
        )
        if (previousUserId != null && previousUserId != userSession.userId) {
            clearBusinessCache()
            runCatching { syncLogDao.clearAll() }
        } else if (previousCompanyId != null && previousCompanyId != userSession.companyId) {
            clearBusinessCache()
        }
        sessionManager.saveSession(userSession)
        return userSession
    }

    fun restoreCachedSessionOffline(): UserSession? = sessionManager.restoreCachedSessionOffline()

    private fun buildDeviceOsLabel(): String {
        val mfr = android.os.Build.MANUFACTURER.orEmpty().trim()
        val model = android.os.Build.MODEL.orEmpty().trim()
        val deviceName = when {
            mfr.isBlank() -> model
            model.startsWith(mfr, ignoreCase = true) -> model
            else -> "$mfr $model"
        }.trim()
        val rel = android.os.Build.VERSION.RELEASE.orEmpty().ifBlank { "14" }
        return if (deviceName.isNotBlank()) "Android $rel · $deviceName".take(32) else "Android $rel".take(32)
    }

    suspend fun login(login: String, password: String): Result<UserSession> = try {
        val res = api.login(
            LoginRequestDto(
                username = login.trim(),
                password = password,
                platform = "android",
                osVersion = buildDeviceOsLabel(),
                appVersion = "1.0.0"
            )
        )
        if (!res.isSuccessful) {
            val detail = extractErrorDetail(res.errorBody()?.string(), "HTTP ${res.code()} Auth failed")
            Result.failure(IllegalStateException(detail))
        } else {
            val body = res.body()
            if (body == null) {
                Result.failure(IllegalStateException("Empty login payload"))
            } else {
                sessionManager.saveOfflinePasswordHash(login, password)
                Result.success(saveLoginSession(login, body))
            }
        }
    } catch (io: java.io.IOException) {
        val lang = LocaleHelper.currentLang.value
        when (val offline = sessionManager.tryOfflinePasswordLogin(login, password)) {
            is OfflineLoginCheck.Success -> Result.success(offline.session)
            is OfflineLoginCheck.WrongPassword -> Result.failure(
                IllegalArgumentException(
                    pickByLang(
                        lang,
                        "离线校验失败：密码与本机上次登录不一致",
                        "Офлайн-проверка: неверный пароль для кэшированного аккаунта",
                        "Offline check failed: password does not match cached account"
                    )
                )
            )
            is OfflineLoginCheck.NotCached -> Result.failure(
                IllegalStateException(
                    pickByLang(
                        lang,
                        "当前无网络，首次登录该账号需连接服务器验证",
                        "Нет сети: первый вход в этот аккаунт требует подключения к серверу",
                        "Offline: first login for this account requires server connection"
                    )
                )
            )
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun requestOtp(login: String): Result<OtpRequestResponseDto> = runCatching {
        val res = api.requestOtp(OtpRequestDto(login.trim()))
        if (!res.isSuccessful) {
            val detail = extractErrorDetail(res.errorBody()?.string(), "HTTP ${res.code()} OTP request failed")
            error(detail)
        }
        res.body() ?: error("Empty OTP payload")
    }

    suspend fun verifyOtp(login: String, otpCode: String): Result<UserSession> = runCatching {
        val res = api.verifyOtp(
            OtpVerifyDto(
                username = login.trim(),
                otpCode = otpCode.trim(),
                platform = "android",
                osVersion = buildDeviceOsLabel(),
                appVersion = "1.0.0"
            )
        )
        if (!res.isSuccessful) {
            val detail = extractErrorDetail(res.errorBody()?.string(), "HTTP ${res.code()} OTP verify failed")
            error(detail)
        }
        val body = res.body() ?: error("Empty OTP login payload")
        saveLoginSession(login, body)
    }

    suspend fun fetchOrganizations(): Result<OrganizationListResponseDto> = runCatching {
        val res = api.listOrganizations()
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        res.body() ?: OrganizationListResponseDto()
    }

    suspend fun switchOrganization(companyId: Long): Result<Pair<UserSession, String>> = runCatching {
        val res = api.switchOrganization(SwitchOrganizationRequestDto(companyId))
        if (!res.isSuccessful) {
            val detail = extractErrorDetail(res.errorBody()?.string(), "HTTP ${res.code()} Switch organization failed")
            error(detail)
        }
        val body = res.body() ?: error("Empty switch payload")
        val updated = saveLoginSession(body.profile.username ?: "", body)
        updated to (body.detail ?: "Organization switched")
    }

    suspend fun fetchDashboard(): Result<DashboardSummaryDto> = runCatching {
        val res = api.getDashboard()
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        res.body() ?: DashboardSummaryDto()
    }

    suspend fun fetchFxRates(): Result<FxRatesDto> = runCatching {
        val res = api.getFxRates()
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        res.body() ?: FxRatesDto()
    }

    suspend fun fetchRequests(): Result<List<RequestDto>> = runCatching {
        val res = api.listRequests()
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        val list = res.body()?.results.orEmpty()
        tradeDao.insertRequests(list.map { r ->
            val q = r.qty.toDoubleOrNull()?.toInt() ?: 1
            RequestEntity(
                id = r.id,
                clientUid = r.clientUid,
                number = r.number,
                title = r.title,
                categoryCode = r.categoryCode,
                qtyMin = q,
                qtyMax = q,
                unit = r.unit,
                currency = r.currency,
                incoterms = r.incoterms ?: "CIF",
                deadline = r.deadline ?: "",
                status = r.status,
                version = r.version
            )
        })
        list
    }

    suspend fun fetchCatalog(): Result<List<ProductDto>> = try {
        val res = api.listCatalog()
        if (res.isSuccessful && res.body() != null) Result.success(res.body()!!.results)
        else Result.failure(IllegalStateException("HTTP ${res.code()}"))
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun createOffer(
        requestId: Long,
        price: String,
        currency: String,
        moq: String,
        leadDays: Int,
        incoterms: String,
        validUntil: String
    ): Result<OfferDto> = try {
        val res = api.createOffer(
            OfferCreateBody(
                request = requestId,
                price = price,
                currency = currency,
                moq = moq,
                leadDays = leadDays,
                incoterms = incoterms,
                validUntil = validUntil
            )
        )
        if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
        else Result.failure(IllegalStateException(extractErrorDetail(res.errorBody()?.string(), "HTTP ${res.code()}")))
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun createRequest(
        title: String,
        categoryCode: String,
        qty: String,
        qtyMin: String? = null,
        qtyMax: String? = null,
        unit: String,
        targetPrice: String?,
        currency: String,
        incoterms: String,
        deadline: String?
    ): Result<RequestDto> {
        val user = sessionManager.session.value
        val uid = UUID.randomUUID().toString()
        val opUid = UUID.randomUUID().toString()
        val number = "RFQ-2026-${(1000..9999).random()}"
        val qtyMaxInt = (qtyMax ?: qty).toDoubleOrNull()?.toInt() ?: 500
        val qtyMinInt = (qtyMin ?: qty).toDoubleOrNull()?.toInt() ?: qtyMaxInt
        val localId = System.currentTimeMillis() % 1_000_000L + 10_000L

        val body = RequestCreateBody(
            clientUid = uid,
            number = number,
            buyer = user?.userId ?: 1L,
            company = user?.companyId ?: 1L,
            title = title,
            categoryCode = categoryCode,
            qty = qty,
            qtyMin = qtyMin,
            qtyMax = qtyMax,
            unit = unit,
            targetPrice = targetPrice,
            currency = currency,
            incoterms = incoterms,
            deadline = deadline,
            status = "open"
        )
        return try {
            val res = api.createRequest(body)
            if (res.isSuccessful && res.body() != null) {
                val created = res.body()!!
                tradeDao.insertRequest(
                    RequestEntity(
                        id = created.id,
                        clientUid = created.clientUid,
                        number = created.number,
                        title = created.title,
                        categoryCode = created.categoryCode,
                        qtyMin = created.qtyMin?.toDoubleOrNull()?.toInt() ?: qtyMinInt,
                        qtyMax = created.qtyMax?.toDoubleOrNull()?.toInt() ?: qtyMaxInt,
                        unit = created.unit,
                        currency = created.currency,
                        incoterms = created.incoterms ?: incoterms,
                        deadline = created.deadline ?: "",
                        status = created.status,
                        version = created.version
                    )
                )
                syncLogDao.enqueue(
                    SyncLogEntity(
                        operationUid = opUid,
                        entity = "requests",
                        orderNumber = created.number,
                        operation = "create",
                        summary = "RFQ: ${created.title} ($qtyMinInt-$qtyMaxInt ${created.unit})",
                        clientTsIso = Instant.now().toString(),
                        status = "applied"
                    )
                )
                Result.success(created)
            } else {
                val errDetail = extractErrorDetail(res.errorBody()?.string(), "HTTP ${res.code()}")
                if (res.code() in 400..499) {
                    Result.failure(IllegalArgumentException(errDetail))
                } else {
                    persistOfflineRequest(localId, uid, opUid, number, title, categoryCode, qtyMinInt, qtyMaxInt, unit, currency, incoterms, deadline)
                    Result.failure(IllegalStateException("$errDetail — saved to Room & sync_log"))
                }
            }
        } catch (e: Exception) {
            persistOfflineRequest(localId, uid, opUid, number, title, categoryCode, qtyMinInt, qtyMaxInt, unit, currency, incoterms, deadline)
            Result.failure(e)
        }
    }

    private suspend fun persistOfflineRequest(
        localId: Long,
        uid: String,
        opUid: String,
        number: String,
        title: String,
        categoryCode: String,
        qtyMinInt: Int,
        qtyMaxInt: Int,
        unit: String,
        currency: String,
        incoterms: String,
        deadline: String?
    ) {
        tradeDao.insertRequest(
            RequestEntity(
                id = localId,
                clientUid = uid,
                number = number,
                title = title,
                categoryCode = categoryCode,
                qtyMin = qtyMinInt,
                qtyMax = qtyMaxInt,
                unit = unit,
                currency = currency,
                incoterms = incoterms,
                deadline = deadline ?: "",
                status = "open",
                version = 1
            )
        )
        syncLogDao.enqueue(
            SyncLogEntity(
                operationUid = opUid,
                entity = "requests",
                orderNumber = number,
                operation = "create",
                summary = "RFQ: $title ($qtyMinInt-$qtyMaxInt $unit)",
                clientTsIso = Instant.now().toString(),
                status = "pending"
            )
        )
    }

    suspend fun compareOffers(requestId: Long): Result<List<OfferDto>> = runCatching {
        val res = api.compareOffers(requestId)
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        res.body().orEmpty()
    }

    fun computeOrderSignatureSha256(
        offerId: Long,
        supplierName: String,
        amount: String,
        currency: String
    ): String {
        val signer = sessionManager.session.value?.login ?: "buyer@sinorus.ru"
        val ts = Instant.now().toString().take(16)
        return sha256("63-FZ-PEP|offer=$offerId|supplier=$supplierName|amount=$amount$currency|signer=$signer|ts=$ts")
    }

    suspend fun confirmOffer(offerId: Long, signatureSha256: String): Result<OrderDto> = runCatching {
        val opUid = UUID.randomUUID().toString()
        syncLogDao.enqueue(
            SyncLogEntity(
                operationUid = opUid,
                entity = "orders",
                orderNumber = "OFFER-$offerId",
                operation = "create",
                summary = "E-Sign 63-FZ SHA-256: ${signatureSha256.take(16)}...",
                clientTsIso = Instant.now().toString(),
                status = "pending"
            )
        )
        val res = api.confirmOffer(offerId, OfferConfirmBody(signatureSha256))
        if (!res.isSuccessful) error("HTTP ${res.code()}: ${res.errorBody()?.string()?.take(120)}")
        val order = res.body() ?: error("Empty order response")
        syncLogDao.updateStatus(opUid, "applied")
        cacheOrders(listOf(order))
        order
    }

    suspend fun fetchOrders(): Result<List<OrderDto>> = runCatching {
        val res = api.listOrders()
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        val list = res.body()?.results.orEmpty()
        cacheOrders(list)
        list
    }

    suspend fun completeStage(
        orderId: Long,
        orderNumber: String,
        stageCode: String,
        actualDate: String? = null,
        note: String = "",
        photoUrl: String = ""
    ): Result<OrderStageDto> {
        return try {
            val res = api.completeStage(orderId, stageCode, StageCompleteBody(actualDate, note, photoUrl))
            if (res.isSuccessful && res.body() != null) {
                val dto = res.body()!!
                tradeDao.completeStage(dto.id, dto.actualDate ?: Instant.now().toString().take(10))
                Result.success(dto)
            } else {
                val errDetail = extractErrorDetail(res.errorBody()?.string(), "HTTP ${res.code()}")
                if (res.code() in 400..499) {
                    Result.failure(IllegalStateException(errDetail))
                } else {
                    enqueueOffline("order_stages", orderNumber, "update", "Complete stage $stageCode")
                    Result.failure(IllegalStateException("$errDetail — queued offline"))
                }
            }
        } catch (e: Exception) {
            enqueueOffline("order_stages", orderNumber, "update", "Complete stage $stageCode")
            Result.failure(e)
        }
    }

    suspend fun createShipment(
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
        createFreightInvoice: Boolean = false
    ): Result<ShipmentDto> = try {
        val depIso = if (!departureDate.isNullOrBlank()) "${departureDate.trim()}T09:00:00Z" else null
        val res = api.createShipment(
            ShipmentCreateBody(
                order = orderId,
                vehicleNo = vehicleNo,
                trackingNo = trackingNo?.ifBlank { null },
                departureAt = depIso,
                shippedQty = shippedQty,
                docRef = docRef,
                transportMode = transportMode,
                freightCost = freightCost,
                freightCurrency = freightCurrency,
                freightPayer = freightPayer,
                createFreightInvoice = createFreightInvoice
            )
        )
        if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
        else Result.failure(IllegalStateException(extractErrorDetail(res.errorBody()?.string(), "HTTP ${res.code()}")))
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun fetchIncidents(orderId: Long? = null): Result<List<IncidentDto>> = runCatching {
        val res = api.listIncidents(orderId)
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        res.body()?.results.orEmpty()
    }

    suspend fun createIncident(
        orderId: Long,
        incidentType: String,
        description: String,
        photoUrl: String = "",
        affectedItem: String = "",
        photoBytes: ByteArray? = null,
        photoFileName: String? = null,
        photoMimeType: String = "image/jpeg"
    ): Result<IncidentDto> = try {
        val res = if (photoBytes != null && photoBytes.isNotEmpty()) {
            val textPlain = "text/plain".toMediaTypeOrNull()
            val fileMedia = photoMimeType.toMediaTypeOrNull() ?: "image/jpeg".toMediaTypeOrNull()
            val fname = photoFileName?.takeIf { it.isNotBlank() } ?: "incident_${System.currentTimeMillis()}.jpg"
            api.createIncidentMultipart(
                order = orderId.toString().toRequestBody(textPlain),
                incidentType = incidentType.toRequestBody(textPlain),
                description = description.toRequestBody(textPlain),
                affectedItem = affectedItem.trim().takeIf { it.isNotEmpty() }?.toRequestBody(textPlain),
                photoFile = MultipartBody.Part.createFormData(
                    "photo_file",
                    fname,
                    photoBytes.toRequestBody(fileMedia)
                )
            )
        } else {
            api.createIncident(
                IncidentCreateBody(
                    order = orderId,
                    incidentType = incidentType,
                    description = description,
                    photoUrl = photoUrl,
                    affectedItem = affectedItem
                )
            )
        }
        if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
        else Result.failure(IllegalStateException(extractErrorDetail(res.errorBody()?.string(), "HTTP ${res.code()}")))
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateIncidentStatus(
        incidentId: Long,
        status: String,
        resolutionNote: String = ""
    ): Result<IncidentDto> = try {
        val res = api.updateIncidentStatus(
            incidentId = incidentId,
            body = IncidentStatusUpdateBody(
                status = status,
                resolutionNote = resolutionNote
            )
        )
        if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
        else Result.failure(IllegalStateException(extractErrorDetail(res.errorBody()?.string(), "HTTP ${res.code()}")))
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun fetchShipments(orderId: Long? = null): Result<List<ShipmentDto>> = runCatching {
        val res = api.listShipments(orderId)
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        res.body()?.results.orEmpty()
    }

    suspend fun addTrackingEvent(
        shipmentId: Long,
        orderNumber: String,
        location: String,
        statusCode: String
    ): Result<TrackingEventDto> {
        return try {
            val res = api.addTrackingEvent(shipmentId, TrackingEventCreateBody(location, statusCode))
            if (res.isSuccessful && res.body() != null) {
                Result.success(res.body()!!)
            } else {
                enqueueOffline("tracking_events", orderNumber, "create", "$statusCode · $location")
                Result.failure(IllegalStateException("HTTP ${res.code()} — queued offline"))
            }
        } catch (e: Exception) {
            enqueueOffline("tracking_events", orderNumber, "create", "$statusCode · $location")
            Result.failure(e)
        }
    }

    suspend fun syncCarrierTracking(
        shipmentId: Long,
        provider: String,
        trackingNo: String?
    ): Result<SyncCarrierResponseDto> {
        return try {
            val res = api.syncCarrierTracking(
                shipmentId,
                SyncCarrierBody(provider = provider, trackingNo = trackingNo?.trim()?.ifBlank { null })
            )
            if (res.isSuccessful && res.body() != null) {
                Result.success(res.body()!!)
            } else {
                val errBody = res.errorBody()?.string().orEmpty()
                val detail = Regex("\"detail\"\\s*:\\s*\"([^\"]+)\"").find(errBody)?.groupValues?.getOrNull(1)
                Result.failure(IllegalStateException(detail ?: "HTTP ${res.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordBarcodeScan(barcode: String, orderNumber: String): Result<String> {
        val shipments = fetchShipments().getOrNull().orEmpty()
        val target = shipments.firstOrNull()
        return if (target != null) {
            addTrackingEvent(
                shipmentId = target.id,
                orderNumber = target.orderNumber ?: orderNumber,
                location = "EAN-13/QR: $barcode (${target.number})",
                statusCode = "SCANNED_CHECKPOINT"
            ).map { "Synced barcode $barcode to ${target.number}" }
        } else {
            enqueueOffline("tracking_events", orderNumber, "create", "Barcode scan: $barcode")
            Result.success("Saved barcode $barcode to offline sync queue")
        }
    }

    suspend fun fetchDocuments(orderId: Long? = null): Result<List<DocumentDto>> = runCatching {
        val res = api.listDocuments(orderId)
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        val docs = res.body()?.results.orEmpty()
        tradeDao.insertDocuments(docs.map {
            DocumentEntity(
                id = it.id,
                orderId = it.order,
                typeCode = it.typeCode ?: "DOC",
                title = it.typeNameRu ?: it.fileUrl.substringAfterLast('/'),
                status = it.status,
                expiresAt = it.expiresAt
            )
        })
        docs
    }

    suspend fun fetchDocumentTypes(): Result<List<DocumentTypeDto>> = runCatching {
        val res = api.listDocumentTypes()
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        res.body().orEmpty()
    }

    suspend fun fetchDocumentCompleteness(orderId: Long? = null): Result<DocumentCompletenessDto> = runCatching {
        val res = api.getDocumentCompleteness(orderId)
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        res.body() ?: error("Empty completeness response")
    }

    suspend fun resolveBarcodeScan(
        code: String,
        orderId: Long? = null,
        orderNumber: String = "TR-2026-0418"
    ): Result<ScanResolveResponseDto> {
        return try {
            val res = api.resolveBarcode(ScanResolveRequestDto(code = code, orderId = orderId))
            if (res.isSuccessful && res.body() != null) {
                Result.success(res.body()!!)
            } else if (res.code() in 400..499) {
                val errBody = res.errorBody()?.string().orEmpty()
                val detail = Regex("\"detail\"\\s*:\\s*\"([^\"]+)\"").find(errBody)?.groupValues?.getOrNull(1)
                val fallback = if (res.code() == 403) {
                    "HTTP 403: 仅供应商/物流/报关代理可执行扫码核验"
                } else {
                    "HTTP ${res.code()}: 未识别到有效的订单、运单、单证或条码格式"
                }
                Result.failure(IllegalStateException(detail ?: fallback))
            } else {
                enqueueOffline("tracking_events", orderNumber, "create", "Barcode scan: $code")
                Result.failure(IllegalStateException("HTTP ${res.code()} — 已写入离线同步队列"))
            }
        } catch (e: Exception) {
            enqueueOffline("tracking_events", orderNumber, "create", "Barcode scan: $code")
            Result.failure(e)
        }
    }

    suspend fun verifyDocument(docId: Long): Result<DocumentDto> = runCatching {
        val res = api.verifyDocument(docId)
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        res.body() ?: error("Empty verify response")
    }

    suspend fun rejectDocument(docId: Long): Result<DocumentDto> = runCatching {
        val res = api.rejectDocument(docId)
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        res.body() ?: error("Empty reject response")
    }

    suspend fun uploadDocumentRecord(
        orderId: Long,
        orderNumber: String,
        typeId: Long,
        fileName: String,
        fileBytes: ByteArray? = null,
        mimeType: String = "application/octet-stream",
        expiresAt: String? = null
    ): Result<DocumentDto> {
        val userId = sessionManager.session.value?.userId ?: 1L
        val hash = if (fileBytes != null) {
            MessageDigest.getInstance("SHA-256").digest(fileBytes).joinToString("") { "%02x".format(it) }
        } else {
            sha256("$orderNumber:$fileName:${System.currentTimeMillis()}")
        }
        return try {
            val res = if (fileBytes != null) {
                val orderPart = orderId.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                val typePart = typeId.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                val expPart = expiresAt?.takeIf { it.isNotBlank() }?.toRequestBody("text/plain".toMediaTypeOrNull())
                val fileBody = fileBytes.toRequestBody(mimeType.toMediaTypeOrNull())
                val filePart = MultipartBody.Part.createFormData("file", fileName, fileBody)
                api.uploadDocumentMultipart(orderPart, typePart, expPart, filePart)
            } else {
                val body = DocumentCreateBody(
                    order = orderId,
                    type = typeId,
                    fileUrl = "s3://tradelite-documents/orders/$orderNumber/$fileName",
                    fileHash = hash,
                    sizeKb = 512,
                    uploadedBy = userId,
                    expiresAt = expiresAt?.takeIf { it.isNotBlank() }
                )
                api.createDocument(body)
            }
            if (res.isSuccessful && res.body() != null) {
                Result.success(res.body()!!)
            } else if (res.code() in 400..499) {
                val lang = LocaleHelper.currentLang.value
                val fallback = when (res.code()) {
                    403 -> pickByLang(lang, "当前角色无该类型单证上传权限", "У вашей роли нет прав на загрузку этого документа", "Your role cannot upload this document type")
                    409 -> pickByLang(lang, "该类型单证已核验归档，无法重复上传", "Документ этого типа уже проверен и закреплён", "This document type is already verified and locked")
                    else -> pickByLang(lang, "上传失败 (HTTP ${res.code()})", "Ошибка загрузки (HTTP ${res.code()})", "Upload failed (HTTP ${res.code()})")
                }
                val detail = extractErrorDetail(res.errorBody()?.string(), fallback)
                Result.failure(IllegalStateException(detail))
            } else {
                enqueueOffline("documents", orderNumber, "create", "Upload $fileName (SHA-256 ${hash.take(8)})")
                Result.failure(IllegalStateException("HTTP ${res.code()} — queued offline"))
            }
        } catch (e: Exception) {
            enqueueOffline("documents", orderNumber, "create", "Upload $fileName (SHA-256 ${hash.take(8)})")
            Result.failure(e)
        }
    }

    suspend fun fetchPayments(orderId: Long? = null): Result<List<PaymentDto>> = runCatching {
        val res = api.listPayments(orderId)
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        res.body()?.results.orEmpty()
    }

    suspend fun submitPayment(paymentId: Long, orderNumber: String, bankRef: String): Result<PaymentDto> {
        return try {
            val res = api.submitPayment(paymentId, PaymentConfirmBody(bankRef))
            if (res.isSuccessful && res.body() != null) {
                Result.success(res.body()!!)
            } else {
                val errBody = res.errorBody()?.string().orEmpty()
                if (res.code() in 400..499) {
                    Result.failure(IllegalStateException(extractErrorDetail(errBody, "HTTP ${res.code()}")))
                } else {
                    enqueueOffline("payments", orderNumber, "update", "Submit payment #$paymentId ($bankRef)")
                    Result.failure(IllegalStateException("HTTP ${res.code()} — queued offline"))
                }
            }
        } catch (e: Exception) {
            enqueueOffline("payments", orderNumber, "update", "Submit payment #$paymentId ($bankRef)")
            Result.failure(e)
        }
    }

    suspend fun confirmPayment(paymentId: Long, orderNumber: String, bankRef: String): Result<PaymentDto> {
        return try {
            val res = api.confirmPayment(paymentId, PaymentConfirmBody(bankRef))
            if (res.isSuccessful && res.body() != null) {
                Result.success(res.body()!!)
            } else {
                val errBody = res.errorBody()?.string().orEmpty()
                if (res.code() in 400..499) {
                    Result.failure(IllegalStateException(extractErrorDetail(errBody, "HTTP ${res.code()}")))
                } else {
                    enqueueOffline("payments", orderNumber, "update", "Confirm payment #$paymentId ($bankRef)")
                    Result.failure(IllegalStateException("HTTP ${res.code()} — queued offline"))
                }
            }
        } catch (e: Exception) {
            enqueueOffline("payments", orderNumber, "update", "Confirm payment #$paymentId ($bankRef)")
            Result.failure(e)
        }
    }

    suspend fun disputePayment(paymentId: Long): Result<PaymentDto> = runCatching {
        val res = api.disputePayment(paymentId)
        if (!res.isSuccessful || res.body() == null) {
            error(extractErrorDetail(res.errorBody()?.string().orEmpty(), "HTTP ${res.code()}"))
        }
        res.body()!!
    }

    suspend fun fetchThreads(orderId: Long? = null): Result<List<MessageThreadDto>> = runCatching {
        val res = api.listThreads(orderId)
        if (!res.isSuccessful) error("HTTP ${res.code()}")
        val threads = res.body()?.results.orEmpty()
        tradeDao.insertThreads(
            threads.map { t ->
                MessageThreadEntity(
                    id = t.id,
                    orderNumber = t.orderNumber ?: "",
                    subject = t.subject
                )
            }
        )
        threads.forEach { t ->
            tradeDao.insertMessages(t.messages.map { m ->
                MessageEntity(
                    id = m.id,
                    threadId = m.thread,
                    senderName = m.senderName ?: "User #${m.sender}",
                    bodyOriginal = m.bodyOriginal,
                    bodyTranslated = m.bodyTranslated ?: ""
                )
            })
        }
        threads
    }

    suspend fun loadLocalCacheSnapshot(): LocalCacheSnapshot = runCatching {
        val cachedRequests = tradeDao.getRequestsOnce().map { r ->
            RequestDto(
                id = r.id,
                clientUid = r.clientUid,
                number = r.number,
                title = r.title,
                categoryCode = r.categoryCode,
                qty = r.qtyMax.toString(),
                qtyMin = r.qtyMin.toString(),
                qtyMax = r.qtyMax.toString(),
                unit = r.unit,
                currency = r.currency,
                incoterms = r.incoterms,
                deadline = r.deadline.takeIf { it.isNotBlank() },
                status = r.status,
                version = r.version
            )
        }
        val stagesByOrder = tradeDao.getAllStagesOnce().groupBy { it.orderId }
        val cachedOrders = tradeDao.getOrdersOnce().map { o ->
            OrderDto(
                id = o.id,
                number = o.number,
                request = 0L,
                offer = 0L,
                supplierCompanyRu = o.supplierName,
                supplierCompanyCn = o.supplierName,
                requestTitle = o.itemTitle,
                totalAmount = o.totalAmount.toString(),
                currency = o.currency,
                status = o.status,
                version = o.version,
                stages = stagesByOrder[o.id].orEmpty().map { s ->
                    OrderStageDto(
                        id = s.id,
                        order = s.orderId,
                        stageCode = s.stageCode,
                        plannedDate = s.plannedDate,
                        actualDate = s.actualDate,
                        status = s.status,
                        version = s.version
                    )
                }
            )
        }
        val orderNumById = cachedOrders.associate { it.id to it.number }
        val cachedDocs = tradeDao.getAllDocumentsOnce().map { d ->
            DocumentDto(
                id = d.id,
                order = d.orderId,
                orderNumber = orderNumById[d.orderId],
                typeCode = d.typeCode,
                typeNameRu = d.title,
                typeNameCn = d.title,
                status = d.status,
                expiresAt = d.expiresAt
            )
        }
        val orderIdByNum = cachedOrders.associate { it.number to it.id }
        val msgsByThread = tradeDao.getAllMessagesOnce().groupBy { it.threadId }
        val savedThreads = tradeDao.getThreadsOnce()
        val cachedThreads = if (savedThreads.isNotEmpty()) {
            savedThreads.map { t ->
                MessageThreadDto(
                    id = t.id,
                    order = orderIdByNum[t.orderNumber] ?: 0L,
                    orderNumber = t.orderNumber.takeIf { it.isNotBlank() },
                    subject = t.subject,
                    messages = msgsByThread[t.id].orEmpty().map { m ->
                        MessageDto(
                            id = m.id,
                            thread = m.threadId,
                            sender = 0L,
                            senderName = m.senderName,
                            bodyOriginal = m.bodyOriginal,
                            bodyTranslated = m.bodyTranslated
                        )
                    }
                )
            }
        } else {
            msgsByThread.entries.map { (tid, list) ->
                MessageThreadDto(
                    id = tid,
                    order = 0L,
                    subject = "Thread #$tid",
                    messages = list.map { m ->
                        MessageDto(
                            id = m.id,
                            thread = m.threadId,
                            sender = 0L,
                            senderName = m.senderName,
                            bodyOriginal = m.bodyOriginal,
                            bodyTranslated = m.bodyTranslated
                        )
                    }
                )
            }
        }
        LocalCacheSnapshot(
            requests = cachedRequests,
            orders = cachedOrders,
            documents = cachedDocs,
            threads = cachedThreads
        )
    }.getOrElse { LocalCacheSnapshot() }

    private suspend fun clearBusinessCache() {
        runCatching {
            tradeDao.clearRequests()
            tradeDao.clearOrders()
            tradeDao.clearStages()
            tradeDao.clearDocuments()
            tradeDao.clearThreads()
            tradeDao.clearMessages()
        }
    }

    suspend fun sendMessage(threadId: Long, text: String, srcLang: String, dstLang: String): Result<MessageDto> {
        val userId = sessionManager.session.value?.userId ?: 1L
        val trimmed = text.trim()
        return try {
            val res = api.sendMessage(MessageCreateBody(threadId, userId, trimmed, srcLang, dstLang))
            if (res.isSuccessful && res.body() != null) {
                Result.success(res.body()!!)
            } else {
                enqueueOffline("messages", "THREAD-$threadId", "create", trimmed.take(2000))
                Result.failure(IllegalStateException("HTTP ${res.code()} — queued offline"))
            }
        } catch (e: Exception) {
            enqueueOffline("messages", "THREAD-$threadId", "create", trimmed.take(2000))
            Result.failure(e)
        }
    }

    private fun detectMessageLangPair(text: String): Pair<String, String> = when {
        text.any { it.code in 0x4E00..0x9FFF } -> "zh-CN" to "ru-RU"
        text.any { it.code in 0x0400..0x04FF } -> "ru-RU" to "zh-CN"
        else -> "en" to "ru-RU"
    }

    suspend fun clearAppliedSyncLogs(): Int = runCatching {
        syncLogDao.clearApplied()
    }.getOrDefault(0)

    suspend fun enqueueOffline(entity: String, orderNumber: String, operation: String, summary: String) {
        syncLogDao.enqueue(
            SyncLogEntity(
                operationUid = UUID.randomUUID().toString(),
                entity = entity,
                orderNumber = orderNumber,
                operation = operation,
                summary = summary,
                clientTsIso = Instant.now().toString(),
                status = "pending"
            )
        )
    }

    suspend fun syncPendingNow(): Result<Int> = runCatching {
        val pending = syncLogDao.getPendingOnce()
        if (pending.isEmpty()) return@runCatching 0

        val (messageOps, otherOps) = pending.partition { op ->
            op.entity.equals("messages", ignoreCase = true) &&
                op.operation.equals("create", ignoreCase = true) &&
                op.orderNumber.startsWith("THREAD-")
        }

        val userId = sessionManager.session.value?.userId ?: 1L
        var appliedCount = 0
        val replayedForAudit = mutableListOf<SyncLogEntity>()
        var firstMessageError: Throwable? = null

        for (op in messageOps) {
            val threadId = op.orderNumber.removePrefix("THREAD-").toLongOrNull()
            val bodyText = op.summary.trim()
            if (threadId == null || threadId <= 0L || bodyText.isEmpty()) {
                syncLogDao.updateStatus(op.operationUid, "rejected")
                continue
            }
            val (srcLang, dstLang) = detectMessageLangPair(bodyText)
            try {
                val msgRes = api.sendMessage(MessageCreateBody(threadId, userId, bodyText, srcLang, dstLang))
                if (msgRes.isSuccessful && msgRes.body() != null) {
                    syncLogDao.updateStatus(op.operationUid, "applied")
                    appliedCount += 1
                    replayedForAudit.add(op)
                } else if (firstMessageError == null) {
                    firstMessageError = IllegalStateException("HTTP ${msgRes.code()}")
                }
            } catch (e: Exception) {
                if (firstMessageError == null) firstMessageError = e
            }
        }

        val batchOps = otherOps + replayedForAudit
        if (batchOps.isNotEmpty()) {
            val otherOpUids = otherOps.map { it.operationUid }.toSet()
            val batch = SyncBatchRequestDto(
                operations = batchOps.map { op ->
                    SyncOpDto(
                        operationUid = op.operationUid,
                        entity = op.entity,
                        operation = op.operation.lowercase(),
                        baseVersion = 1,
                        payload = mapOf(
                            "order_number" to op.orderNumber,
                            "summary" to op.summary
                        ),
                        clientTs = op.clientTsIso
                    )
                }
            )
            try {
                val res = api.syncBatch(batch)
                if (!res.isSuccessful) error("HTTP ${res.code()}")
                val results = res.body()?.results.orEmpty()
                results.forEach { r ->
                    if (r.operationUid in otherOpUids) {
                        syncLogDao.updateStatus(r.operationUid, r.status)
                    }
                }
                appliedCount += results.count { it.status == "applied" && it.operationUid in otherOpUids }
            } catch (e: Exception) {
                if (otherOps.isNotEmpty() && appliedCount == 0) {
                    throw e
                }
            }
        }

        if (appliedCount == 0 && firstMessageError != null) {
            throw firstMessageError
        }
        appliedCount
    }

    private suspend fun cacheOrders(orders: List<OrderDto>) {
        tradeDao.insertOrders(orders.map { o ->
            OrderEntity(
                id = o.id,
                number = o.number,
                supplierName = o.supplierCompanyRu ?: o.supplierCompanyCn ?: "Supplier",
                itemTitle = o.requestTitle ?: o.number,
                totalAmount = o.totalAmount.toDoubleOrNull() ?: 0.0,
                currency = o.currency,
                status = o.status,
                version = o.version
            )
        })
        orders.forEach { o ->
            if (o.stages.isNotEmpty()) {
                tradeDao.insertStages(o.stages.map { s ->
                    OrderStageEntity(
                        id = s.id,
                        orderId = s.order,
                        stageCode = s.stageCode,
                        title = stageDisplayName(s.stageCode),
                        plannedDate = s.plannedDate,
                        actualDate = s.actualDate,
                        status = s.status,
                        version = s.version
                    )
                })
            }
        }
    }

    private fun stageDisplayName(code: String): String = when (code) {
        "SPEC_SIGNED" -> "1. Спецификация подписана / 规格签约"
        "PRODUCTION" -> "2. Производство / 备货生产"
        "PACKING" -> "3. Упаковка и маркировка / 打包贴标"
        "DISPATCHED" -> "4. Отгрузка партии / 批次发运"
        "CUSTOMS" -> "5. Таможня / 口岸报关"
        "DELIVERED" -> "6. Приёмка на складе / 签收完成"
        "SETTLED" -> "7. Расчёты и закрытие / 财务结算归档"
        else -> code
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
