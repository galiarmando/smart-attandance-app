////package com.example.absensi
////
////import android.Manifest
////import android.content.pm.PackageManager
////import android.graphics.Bitmap
////import android.graphics.BitmapFactory
////import android.os.Bundle
////import android.speech.tts.TextToSpeech
////import android.view.View
////import android.widget.Button
////import android.widget.TextView
////import android.widget.Toast
////import androidx.appcompat.app.AppCompatActivity
////import androidx.camera.core.*
////import androidx.camera.lifecycle.ProcessCameraProvider
////import androidx.camera.view.PreviewView
////import androidx.core.app.ActivityCompat
////import androidx.core.content.ContextCompat
////import androidx.camera.core.Preview
////import java.io.ByteArrayOutputStream
////import java.util.Locale
////import java.util.concurrent.ExecutorService
////import java.util.concurrent.Executors
////import retrofit2.Call
////import retrofit2.Callback
////import retrofit2.Response
////
////class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
////
////    private lateinit var viewFinder: PreviewView
////    private lateinit var btnStartAbsen: Button
////    private lateinit var btnDownloadRekap: Button
////    private lateinit var tvStatus: TextView
////
////    private var imageCapture: ImageCapture? = null
////    private lateinit var cameraExecutor: ExecutorService
////    private lateinit var apiService: ApiService
////    private var tts: TextToSpeech? = null
////
////    // Status kontrol untuk melacak apakah loop absensi otomatis sedang berjalan
////    private var isAutoLoopActive = false
////
////    override fun onCreate(savedInstanceState: Bundle?) {
////        super.onCreate(savedInstanceState)
////        setContentView(R.layout.activity_main)
////
////        viewFinder = findViewById(R.id.viewFinder)
////        btnStartAbsen = findViewById(R.id.btnStartAbsen)
////        btnDownloadRekap = findViewById(R.id.btnDownloadRekap)
////        tvStatus = findViewById(R.id.tvStatus)
////
////        apiService = ApiService.create()
////        cameraExecutor = Executors.newSingleThreadExecutor()
////        tts = TextToSpeech(this, this)
////
////        // Minta izin kamera jika belum diizinkan
////        if (!allPermissionsGranted()) {
////            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS)
////        }
////
////        btnStartAbsen.setOnClickListener {
////            viewFinder.visibility = View.VISIBLE
////            startCamera()
////
////            // Aktifkan mode loop otomatis dan nonaktifkan tombol agar tidak bentrok
////            isAutoLoopActive = true
////            btnStartAbsen.isEnabled = false
////
////            tvStatus.text = "Status: Kamera Aktif. Mengambil gambar pertama dalam 3 detik..."
////            speakOut("Sistem absensi dimulai, silakan bersiap di depan kamera.")
////
////            // Mulai pemicu pengambilan foto pertama
////            viewFinder.postDelayed({
////                if (isAutoLoopActive) {
////                    takePhotoAndScan()
////                }
////            }, 3000)
////        }
////
////        btnDownloadRekap.setOnClickListener {
////            downloadExcelRekap()
////        }
////    }
////
////    private fun startCamera() {
////        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
////        cameraProviderFuture.addListener({
////            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()
////
////            val preview = Preview.Builder().build().also {
////                it.setSurfaceProvider(viewFinder.surfaceProvider)
////            }
////
////            // Menggunakan ImageCapture bawaan kode lama Anda (Aman dari masalah rotasi gambar terbalik)
////            imageCapture = ImageCapture.Builder()
////                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
////                .build()
////
////            // Gunakan kamera depan untuk Absensi Selfie
////            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
////
////            try {
////                cameraProvider.unbindAll()
////                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture)
////            } catch (exc: Exception) {
////                tvStatus.text = "Gagal memulai kamera: ${exc.message}"
////            }
////        }, ContextCompat.getMainExecutor(this))
////    }
////
////    private fun takePhotoAndScan() {
////        val imageCapture = imageCapture ?: return
////
////        runOnUiThread {
////            tvStatus.text = "Status: Menjepret wajah..."
////        }
////
////        imageCapture.takePicture(ContextCompat.getMainExecutor(this), object : ImageCapture.OnImageCapturedCallback() {
////            override fun onCaptureSuccess(image: ImageProxy) {
////                // Convert ImageProxy ke Base64
////                val bitmap = imageProxyToBitmap(image)
////                image.close()
////
////                val base64String = bitmapToBase64(bitmap)
////                val requestData = "data:image/jpeg;base64,$base64String"
////
////                runOnUiThread {
////                    tvStatus.text = "Status: Memproses wajah di server..."
////                }
////
////                // Kirim ke API Flask
////                apiService.scanFace(ScanRequest(requestData)).enqueue(object : Callback<ScanResponse> {
////                    override fun onResponse(call: Call<ScanResponse>, response: Response<ScanResponse>) {
////                        if (response.isSuccessful && response.body() != null) {
////                            val res = response.body()!!
////                            tvStatus.text = "Hasil: ${res.message}"
////                            speakOut(res.message) // Suara Notifikasi Otomatis (Berhasil absen / Sudah absen)
////                        } else {
////                            tvStatus.text = "Gagal memproses wajah di server."
////                            speakOut("Gagal memproses wajah.")
////                        }
////
////                        // ─── REVISI INTI: Jadwalkan pengambilan foto berikutnya otomatis ───
////                        scheduleNextScan()
////                    }
////
////                    override fun onFailure(call: Call<ScanResponse>, t: Throwable) {
////                        tvStatus.text = "Error Koneksi Ngrok: ${t.message}"
////                        speakOut("Koneksi internet bermasalah.")
////
////                        // Tetap lanjut ke antrean berikutnya meskipun koneksi sempat tersendat
////                        scheduleNextScan()
////                    }
////                })
////            }
////
////            override fun onError(exception: ImageCaptureException) {
////                tvStatus.text = "Gagal mengambil foto: ${exception.message}"
////                scheduleNextScan()
////            }
////        })
////    }
////
////    /**
////     * Beri jeda 4 detik agar mahasiswa sebelumnya bisa bergantian posisi dengan mahasiswa berikutnya,
////     * lalu lakukan penembakan jepretan kamera otomatis kembali.
////     */
////    private fun scheduleNextScan() {
////        if (!isAutoLoopActive) return
////
////        viewFinder.postDelayed({
////            runOnUiThread {
////                tvStatus.text = "Status: Mengambil gambar berikutnya dalam 3 detik..."
////            }
////
////            // Beri waktu standby singkat sebelum jepretan dilakukan
////            viewFinder.postDelayed({
////                if (isAutoLoopActive) {
////                    takePhotoAndScan()
////                }
////            }, 3000)
////
////        }, 4000) // Jeda waktu tunggu antar mahasiswa (4 detik)
////    }
////
////    private fun downloadExcelRekap() {
////        tvStatus.text = "Meminta file Excel rekap dari server..."
////        apiService.downloadRekap().enqueue(object : Callback<okhttp3.ResponseBody> {
////            override fun onResponse(call: Call<okhttp3.ResponseBody>, response: Response<okhttp3.ResponseBody>) {
////                if (response.isSuccessful) {
////                    Toast.makeText(this@MainActivity, "Rekap Berhasil Diperbarui di Server Flask!", Toast.LENGTH_LONG).show()
////                    tvStatus.text = "Status: Excel berhasil digenerate di server Flask lokal Anda!"
////                    speakOut("Rekap harian berhasil diperbarui")
////                } else {
////                    tvStatus.text = "Gagal memicu rekap harian."
////                }
////            }
////
////            override fun onFailure(call: Call<okhttp3.ResponseBody>, t: Throwable) {
////                tvStatus.text = "Error download: ${t.message}"
////            }
////        })
////    }
////
////    // --- UTILS FUNCTION ---
////    private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
////        val planeProxy = image.planes[0]
////        val buffer = planeProxy.buffer
////        val bytes = ByteArray(buffer.remaining())
////        buffer.get(bytes)
////        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
////    }
////
////    private fun bitmapToBase64(bitmap: Bitmap): String {
////        val byteArrayOutputStream = ByteArrayOutputStream()
////        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, byteArrayOutputStream)
////        val byteArray = byteArrayOutputStream.toByteArray()
////        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
////    }
////
////    override fun onInit(status: Int) {
////        if (status == TextToSpeech.SUCCESS) {
////            tts?.language = Locale("id", "ID") // Menggunakan Bahasa Indonesia
////        }
////    }
////
////    private fun speakOut(text: String) {
////        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "")
////    }
////
////    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
////        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
////    }
////
////    override fun onDestroy() {
////        super.onDestroy()
////        isAutoLoopActive = false // Stop loop ketika activity dihancurkan
////        cameraExecutor.shutdown()
////        if (tts != null) {
////            tts!!.stop()
////            tts!!.shutdown()
////        }
////    }
////
////    companion object {
////        private const val REQUEST_CODE_PERMISSIONS = 10
////        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA)
////    }
////}
//
//
//package com.example.absensi
//
//import android.Manifest
//import android.content.pm.PackageManager
//import android.graphics.Bitmap
//import android.graphics.BitmapFactory
//import android.os.Bundle
//import android.speech.tts.TextToSpeech
//import android.util.Base64
//import android.view.View
//import android.widget.Button
//import android.widget.TextView
//import android.widget.Toast
//import androidx.appcompat.app.AppCompatActivity
//import androidx.camera.core.*
//import androidx.camera.lifecycle.ProcessCameraProvider
//import androidx.camera.view.PreviewView
//import androidx.core.app.ActivityCompat
//import androidx.core.content.ContextCompat
//import java.io.ByteArrayOutputStream
//import java.util.Locale
//import java.util.concurrent.ExecutorService
//import java.util.concurrent.Executors
//import retrofit2.Call
//import retrofit2.Callback
//import retrofit2.Response
//
//class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
//
//    private lateinit var viewFinder: PreviewView
//    private lateinit var btnStartAbsen: Button
//    private lateinit var btnDownloadRekap: Button
//    private lateinit var tvStatus: TextView
//
//    private var imageCapture: ImageCapture? = null
//    private lateinit var cameraExecutor: ExecutorService
//    private lateinit var apiService: ApiService
//    private var tts: TextToSpeech? = null
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        setContentView(R.layout.activity_main)
//
//        viewFinder = findViewById(R.id.viewFinder)
//        btnStartAbsen = findViewById(R.id.btnStartAbsen)
//        btnDownloadRekap = findViewById(R.id.btnDownloadRekap)
//        tvStatus = findViewById(R.id.tvStatus)
//
//        apiService = ApiService.create()
//        cameraExecutor = Executors.newSingleThreadExecutor()
//        tts = TextToSpeech(this, this)
//
//        if (!allPermissionsGranted()) {
//            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS)
//        }
//
//        btnStartAbsen.setOnClickListener {
//            viewFinder.visibility = View.VISIBLE
//            startCamera()
//            tvStatus.text = "Status: Kamera Aktif. Mengambil gambar dalam 3 detik..."
//
//            viewFinder.postDelayed({
//                takePhotoAndScan()
//            }, 3000)
//        }
//
//        btnDownloadRekap.setOnClickListener {
//            downloadExcelRekap()
//        }
//    }
//
//    private fun startCamera() {
//        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
//
//        cameraProviderFuture.addListener({
//            val cameraProvider = cameraProviderFuture.get()
//
//            // ✅ FIX DI SINI (bukan PreviewView.Builder)
//            val preview = Preview.Builder().build().also {
//                it.setSurfaceProvider(viewFinder.surfaceProvider)
//            }
//
//            imageCapture = ImageCapture.Builder()
//                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
//                .build()
//
//            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
//
//            try {
//                cameraProvider.unbindAll()
//                cameraProvider.bindToLifecycle(
//                    this,
//                    cameraSelector,
//                    preview,
//                    imageCapture
//                )
//            } catch (exc: Exception) {
//                tvStatus.text = "Gagal memulai kamera: ${exc.message}"
//            }
//
//        }, ContextCompat.getMainExecutor(this))
//    }
//
//    private fun takePhotoAndScan() {
//        val imageCapture = imageCapture ?: return
//
//        imageCapture.takePicture(
//            ContextCompat.getMainExecutor(this),
//            object : ImageCapture.OnImageCapturedCallback() {
//
//                override fun onCaptureSuccess(image: ImageProxy) {
//                    val bitmap = imageProxyToBitmap(image)
//                    image.close()
//
//                    val base64String = bitmapToBase64(bitmap)
//                    val requestData = "data:image/jpeg;base64,$base64String"
//
//                    tvStatus.text = "Status: Memproses wajah di server..."
//
//                    apiService.scanFace(ScanRequest(requestData))
//                        .enqueue(object : Callback<ScanResponse> {
//
//                            override fun onResponse(
//                                call: Call<ScanResponse>,
//                                response: Response<ScanResponse>
//                            ) {
//                                if (response.isSuccessful && response.body() != null) {
//                                    val res = response.body()!!
//                                    tvStatus.text = "Hasil: ${res.message}"
//                                    speakOut(res.message)
//                                } else {
//                                    tvStatus.text = "Gagal memproses wajah di server."
//                                    speakOut("Gagal memproses wajah.")
//                                }
//                            }
//
//                            override fun onFailure(call: Call<ScanResponse>, t: Throwable) {
//                                tvStatus.text = "Error Koneksi: ${t.message}"
//                                speakOut("Koneksi internet bermasalah.")
//                            }
//                        })
//                }
//
//                override fun onError(exception: ImageCaptureException) {
//                    tvStatus.text = "Gagal mengambil foto: ${exception.message}"
//                }
//            }
//        )
//    }
//
//    private fun downloadExcelRekap() {
//        tvStatus.text = "Meminta file Excel rekap dari server..."
//
//        apiService.downloadRekap()
//            .enqueue(object : Callback<okhttp3.ResponseBody> {
//
//                override fun onResponse(
//                    call: Call<okhttp3.ResponseBody>,
//                    response: Response<okhttp3.ResponseBody>
//                ) {
//                    if (response.isSuccessful) {
//                        Toast.makeText(
//                            this@MainActivity,
//                            "Rekap Berhasil!",
//                            Toast.LENGTH_LONG
//                        ).show()
//
//                        tvStatus.text = "Status: Excel berhasil dibuat!"
//                        speakOut("Rekap harian berhasil diperbarui")
//                    } else {
//                        tvStatus.text = "Gagal memicu rekap."
//                    }
//                }
//
//                override fun onFailure(call: Call<okhttp3.ResponseBody>, t: Throwable) {
//                    tvStatus.text = "Error download: ${t.message}"
//                }
//            })
//    }
//
//    private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
//        val buffer = image.planes[0].buffer
//        val bytes = ByteArray(buffer.remaining())
//        buffer.get(bytes)
//        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
//    }
//
//    private fun bitmapToBase64(bitmap: Bitmap): String {
//        val stream = ByteArrayOutputStream()
//        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, stream)
//        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
//    }
//
//    override fun onInit(status: Int) {
//        if (status == TextToSpeech.SUCCESS) {
//            tts?.language = Locale("id", "ID")
//        }
//    }
//
//    private fun speakOut(text: String) {
//        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "")
//    }
//
//    private fun allPermissionsGranted() =
//        REQUIRED_PERMISSIONS.all {
//            ContextCompat.checkSelfPermission(baseContext, it) ==
//                    PackageManager.PERMISSION_GRANTED
//        }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        cameraExecutor.shutdown()
//        tts?.stop()
//        tts?.shutdown()
//    }
//
//    companion object {
//        private const val REQUEST_CODE_PERMISSIONS = 10
//        private val REQUIRED_PERMISSIONS =
//            arrayOf(Manifest.permission.CAMERA)
//    }
//}























package com.example.absensi

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.util.Base64
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var viewFinder: PreviewView
    private lateinit var btnStartAbsen: Button
    private lateinit var btnDownloadRekap: Button
    private lateinit var btnKeluar: Button
    private lateinit var tvStatus: TextView

    private var imageCapture: ImageCapture? = null
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var apiService: ApiService
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        viewFinder = findViewById(R.id.viewFinder)
        btnStartAbsen = findViewById(R.id.btnStartAbsen)
        btnDownloadRekap = findViewById(R.id.btnDownloadRekap)
        btnKeluar = findViewById(R.id.btnKeluar)
        tvStatus = findViewById(R.id.tvStatus)

        apiService = ApiService.create()
        cameraExecutor = Executors.newSingleThreadExecutor()
        tts = TextToSpeech(this, this)

        if (!allPermissionsGranted()) {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS)
        }

        // Kamera langsung dinyalakan saat aplikasi dibuka agar preview selalu stand-by
        startCamera()

        btnStartAbsen.setOnClickListener {
            viewFinder.visibility = View.VISIBLE
            btnStartAbsen.isEnabled = false // Nonaktifkan tombol sementara biar tidak double klik

            tvStatus.text = "Status: Bersiap di depan kamera... (3)"
            speakOut("Persiapan tiga detik")

            // Jeda Persiapan Detik ke-2
            viewFinder.postDelayed({
                tvStatus.text = "Status: Bersiap di depan kamera... (2)"
            }, 1000)

            // Jeda Persiapan Detik ke-1
            viewFinder.postDelayed({
                tvStatus.text = "Status: Bersiap di depan kamera... (1)"
            }, 2000)

            // Tepat pada detik ke-3, lakukan penembakan jepretan kamera (Hanya 1x jepret)
            viewFinder.postDelayed({
                takePhotoAndScan()
            }, 3000)
        }

        btnDownloadRekap.setOnClickListener {
            downloadExcelRekap()
        }

        btnKeluar.setOnClickListener {
            tvStatus.text = "Status: Memproses status absen mahasiswa lain..."

            // Memicu server Flask agar mengubah sisa mahasiswa terdaftar menjadi 'Tidak Hadir'
            apiService.resetAbsenHariIni().enqueue(object : Callback<ScanResponse> {
                override fun onResponse(call: Call<ScanResponse>, response: Response<ScanResponse>) {
                    Toast.makeText(this@MainActivity, "Sistem Berhasil Ditutup & Direkap", Toast.LENGTH_LONG).show()

                    viewFinder.postDelayed({
                        finishAffinity() // Keluar dari aplikasi
                    }, 1200)
                }

                override fun onFailure(call: Call<ScanResponse>, t: Throwable) {
                    // Jika koneksi putus, aplikasi tetap dipaksa keluar demi keamanan testing
                    finishAffinity()
                }
            })
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(viewFinder.surfaceProvider)
            }

            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    imageCapture
                )
            } catch (exc: Exception) {
                tvStatus.text = "Gagal memulai kamera: ${exc.message}"
            }

        }, ContextCompat.getMainExecutor(this))
    }

    private fun takePhotoAndScan() {
        val imageCapture = imageCapture ?: return

        runOnUiThread {
            tvStatus.text = "Status: Menjepret wajah..."
        }

        imageCapture.takePicture(
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageCapturedCallback() {

                override fun onCaptureSuccess(image: ImageProxy) {
                    val bitmap = imageProxyToBitmap(image)
                    image.close()

                    val base64String = bitmapToBase64(bitmap)
                    val requestData = "data:image/jpeg;base64,$base64String"

                    runOnUiThread {
                        tvStatus.text = "Status: Memproses wajah di server..."
                    }

                    apiService.scanFace(ScanRequest(requestData))
                        .enqueue(object : Callback<ScanResponse> {

                            override fun onResponse(
                                call: Call<ScanResponse>,
                                response: Response<ScanResponse>
                            ) {
                                if (response.isSuccessful && response.body() != null) {
                                    val res = response.body()!!
                                    tvStatus.text = "Hasil: ${res.message}"
                                    speakOut(res.message)
                                } else {
                                    tvStatus.text = "Gagal memproses wajah di server."
                                    speakOut("Gagal memproses wajah.")
                                }

                                // Aktifkan kembali tombol START ABSEN agar bisa digunakan bergantian oleh mhs lain
                                btnStartAbsen.isEnabled = true
                            }

                            override fun onFailure(call: Call<ScanResponse>, t: Throwable) {
                                tvStatus.text = "Error Koneksi: ${t.message}"
                                speakOut("Koneksi internet bermasalah.")
                                btnStartAbsen.isEnabled = true
                            }
                        })
                }

                override fun onError(exception: ImageCaptureException) {
                    tvStatus.text = "Gagal mengambil foto: ${exception.message}"
                    btnStartAbsen.isEnabled = true
                }
            }
        )
    }

    private fun downloadExcelRekap() {
        tvStatus.text = "Meminta file Excel rekap dari server..."

        apiService.downloadRekap()
            .enqueue(object : Callback<okhttp3.ResponseBody> {

                override fun onResponse(
                    call: Call<okhttp3.ResponseBody>,
                    response: Response<okhttp3.ResponseBody>
                ) {
                    if (response.isSuccessful) {
                        Toast.makeText(this@MainActivity, "Rekap Berhasil Diperbarui!", Toast.LENGTH_LONG).show()
                        tvStatus.text = "Status: Excel berhasil digenerate!"
                        speakOut("Rekap harian berhasil diperbarui")
                    } else {
                        tvStatus.text = "Gagal memicu rekap."
                    }
                }

                override fun onFailure(call: Call<okhttp3.ResponseBody>, t: Throwable) {
                    tvStatus.text = "Error download: ${t.message}"
                }
            })
    }

    private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
        val buffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, stream)
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("id", "ID")
        }
    }

    private fun speakOut(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "")
    }

    private fun allPermissionsGranted() =
        REQUIRED_PERMISSIONS.all {
            ContextCompat.checkSelfPermission(baseContext, it) ==
                    PackageManager.PERMISSION_GRANTED
        }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        tts?.stop()
        tts?.shutdown()
    }

    companion object {
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA)
    }
}