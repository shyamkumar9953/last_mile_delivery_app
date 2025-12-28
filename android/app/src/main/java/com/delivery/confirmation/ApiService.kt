package com.delivery.confirmation

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

// Request model for delivery confirmation
data class DeliveryRequest(
    val shipment_id: String,
    val otp_code: String,
    val delivered_by: String
)

// Response models
data class DeliveryResponse(
    val success: Boolean,
    val message: String,
    val data: DeliveryData? = null
)

data class DeliveryData(
    val shipment_id: String,
    val customer_name: String,
    val delivered_at: String,
    val delivered_by: String
)

data class ShipmentResponse(
    val success: Boolean,
    val data: ShipmentData? = null,
    val message: String? = null
)

data class ShipmentData(
    val id: Int,
    val shipment_id: String,
    val customer_name: String,
    val status: String,
    val delivered_at: String?,
    val delivered_by: String?,
    val created_at: String
)

// Retrofit API interface
interface ApiService {
    @POST("api/delivery/confirm")
    suspend fun confirmDelivery(@Body request: DeliveryRequest): Response<DeliveryResponse>
    
    @GET("api/delivery/{shipment_id}")
    suspend fun getShipment(@Path("shipment_id") shipmentId: String): Response<ShipmentResponse>
}
