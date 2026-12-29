package com.sinorus.tradelite.core.network

import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

data class PaginatedResponse<T>(
    val count: Int = 0,
    val next: String? = null,
    val previous: String? = null,
    val results: List<T> = emptyList()
)

data class HealthDto(
    val status: String = "",
    val service: String = "",
    val version: String = ""
)

data class LoginRequestDto(
    val username: String,
    val password: String,
    val platform: String = "android",
    @SerializedName("os_version") val osVersion: String = "",
    @SerializedName("app_version") val appVersion: String = "1.0.0"
)

data class OtpRequestDto(
    val username: String
)

data class OtpRequestResponseDto(
    val detail: String = "",
    @SerializedName("expires_in") val expiresIn: Int = 300,
    val target: String = "",
    @SerializedName("demo_otp") val demoOtp: String? = null
)

data class OtpVerifyDto(
    val username: String,
    @SerializedName("otp_code") val otpCode: String,
    val platform: String = "android",
    @SerializedName("os_version") val osVersion: String = "",
    @SerializedName("app_version") val appVersion: String = "1.0.0"
)

data class UserProfileDto(
    val id: Long,
    val username: String? = null,
    val login: String? = null,
    @SerializedName("full_name") val fullName: String = "",
    val email: String? = null,
    @SerializedName("role_code") val roleCode: String = "buyer",
    val company: Long? = null,
    @SerializedName("company_name_ru") val companyNameRu: String? = null,
    @SerializedName("company_name_cn") val companyNameCn: String? = null,
    val locale: String? = null
)

data class OrganizationDto(
    @SerializedName("company_id") val companyId: Long,
    @SerializedName("name_ru") val nameRu: String = "",
    @SerializedName("name_cn") val nameCn: String = "",
    val country: String = "RU",
    @SerializedName("role_code") val roleCode: String = "buyer",
    @SerializedName("role_name_ru") val roleNameRu: String = "",
    @SerializedName("role_name_cn") val roleNameCn: String = "",
    @SerializedName("is_active") val isActive: Boolean = false,
    @SerializedName("is_primary") val isPrimary: Boolean = false,
    val permissions: List<String> = emptyList()
)

data class OrganizationListResponseDto(
    @SerializedName("active_company_id") val activeCompanyId: Long? = null,
    @SerializedName("active_role") val activeRole: String = "",
    val permissions: List<String> = emptyList(),
    val organizations: List<OrganizationDto> = emptyList()
)

data class SwitchOrganizationRequestDto(
    @SerializedName("company_id") val companyId: Long
)

data class LoginResponseDto(
    val access: String,
    val refresh: String,
    val profile: UserProfileDto,
    val detail: String? = null
)

data class DealEventDto(
    @SerializedName("event_type") val eventType: String = "",
    @SerializedName("order_id") val orderId: Long = 0,
    @SerializedName("order_number") val orderNumber: String = "",
    @SerializedName("title_zh") val titleZh: String = "",
    @SerializedName("title_ru") val titleRu: String = "",
    @SerializedName("title_en") val titleEn: String = "",
    @SerializedName("actor_name") val actorName: String = "",
    val timestamp: String = ""
)

data class DashboardSummaryDto(
    @SerializedName("attention_required") val attentionRequired: Int = 0,
    @SerializedName("active_orders") val activeOrders: Int = 0,
    @SerializedName("open_requests") val openRequests: Int = 0,
    @SerializedName("pending_stages") val pendingStages: Int = 0,
    @SerializedName("pending_payments") val pendingPayments: String? = null,
    @SerializedName("expiring_docs") val expiringDocs: Int = 0,
    @SerializedName("overdue_tasks") val overdueTasks: Int = 0,
    @SerializedName("recent_events") val recentEvents: List<DealEventDto> = emptyList()
)

data class ProductDto(
    val id: Long = 0,
    val category: Long = 1,
    @SerializedName("category_code") val categoryCode: String = "TEXTILE_RAW",
    @SerializedName("category_name_ru") val categoryNameRu: String = "",
    @SerializedName("category_name_cn") val categoryNameCn: String = "",
    @SerializedName("parent_category_code") val parentCategoryCode: String = "",
    @SerializedName("parent_category_name_ru") val parentCategoryNameRu: String = "",
    @SerializedName("parent_category_name_cn") val parentCategoryNameCn: String = "",
    @SerializedName("supplier_name_ru") val supplierNameRu: String = "",
    @SerializedName("supplier_name_cn") val supplierNameCn: String = "",
    @SerializedName("title_ru") val titleRu: String = "",
    @SerializedName("title_cn") val titleCn: String = "",
    @SerializedName("hs_code") val hsCode: String = "",
    val unit: String = "kg",
    val moq: String = "100.000",
    @SerializedName("quality_grade") val qualityGrade: String = "",
    @SerializedName("specs_ru") val specsRu: String = "",
    @SerializedName("specs_cn") val specsCn: String = "",
    @SerializedName("ref_price") val refPrice: String? = null,
    @SerializedName("ref_currency") val refCurrency: String = "CNY",
    @SerializedName("lead_days") val leadDays: Int? = null,
    @SerializedName("photo_url") val photoUrl: String = ""
)

data class OfferCreateBody(
    val request: Long,
    val price: String,
    val currency: String = "CNY",
    val moq: String = "500.000",
    @SerializedName("lead_days") val leadDays: Int = 14,
    val incoterms: String = "CIF",
    @SerializedName("valid_until") val validUntil: String = "2026-12-31",
    val status: String = "sent"
)

data class RequestDto(
    val id: Long = 0,
    @SerializedName("client_uid") val clientUid: String? = null,
    val number: String = "",
    val buyer: Long = 1,
    val company: Long = 1,
    @SerializedName("company_name_ru") val companyNameRu: String? = null,
    @SerializedName("company_name_cn") val companyNameCn: String? = null,
    val title: String = "",
    @SerializedName("title_translated") val titleTranslated: String? = null,
    @SerializedName("category_code") val categoryCode: String = "TEXTILE_RAW",
    val qty: String = "1.000",
    @SerializedName("qty_min") val qtyMin: String? = null,
    @SerializedName("qty_max") val qtyMax: String? = null,
    val unit: String = "т",
    @SerializedName("target_price") val targetPrice: String? = null,
    val currency: String = "CNY",
    val incoterms: String? = "CIF",
    val deadline: String? = null,
    val status: String = "open",
    @SerializedName("created_at") val createdAt: String? = null,
    val version: Int = 1
)

data class RequestCreateBody(
    @SerializedName("client_uid") val clientUid: String,
    val number: String,
    val buyer: Long,
    val company: Long,
    val title: String,
    @SerializedName("category_code") val categoryCode: String,
    val qty: String,
    @SerializedName("qty_min") val qtyMin: String? = null,
    @SerializedName("qty_max") val qtyMax: String? = null,
    val unit: String,
    @SerializedName("target_price") val targetPrice: String?,
    val currency: String,
    val incoterms: String,
    val deadline: String?,
    val status: String = "open"
)

data class OfferDto(
    val id: Long,
    val request: Long,
    val supplier: Long,
    @SerializedName("supplier_company") val supplierCompany: Long,
    @SerializedName("supplier_company_ru") val supplierCompanyRu: String? = null,
    @SerializedName("supplier_company_cn") val supplierCompanyCn: String? = null,
    val price: String,
    val currency: String,
    val moq: String,
    @SerializedName("lead_days") val leadDays: Int,
    val incoterms: String,
    @SerializedName("valid_until") val validUntil: String,
    val status: String
)

data class OfferConfirmBody(
    @SerializedName("signature_sha256") val signatureSha256: String
)

data class OrderStageDto(
    val id: Long,
    val order: Long,
    @SerializedName("stage_code") val stageCode: String,
    @SerializedName("planned_date") val plannedDate: String,
    @SerializedName("actual_date") val actualDate: String? = null,
    val status: String,
    val version: Int = 1
)

data class StageCompleteBody(
    @SerializedName("actual_date") val actualDate: String? = null,
    val note: String = "",
    @SerializedName("photo_url") val photoUrl: String = ""
)

data class OrderDto(
    val id: Long,
    val number: String,
    val request: Long,
    val offer: Long,
    val incoterms: String? = null,
    @SerializedName("supplier_company_ru") val supplierCompanyRu: String? = null,
    @SerializedName("supplier_company_cn") val supplierCompanyCn: String? = null,
    @SerializedName("buyer_company_ru") val buyerCompanyRu: String? = null,
    @SerializedName("buyer_company_cn") val buyerCompanyCn: String? = null,
    @SerializedName("request_title") val requestTitle: String? = null,
    @SerializedName("request_title_translated") val requestTitleTranslated: String? = null,
    @SerializedName("request_qty") val requestQty: String? = null,
    @SerializedName("request_unit") val requestUnit: String? = null,
    @SerializedName("total_amount") val totalAmount: String,
    val currency: String,
    val status: String,
    @SerializedName("signed_at") val signedAt: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    val version: Int = 1,
    val stages: List<OrderStageDto> = emptyList()
)

data class ShipmentCreateBody(
    val order: Long,
    @SerializedName("vehicle_no") val vehicleNo: String = "",
    @SerializedName("tracking_no") val trackingNo: String? = null,
    @SerializedName("departure_at") val departureAt: String? = null,
    @SerializedName("shipped_qty") val shippedQty: String = "",
    @SerializedName("doc_ref") val docRef: String = "",
    @SerializedName("transport_mode") val transportMode: String = "truck",
    @SerializedName("freight_cost") val freightCost: String = "",
    @SerializedName("freight_currency") val freightCurrency: String = "CNY",
    @SerializedName("freight_payer") val freightPayer: String = "supplier",
    @SerializedName("create_freight_invoice") val createFreightInvoice: Boolean = false
)

data class IncidentDto(
    val id: Long = 0,
    val order: Long,
    @SerializedName("order_number") val orderNumber: String? = null,
    @SerializedName("reporter_name") val reporterName: String? = null,
    @SerializedName("incident_type") val incidentType: String = "delay",
    val description: String = "",
    @SerializedName("photo_url") val photoUrl: String = "",
    val status: String = "open",
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("resolved_at") val resolvedAt: String? = null
)

data class IncidentCreateBody(
    val order: Long,
    @SerializedName("incident_type") val incidentType: String,
    val description: String,
    @SerializedName("photo_url") val photoUrl: String = "",
    @SerializedName("affected_item") val affectedItem: String = ""
)

data class IncidentStatusUpdateBody(
    val status: String,
    @SerializedName("resolution_note") val resolutionNote: String = ""
)

data class TrackingEventDto(
    val id: Long = 0,
    val shipment: Long,
    @SerializedName("event_at") val eventAt: String? = null,
    val location: String,
    @SerializedName("status_code") val statusCode: String,
    val source: String = "mobile"
)

data class TrackingEventCreateBody(
    val location: String,
    @SerializedName("status_code") val statusCode: String,
    val source: String = "mobile"
)

data class ShipmentDto(
    val id: Long,
    val order: Long,
    @SerializedName("order_number") val orderNumber: String? = null,
    val number: String,
    @SerializedName("carrier_name_ru") val carrierNameRu: String? = null,
    @SerializedName("carrier_name_cn") val carrierNameCn: String? = null,
    @SerializedName("vehicle_no") val vehicleNo: String? = null,
    @SerializedName("tracking_no") val trackingNo: String? = null,
    val status: String,
    @SerializedName("batch_index") val batchIndex: Int = 1,
    @SerializedName("total_batches") val totalBatches: Int = 1,
    @SerializedName("shipped_qty") val shippedQty: String = "",
    @SerializedName("doc_ref") val docRef: String = "",
    @SerializedName("transport_mode") val transportMode: String = "truck",
    @SerializedName("freight_cost") val freightCost: String = "",
    @SerializedName("freight_currency") val freightCurrency: String = "CNY",
    @SerializedName("freight_payer") val freightPayer: String = "supplier",
    @SerializedName("dispatch_role") val dispatchRole: String = "",
    @SerializedName("latest_location") val latestLocation: String = "",
    @SerializedName("latest_status_code") val latestStatusCode: String = "",
    val events: List<TrackingEventDto> = emptyList()
)

data class SyncCarrierBody(
    val provider: String = "17track",
    @SerializedName("tracking_no") val trackingNo: String? = null
)

data class SyncCarrierResponseDto(
    val synced: Boolean = false,
    val configured: Boolean = false,
    val provider: String = "",
    @SerializedName("tracking_no") val trackingNo: String = "",
    @SerializedName("created_count") val createdCount: Int = 0,
    val detail: String = ""
)

data class DocumentTypeDto(
    val id: Long,
    val code: String = "",
    @SerializedName("name_ru") val nameRu: String = "",
    @SerializedName("name_cn") val nameCn: String = "",
    @SerializedName("is_required") val isRequired: Boolean = true
)

data class DocumentDto(
    val id: Long,
    val order: Long,
    @SerializedName("order_number") val orderNumber: String? = null,
    @SerializedName("doc_type") val type: Long = 1,
    @SerializedName("type_code") val typeCode: String? = null,
    @SerializedName("type_name_ru") val typeNameRu: String? = null,
    @SerializedName("type_name_cn") val typeNameCn: String? = null,
    @SerializedName("is_required") val isRequired: Boolean = true,
    @SerializedName("file_url") val fileUrl: String = "",
    @SerializedName("download_url") val downloadUrl: String = "",
    @SerializedName("file_hash") val fileHash: String = "",
    @SerializedName("size_kb") val sizeKb: Int = 0,
    val status: String = "uploaded",
    @SerializedName("expires_at") val expiresAt: String? = null,
    @SerializedName("days_until_expiry") val daysUntilExpiry: Int? = null,
    @SerializedName("is_expiring_soon") val isExpiringSoon: Boolean = false,
    @SerializedName("is_expired") val isExpired: Boolean = false,
    @SerializedName("verified_by_name") val verifiedByName: String? = null
)

data class DocumentCreateBody(
    val order: Long,
    val type: Long,
    @SerializedName("file_url") val fileUrl: String,
    @SerializedName("file_hash") val fileHash: String,
    @SerializedName("size_kb") val sizeKb: Int,
    @SerializedName("uploaded_by") val uploadedBy: Long,
    val status: String = "uploaded",
    @SerializedName("expires_at") val expiresAt: String? = null
)

data class CompletenessItemDto(
    @SerializedName("doc_type_id") val docTypeId: Long,
    val code: String = "",
    @SerializedName("name_ru") val nameRu: String = "",
    @SerializedName("name_cn") val nameCn: String = "",
    @SerializedName("is_required") val isRequired: Boolean = true,
    val status: String = "missing",
    @SerializedName("document_id") val documentId: Long? = null,
    @SerializedName("expires_at") val expiresAt: String? = null
)

data class DocumentCompletenessDto(
    @SerializedName("order_id") val orderId: Long? = null,
    @SerializedName("order_number") val orderNumber: String = "",
    @SerializedName("required_count") val requiredCount: Int = 0,
    @SerializedName("uploaded_count") val uploadedCount: Int = 0,
    @SerializedName("verified_count") val verifiedCount: Int = 0,
    @SerializedName("missing_count") val missingCount: Int = 0,
    @SerializedName("completion_pct") val completionPct: Int = 0,
    val items: List<CompletenessItemDto> = emptyList()
)

data class ScanResolveRequestDto(
    val code: String,
    @SerializedName("order_id") val orderId: Long? = null
)

data class ScanResolveResponseDto(
    @SerializedName("matched_type") val matchedType: String = "",
    @SerializedName("target_route") val targetRoute: String = "documents",
    @SerializedName("target_id") val targetId: Long = 0,
    @SerializedName("order_id") val orderId: Long? = null,
    @SerializedName("order_number") val orderNumber: String = "",
    @SerializedName("title_zh") val titleZh: String = "",
    @SerializedName("title_ru") val titleRu: String = "",
    @SerializedName("title_en") val titleEn: String = "",
    val code: String = ""
)

data class PaymentDto(
    val id: Long,
    val order: Long,
    @SerializedName("order_number") val orderNumber: String? = null,
    @SerializedName("buyer_company_id") val buyerCompanyId: Long? = null,
    @SerializedName("supplier_company_id") val supplierCompanyId: Long? = null,
    @SerializedName("buyer_company_ru") val buyerCompanyRu: String? = null,
    @SerializedName("buyer_company_cn") val buyerCompanyCn: String? = null,
    @SerializedName("supplier_company_ru") val supplierCompanyRu: String? = null,
    @SerializedName("supplier_company_cn") val supplierCompanyCn: String? = null,
    val number: String,
    val amount: String,
    val currency: String,
    val method: String,
    val status: String,
    @SerializedName("bank_ref") val bankRef: String? = null,
    @SerializedName("paid_at") val paidAt: String? = null,
    @SerializedName("confirmed_by_name") val confirmedByName: String? = null,
    @SerializedName("can_submit_payment") val canSubmitPayment: Boolean = false,
    @SerializedName("can_confirm_receipt") val canConfirmReceipt: Boolean = false
)

data class PaymentConfirmBody(
    @SerializedName("bank_ref") val bankRef: String
)

data class MessageDto(
    val id: Long,
    val thread: Long,
    val sender: Long,
    @SerializedName("sender_name") val senderName: String? = null,
    @SerializedName("sender_role") val senderRole: String? = null,
    @SerializedName("body_original") val bodyOriginal: String,
    @SerializedName("body_translated") val bodyTranslated: String? = null,
    @SerializedName("src_lang") val srcLang: String = "ru-RU",
    @SerializedName("dst_lang") val dstLang: String = "zh-CN",
    @SerializedName("created_at") val createdAt: String? = null
)

data class MessageCreateBody(
    val thread: Long,
    val sender: Long,
    @SerializedName("body_original") val bodyOriginal: String,
    @SerializedName("src_lang") val srcLang: String = "ru-RU",
    @SerializedName("dst_lang") val dstLang: String = "zh-CN"
)

data class MessageThreadDto(
    val id: Long,
    val order: Long,
    @SerializedName("order_number") val orderNumber: String? = null,
    val subject: String,
    val messages: List<MessageDto> = emptyList()
)

data class SyncOpDto(
    @SerializedName("operation_uid") val operationUid: String,
    val entity: String,
    @SerializedName("entity_id") val entityId: Long? = null,
    val operation: String,
    @SerializedName("base_version") val baseVersion: Int = 1,
    val payload: Map<String, Any?> = emptyMap(),
    @SerializedName("client_ts") val clientTs: String
)

data class SyncBatchRequestDto(
    val operations: List<SyncOpDto>
)

data class SyncOpResultDto(
    @SerializedName("operation_uid") val operationUid: String,
    val status: String,
    @SerializedName("idempotent_replay") val idempotentReplay: Boolean = false,
    val error: String? = null
)

data class SyncBatchResponseDto(
    val results: List<SyncOpResultDto> = emptyList()
)

data class FxRatesDto(
    val base: String = "CNY",
    @SerializedName("cny_to_rub") val cnyToRub: Double = 13.20,
    @SerializedName("usd_to_cny") val usdToCny: Double = 7.20,
    @SerializedName("usd_to_rub") val usdToRub: Double = 95.04,
    val source: String = "FALLBACK",
    @SerializedName("is_live") val isLive: Boolean = false,
    @SerializedName("updated_at") val updatedAt: String? = null
)

/**
 * Retrofit 3.0 REST API contract aligned 1:1 with sinorus_tradelite_web (Web + Android unified backend)
 * and the 153-page VlSU explanatory note (/api/v1/auth/login/, /api/v1/rfq/, /api/v1/offers/, /api/v1/orders/, /api/v1/documents/upload/, /api/v1/sync/batch/).
 */
interface TradeLiteApi {

    @GET("api/v1/health/")
    suspend fun health(): Response<HealthDto>

    @POST("api/v1/auth/login/")
    suspend fun login(@Body request: LoginRequestDto): Response<LoginResponseDto>

    @POST("api/v1/auth/otp/request/")
    suspend fun requestOtp(@Body request: OtpRequestDto): Response<OtpRequestResponseDto>

    @POST("api/v1/auth/otp/verify/")
    suspend fun verifyOtp(@Body request: OtpVerifyDto): Response<LoginResponseDto>

    @GET("api/v1/organizations/")
    suspend fun listOrganizations(): Response<OrganizationListResponseDto>

    @POST("api/v1/organizations/switch/")
    suspend fun switchOrganization(@Body request: SwitchOrganizationRequestDto): Response<LoginResponseDto>

    @GET("api/v1/dashboard/")
    suspend fun getDashboard(): Response<DashboardSummaryDto>

    @GET("api/v1/catalog/")
    suspend fun listCatalog(): Response<PaginatedResponse<ProductDto>>

    @GET("api/v1/rfq/")
    suspend fun listRequests(): Response<PaginatedResponse<RequestDto>>

    @POST("api/v1/rfq/")
    suspend fun createRequest(@Body body: RequestCreateBody): Response<RequestDto>

    @GET("api/v1/rfq/{id}/compare_offers/")
    suspend fun compareOffers(@Path("id") requestId: Long): Response<List<OfferDto>>

    @POST("api/v1/offers/")
    suspend fun createOffer(@Body body: OfferCreateBody): Response<OfferDto>

    @POST("api/v1/offers/{id}/confirm/")
    suspend fun confirmOffer(
        @Path("id") offerId: Long,
        @Body body: OfferConfirmBody = OfferConfirmBody("")
    ): Response<OrderDto>

    @GET("api/v1/orders/")
    suspend fun listOrders(): Response<PaginatedResponse<OrderDto>>

    @POST("api/v1/orders/{id}/sign/")
    suspend fun signOrder(
        @Path("id") orderId: Long,
        @Body body: OfferConfirmBody
    ): Response<OrderDto>

    @POST("api/v1/orders/{id}/stages/{stageCode}/complete/")
    suspend fun completeStage(
        @Path("id") orderId: Long,
        @Path("stageCode") stageCode: String,
        @Body body: StageCompleteBody = StageCompleteBody()
    ): Response<OrderStageDto>

    @GET("api/v1/incidents/")
    suspend fun listIncidents(@Query("order") orderId: Long? = null): Response<PaginatedResponse<IncidentDto>>

    @POST("api/v1/incidents/")
    suspend fun createIncident(@Body body: IncidentCreateBody): Response<IncidentDto>

    @Multipart
    @POST("api/v1/incidents/")
    suspend fun createIncidentMultipart(
        @Part("order") order: RequestBody,
        @Part("incident_type") incidentType: RequestBody,
        @Part("description") description: RequestBody,
        @Part("affected_item") affectedItem: RequestBody?,
        @Part photoFile: MultipartBody.Part
    ): Response<IncidentDto>

    @POST("api/v1/incidents/{id}/status/")
    suspend fun updateIncidentStatus(
        @Path("id") incidentId: Long,
        @Body body: IncidentStatusUpdateBody
    ): Response<IncidentDto>

    @GET("api/v1/shipments/")
    suspend fun listShipments(@Query("order") orderId: Long? = null): Response<PaginatedResponse<ShipmentDto>>

    @POST("api/v1/shipments/")
    suspend fun createShipment(@Body body: ShipmentCreateBody): Response<ShipmentDto>

    @POST("api/v1/shipments/{id}/add_event/")
    suspend fun addTrackingEvent(
        @Path("id") shipmentId: Long,
        @Body body: TrackingEventCreateBody
    ): Response<TrackingEventDto>

    @POST("api/v1/shipments/{id}/sync_carrier/")
    suspend fun syncCarrierTracking(
        @Path("id") shipmentId: Long,
        @Body body: SyncCarrierBody
    ): Response<SyncCarrierResponseDto>

    @GET("api/v1/documents/")
    suspend fun listDocuments(@Query("order") orderId: Long? = null): Response<PaginatedResponse<DocumentDto>>

    @GET("api/v1/documents/types/")
    suspend fun listDocumentTypes(): Response<List<DocumentTypeDto>>

    @GET("api/v1/documents/completeness/")
    suspend fun getDocumentCompleteness(@Query("order") orderId: Long? = null): Response<DocumentCompletenessDto>

    @POST("api/v1/documents/upload/")
    suspend fun createDocument(@Body body: DocumentCreateBody): Response<DocumentDto>

    @Multipart
    @POST("api/v1/documents/upload/")
    suspend fun uploadDocumentMultipart(
        @Part("order") order: RequestBody,
        @Part("doc_type") docType: RequestBody,
        @Part("expires_at") expiresAt: RequestBody?,
        @Part file: MultipartBody.Part
    ): Response<DocumentDto>

    @POST("api/v1/documents/{id}/verify/")
    suspend fun verifyDocument(@Path("id") docId: Long): Response<DocumentDto>

    @POST("api/v1/documents/{id}/reject/")
    suspend fun rejectDocument(@Path("id") docId: Long): Response<DocumentDto>

    @POST("api/v1/documents/scan_resolve/")
    suspend fun resolveBarcode(@Body body: ScanResolveRequestDto): Response<ScanResolveResponseDto>

    @GET("api/v1/payments/")
    suspend fun listPayments(@Query("order") orderId: Long? = null): Response<PaginatedResponse<PaymentDto>>

    @POST("api/v1/payments/{id}/submit-payment/")
    suspend fun submitPayment(
        @Path("id") paymentId: Long,
        @Body body: PaymentConfirmBody
    ): Response<PaymentDto>

    @POST("api/v1/payments/{id}/confirm/")
    suspend fun confirmPayment(
        @Path("id") paymentId: Long,
        @Body body: PaymentConfirmBody
    ): Response<PaymentDto>

    @POST("api/v1/payments/{id}/dispute/")
    suspend fun disputePayment(
        @Path("id") paymentId: Long
    ): Response<PaymentDto>

    @GET("api/v1/threads/")
    suspend fun listThreads(@Query("order") orderId: Long? = null): Response<PaginatedResponse<MessageThreadDto>>

    @POST("api/v1/messages/")
    suspend fun sendMessage(@Body body: MessageCreateBody): Response<MessageDto>

    @POST("api/v1/sync/batch/")
    suspend fun syncBatch(@Body batch: SyncBatchRequestDto): Response<SyncBatchResponseDto>

    @GET("api/v1/fx/rates/")
    suspend fun getFxRates(): Response<FxRatesDto>

    @POST("api/v1/devices/register-token/")
    suspend fun registerDeviceToken(@Body body: DeviceTokenRegisterBody): Response<DeviceTokenDto>

    @POST("api/v1/devices/unregister-token/")
    suspend fun unregisterDeviceToken(@Body body: DeviceTokenUnregisterBody): Response<Map<String, Any>>
}

data class DeviceTokenRegisterBody(
    @SerializedName("push_token") val pushToken: String,
    val platform: String = "android",
    @SerializedName("os_version") val osVersion: String = "",
    @SerializedName("app_version") val appVersion: String = "1.0.0"
)

data class DeviceTokenUnregisterBody(
    @SerializedName("push_token") val pushToken: String
)

data class DeviceTokenDto(
    val id: Long,
    val platform: String,
    @SerializedName("os_version") val osVersion: String? = null,
    @SerializedName("app_version") val appVersion: String? = null,
    @SerializedName("push_token") val pushToken: String? = null,
    @SerializedName("last_seen_at") val lastSeenAt: String? = null
)
