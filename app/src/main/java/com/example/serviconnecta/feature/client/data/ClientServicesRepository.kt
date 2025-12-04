package com.example.serviconnecta.feature.client.data

import com.example.serviconnecta.core.network.StandardResponse
import com.example.serviconnecta.feature.client.data.remote.CategoryServicesResponseDto
import com.example.serviconnecta.feature.client.data.remote.ClientApiService
import com.example.serviconnecta.feature.client.data.remote.ClientHomeResponseDto
import com.example.serviconnecta.feature.client.data.remote.CreateLocationRequestDto
import com.example.serviconnecta.feature.client.data.remote.CreatePaymentMethodRequestDto
import com.example.serviconnecta.feature.client.data.remote.CreateServiceRequestDto
import com.example.serviconnecta.feature.client.data.remote.PaymentMethodsResponseDto
import com.example.serviconnecta.feature.client.data.remote.PriceSummaryDto
import com.example.serviconnecta.feature.client.data.remote.ProviderDetailResponseDto
import com.example.serviconnecta.feature.client.data.remote.ScheduledTimeRangeDto
import com.example.serviconnecta.feature.client.data.remote.toDomain
import com.example.serviconnecta.feature.client.data.remote.toDomainBooking
import com.example.serviconnecta.feature.client.data.remote.toDomainLocation
import com.example.serviconnecta.feature.client.data.remote.toDomainServiceItem
import com.example.serviconnecta.feature.client.domain.model.Booking
import com.example.serviconnecta.feature.client.domain.model.Category
import com.example.serviconnecta.feature.client.domain.model.Location
import com.example.serviconnecta.feature.client.domain.model.PaymentMethod
import com.example.serviconnecta.feature.client.domain.model.Provider
import com.example.serviconnecta.feature.client.domain.model.ServiceItem

data class ClientHomeData(
    val userName: String,
    val deliveryAddressLabel: String,
    val categories: List<Category>,
    val topServices: List<ServiceItem>,
    val featuredWorkers: List<Provider>
)
class ClientServicesRepository(
    private val clientApi: ClientApiService
) {
    suspend fun getHome(latitude: Double, longitude: Double): ClientHomeData {
        val response = clientApi.getClientHome(latitude, longitude)

        if (!response.success) {
            throw IllegalStateException(response.message)
        }

        val data = response.data
            ?: throw IllegalStateException("Respuesta vacía del servidor")

        // 👇 aquí antes asumías que no era null
        val deliveryLabel = data.delivery_address?.label ?: "Selecciona tu ubicación"

        val categories = data.categories.map { cat ->
            Category(
                id = cat.id,
                name = cat.name,
                slug = cat.name
                    .lowercase()
                    .replace("á", "a")
                    .replace("é", "e")
                    .replace("í", "i")
                    .replace("ó", "o")
                    .replace("ú", "u"),
                iconName = cat.icon_url
            )
        }

        val services = data.top_services.map { srv ->
            ServiceItem(
                id = srv.id,
                title = srv.title,
                description = "",
                category = srv.category_id,
                price = srv.price,
                imageUrl = srv.image_url,
                rating = srv.rating,
                reviewCount = srv.reviews_count,
                provider = Provider(
                    id = srv.provider.id,
                    name = srv.provider.name,
                    photo = srv.provider.avatar_url,
                    specialty = srv.provider.profession,
                    rating = srv.rating
                )
            )
        }

        val featuredWorkers = data.featured_workers.map { w ->
            Provider(
                id = w.id,
                name = w.name,
                photo = w.avatar_url,
                specialty = w.profession,
                rating = w.rating
            )
        }

        return ClientHomeData(
            userName = data.user.full_name,
            deliveryAddressLabel = deliveryLabel,
            categories = categories,
            topServices = services,
            featuredWorkers = featuredWorkers
        )
    }

//    suspend fun getServicesByCategory(
//        categoryId: String,
//        page: Int = 1,
//        pageSize: Int = 10,
//        search: String = ""
//    ): Pair<String, List<ServiceItem>> {
//
//        val response = clientApi.getServicesByCategory(
//            categoryId = categoryId,
//            page = page,
//            pageSize = pageSize,
//            search = search
//        )
//
//        if (!response.success) {
//            throw IllegalStateException(response.message)
//        }
//
//        val data = response.data
//            ?: throw IllegalStateException("Respuesta vacía del servidor")
//
//        val categoryName = data.category.name
//
//        val services = data.services.map { dto ->
//            ServiceItem(
//                id = dto.id,
//                title = dto.title,
//                description = "",                     // no viene en el JSON
//                category = categoryName,              // usamos el nombre de la categoría
//                price = dto.price,
//                imageUrl = dto.image_url,
//                rating = dto.rating,
//                reviewCount = dto.reviews_count,
//                provider = Provider(
//                    id = dto.provider.id,
//                    name = dto.provider.name,
//                    photo = dto.provider.avatar_url,
//                    specialty = dto.provider.profession,
//                    rating = dto.rating              // aproximamos con rating del servicio
//                )
//            )
//        }
//
//        return categoryName to services
//    }

    suspend fun getServicesByCategory(categoryId: String): Pair<String, List<ServiceItem>> {
        val response: StandardResponse<CategoryServicesResponseDto> =
            clientApi.getServicesByCategory(categoryId)

        if (!response.success || response.data == null) {
            val message = response.errors?.joinToString(", ")
                ?: "Error al cargar servicios por categoría"
            throw Exception(message)
        }

        val categoryName = response.data.category.name
        val services = response.data.services.map { it.toDomainServiceItem() }

        return categoryName to services
    }

//    suspend fun getServiceDetail(serviceId: String): ServiceItem {
//        val response = clientApi.getServiceDetail(serviceId)
//
//        if (!response.success) {
//            throw IllegalStateException(response.message)
//        }
//
//        val dto = response.data
//            ?: throw IllegalStateException("Respuesta vacía del servidor")
//
//        // Mapear DTO → dominio
//        return ServiceItem(
//            id = dto.id,
//            title = dto.title,
//            description = dto.description,
//            category = dto.category.name,          // "Gasfitería"
//            price = dto.price,
//            imageUrl = dto.image_url,
//            rating = dto.rating,
//            reviewCount = dto.reviews_count,
//            provider = Provider(
//                id = dto.provider.id,
//                name = dto.provider.name,
//                photo = dto.provider.avatar_url,
//                specialty = dto.provider.profession,
//                rating = dto.rating
//            )
//        )
//    }

    suspend fun getServiceDetail(serviceId: String): ServiceItem {
        val response = clientApi.getServiceDetail(serviceId)

        if (!response.success || response.data == null) {
            val message = response.errors?.joinToString(", ")
                ?: "Error obteniendo detalle del servicio"
            throw Exception(message)
        }

        return response.data.toDomainServiceItem()
    }

    suspend fun getClientReservations(
        status: String = "ALL",
        page: Int = 1,
        pageSize: Int = 10
    ): List<Booking> {
        val response = clientApi.getServiceRequests(status, page, pageSize)

        if (!response.success) {
            throw Exception(response.errors?.joinToString())
        }

        return response.data?.requests?.map { it.toDomainBooking() } ?: emptyList()
    }

    suspend fun getClientLocations(): List<Location> {
        val response = clientApi.getClientLocations()
        if (!response.success || response.data == null) {
            throw Exception(response.errors?.joinToString()?.ifBlank { "Error al obtener ubicaciones" })
        }
        return response.data.locations.map { it.toDomainLocation() }
    }

    suspend fun createLocation(
        label: String,
        address: String
    ): Location {
        val defaultLatitude = -12.0464
        val defaultLongitude = -77.0428

        val body = CreateLocationRequestDto(
            label = label,
            full_address = address,
            latitude = defaultLatitude,
            longitude = defaultLongitude,
            set_as_default = false
        )

        val response = clientApi.createLocation(body)

        if (!response.success) {
            val errorMsg = response.errors?.firstOrNull()
                ?: response.message
                ?: "Error al crear ubicación"
            throw Exception(errorMsg)
        }

        val dto = response.data
            ?: throw Exception("Respuesta inválida al crear ubicación")

        return dto.toDomainLocation()
    }

    suspend fun getPaymentMethods(): List<PaymentMethod> {
        val response = clientApi.getPaymentMethods()

        if (!response.success) {
            val msg = response.errors?.firstOrNull()
            throw Exception(msg ?: response.message)
        }

        val dto = response.data ?: PaymentMethodsResponseDto()

        android.util.Log.d("BookingVM", "DTO.payment_methods count=${dto.payment_methods.size}")

        return dto.payment_methods.map { it.toDomain() }
    }

    suspend fun createCardPaymentMethod(
        cardNumber: String,
        cardHolderName: String,
        expMonth: Int,
        expYear: Int,
        cvv: String
    ): PaymentMethod {
        val last4 = cardNumber.takeLast(4)
        val label = "Visa terminada en $last4"

        val body = CreatePaymentMethodRequestDto(
            type = "CARD_SIMULATED",
            label = label,
            cardNumber = cardNumber,
            cardHolderName = cardHolderName,
            expMonth = expMonth,
            expYear = expYear,
            cvv = cvv
        )

        val response = clientApi.createPaymentMethod(body)

        if (!response.success) {
            val msg = response.errors?.firstOrNull()
            throw Exception(msg ?: "Error al crear método de pago")
        }

        val dto = response.data
            ?: throw Exception("Respuesta inválida al crear método de pago")

        return dto.toDomain()
    }

    suspend fun createServiceRequest(
        serviceId: String,
        locationId: String,
        scheduledDate: String,
        timeStart: String,
        timeEnd: String,
        paymentMethodId: String,
        notes: String?,
        currency: String,
        subtotal: Double,
        discount: Double,
        total: Double
    ): String {
        val body = CreateServiceRequestDto(
            service_id = serviceId,
            location_id = locationId,
            scheduled_date = scheduledDate,
            scheduled_time_range = ScheduledTimeRangeDto(
                start = timeStart,
                end = timeEnd
            ),
            payment_method_id = paymentMethodId,
            notes = notes,
            price_summary = PriceSummaryDto(
                currency = currency,
                subtotal = subtotal,
                discount = discount,
                total = total
            )
        )

        val response = clientApi.createServiceRequest(body)
        if (!response.success || response.data == null) {
            throw Exception(response.errors?.joinToString()?.ifBlank { "Error al crear solicitud" })
        }

        return response.data.request_id
    }
}
