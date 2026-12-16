package com.sinorus.tradelite

import com.sinorus.tradelite.core.database.OrderEntity
import com.sinorus.tradelite.core.database.SyncLogEntity
import com.sinorus.tradelite.core.network.SyncBatchRequestDto
import com.sinorus.tradelite.core.network.SyncOpDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class TradeLiteCoreUnitTest {

    @Test
    fun bestSupplierOfferMatchesOrderTotal() {
        val offersCny = listOf(85400.0, 82300.0, 88900.0)
        val bestPrice = offersCny.min()
        val order = OrderEntity(
            id = 1L,
            number = "TR-2026-0418",
            supplierName = "Хэйлунцзян Текстиль",
            itemTitle = "Хлопковое волокно, сорт 2",
            totalAmount = bestPrice,
            currency = "CNY",
            status = "in_progress"
        )
        assertEquals(82300.0, order.totalAmount, 0.001)
        assertEquals("CNY", order.currency)
    }

    @Test
    fun syncLogEntriesUseUniqueIdempotentUids() {
        val op1 = SyncLogEntity(
            operationUid = UUID.randomUUID().toString(),
            entity = "order_stages",
            orderNumber = "TR-2026-0418",
            operation = "INSERT",
            summary = "PL-2026-0917",
            clientTsIso = "2026-11-10T12:04:00Z"
        )
        val op2 = SyncLogEntity(
            operationUid = UUID.randomUUID().toString(),
            entity = "documents",
            orderNumber = "TR-2026-0418",
            operation = "INSERT",
            summary = "invoice_0418.jpg",
            clientTsIso = "2026-11-10T12:11:00Z"
        )
        assertTrue(op1.operationUid != op2.operationUid)
        assertEquals("pending", op1.status)

        val batch = SyncBatchRequestDto(
            operations = listOf(
                SyncOpDto(
                    operationUid = op1.operationUid,
                    entity = op1.entity,
                    operation = op1.operation.lowercase(),
                    baseVersion = 1,
                    payload = mapOf("order_number" to op1.orderNumber, "summary" to op1.summary),
                    clientTs = op1.clientTsIso
                ),
                SyncOpDto(
                    operationUid = op2.operationUid,
                    entity = op2.entity,
                    operation = op2.operation.lowercase(),
                    baseVersion = 1,
                    payload = mapOf("order_number" to op2.orderNumber, "summary" to op2.summary),
                    clientTs = op2.clientTsIso
                )
            )
        )
        assertEquals(2, batch.operations.size)
    }
}
