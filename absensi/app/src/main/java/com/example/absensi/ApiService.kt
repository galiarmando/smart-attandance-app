package com.example.absensi

import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

// Model Request
data class ScanRequest(val image: String)

// Model Response
data class ScanResponse(
    val status: String,
    val nama: String?,
    val nim: Any?, // Bisa String atau Int dari server
    val timestamp: String?,
    val message: String
)


interface ApiService {
    @POST("/scan")
    fun scanFace(@Body request: ScanRequest): Call<ScanResponse>

    // Tambahkan baris ini di dalam interface ApiService Anda
    @POST("reset_test")
    fun resetAbsenHariIni(): Call<ScanResponse> // Menggunakan ScanResponse karena strukturnya mirip

    @GET("/rekap_harian")
    fun downloadRekap(): Call<ResponseBody>

    companion object {
        // GANTI URL INI DENGAN URL NGROK KAMU (Pastikan diakhiri dengan /)
        private const val BASE_URL = "https://prototype-heaving-diligent.ngrok-free.dev/"

        fun create(): ApiService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService::class.java)
        }
    }
}


