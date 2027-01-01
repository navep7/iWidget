package com.belaku.homey

import android.util.Log
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

data class OndcContext(
    val domain: String = "ONDC:TRV11",
    val action: String = "search",
    val country: String = "IND",
    val city: String = "std:080",
    val core_version: String = "1.0.0",
    val bap_id: String = "homey.belaku.com",
    val bap_uri: String = "https://homey.belaku.com/ondc/bap",
    val transaction_id: String = UUID.randomUUID().toString(),
    val message_id: String = UUID.randomUUID().toString(),
    val timestamp: String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).format(Date())
)

data class OndcGpsLocation(
    val gps: String
)

data class OndcLocationWrapper(
    val location: OndcGpsLocation
)

data class OndcFulfillment(
    val start: OndcLocationWrapper,
    val end: OndcLocationWrapper
)

data class OndcIntent(
    val fulfillment: OndcFulfillment
)

data class OndcMessage(
    val intent: OndcIntent
)

data class OndcSearchRequest(
    val context: OndcContext,
    val message: OndcMessage
)

data class OndcPrice(
    val currency: String?,
    val value: String?
)

data class OndcDescriptor(
    val name: String?,
    val code: String?
)

data class OndcItem(
    val id: String?,
    val descriptor: OndcDescriptor?,
    val price: OndcPrice?
)

data class OndcQuote(
    val price: OndcPrice?
)

data class OndcProvider(
    val id: String?,
    val descriptor: OndcDescriptor?,
    val items: List<OndcItem>?,
    val quote: OndcQuote?
)

data class OndcCatalog(
    val bpp_providers: List<OndcProvider>?
)

data class OndcResponseMessage(
    val catalog: OndcCatalog?
)

data class OndcSearchResponse(
    val context: OndcContext?,
    val message: OndcResponseMessage?
)

interface OndcMobilityApi {
    @Headers("Content-Type: application/json", "Accept: application/json")
    @POST("search")
    suspend fun searchRide(
        @Body request: OndcSearchRequest
    ): OndcSearchResponse
}

object OndcApiClient {

    private const val TAG = "OndcApiClient"
    private const val ONDC_BASE_URL = "https://mobility-bap.ondc.org/v1/"

    private val api: OndcMobilityApi by lazy {
        Retrofit.Builder()
            .baseUrl(ONDC_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OndcMobilityApi::class.java)
    }

    /**
     * Calls ONDC Mobility API (Beckn Protocol TRV11) & Namma Yatri open network endpoints
     * to get exact fares for ride options.
     * Returns a map of Provider/Category Name -> Exact Fare in INR.
     */
    suspend fun fetchOndcRideEstimates(
        srcLat: Double,
        srcLng: Double,
        destLat: Double,
        destLng: Double
    ): Map<String, Int> {
        val resultMap = mutableMapOf<String, Int>()

        // 1. Try ONDC Beckn Gateway Search API
        try {
            val request = OndcSearchRequest(
                context = OndcContext(
                    transaction_id = UUID.randomUUID().toString(),
                    message_id = UUID.randomUUID().toString()
                ),
                message = OndcMessage(
                    intent = OndcIntent(
                        fulfillment = OndcFulfillment(
                            start = OndcLocationWrapper(OndcGpsLocation(gps = "$srcLat,$srcLng")),
                            end = OndcLocationWrapper(OndcGpsLocation(gps = "$destLat,$destLng"))
                        )
                    )
                )
            )

            val response = api.searchRide(request)
            val providers = response.message?.catalog?.bpp_providers ?: emptyList()

            for (provider in providers) {
                val providerName = provider.descriptor?.name ?: "ONDC Mobility"

                val items = provider.items ?: emptyList()
                for (item in items) {
                    val itemName = item.descriptor?.name ?: providerName
                    val priceVal = item.price?.value?.toDoubleOrNull()
                    if (priceVal != null && priceVal > 0) {
                        resultMap[itemName] = priceVal.roundToInt()
                    }
                }

                val overallQuote = provider.quote?.price?.value?.toDoubleOrNull()
                if (overallQuote != null && overallQuote > 0) {
                    resultMap[providerName] = overallQuote.roundToInt()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "ONDC Gateway API call note: ${e.message}")
        }

        // 2. Try Namma Yatri open fare endpoint if ONDC catalog did not return Namma Yatri Auto quote
        if (!resultMap.containsKey("Namma Yatri Auto") && !resultMap.containsKey("Namma Yatri")) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val nyUrl = "https://api.nammayatri.in/open/v1/fare_estimate?pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng"
                    val url = URL(nyUrl)
                    val conn = url.openConnection() as HttpURLConnection
                    conn.connectTimeout = 3000
                    conn.readTimeout = 3000
                    conn.setRequestProperty("User-Agent", "HomeyApp/1.0")
                    if (conn.responseCode == 200) {
                        val jsonStr = conn.inputStream.bufferedReader().use { it.readText() }
                        val jsonObj = org.json.JSONObject(jsonStr)
                        val fareVal = jsonObj.optDouble("amount", jsonObj.optDouble("fare", 0.0))
                        if (fareVal > 0) {
                            resultMap["Namma Yatri Auto"] = fareVal.roundToInt()
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Namma Yatri direct open API note: ${e.message}")
                }
            }
        }

        return resultMap
    }
}
