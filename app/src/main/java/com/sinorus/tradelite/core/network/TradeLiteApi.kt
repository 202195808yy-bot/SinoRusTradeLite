package com.sinorus.tradelite.core.network

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

data class LoginRequestDto(val email: String, val password: String)
data class AuthTokenDto(val access: String, val refresh: String, val role: String)

data class RfqCreateDto(
    val clientUid: String,
    val title: String,
    val categoryCode: String,
    val qtyMin: Int,
    val qtyMax: Int,
    val incoterms: String,
    val deadline: String
)

data class OrderSignDto(
    val signatureSha256: String,
    val signedAtIso: String,
    val signerId: Long
)

data class SyncOpDto(
    val operationUid: String,
    val entity: String,
    val orderNumber: String,
    val operation: String,
    val summary: String,
    val clientTsIso: String
)

data class SyncBatchRequestDto(val deviceId: String, val operations: List<SyncOpDto>)
data class SyncBatchResponseDto(val appliedUids: List<String>, val conflictUids: List<String>)
data class DocumentUploadResponseDto(val id: Long, val sha256: String, val objectUrl: String)

/**
 * Retrofit 3.0 REST API contract matching Chapter 6.2 (Django REST Framework backend).
 */
interface TradeLiteApi {

    @POST("api/v1/auth/login/")
    suspend fun login(@Body request: LoginRequestDto): Response<AuthTokenDto>

    @GET("api/v1/rfq/")
    suspend fun listRfqs(@Header("Authorization") bearer: String): Response<List<RfqCreateDto>>

    @POST("api/v1/rfq/")
    suspend fun createRfq(
        @Header("Authorization") bearer: String,
        @Body request: RfqCreateDto
    ): Response<RfqCreateDto>

    @POST("api/v1/orders/{id}/sign/")
    suspend fun signOrder(
        @Header("Authorization") bearer: String,
        @Path("id") orderId: Long,
        @Body payload: OrderSignDto
    ): Response<Unit>

    @POST("api/v1/sync/batch/")
    suspend fun syncBatch(
        @Header("Authorization") bearer: String,
        @Body batch: SyncBatchRequestDto
    ): Response<SyncBatchResponseDto>

    @Multipart
    @POST("api/v1/documents/upload/")
    suspend fun uploadDocument(
        @Header("Authorization") bearer: String,
        @Part file: MultipartBody.Part
    ): Response<DocumentUploadResponseDto>
}
