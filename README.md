# Smart Attendance System using Face Recognition (dlib) and Android Client

Proyek ini dibangun untuk memenuhi Tugas Proyek Kelompok Mata Kuliah Pemrograman Perangkat Bergerak. Aplikasi ini mengintegrasikan fungsionalitas perangkat bergerak (Android) dengan kecerdasan buatan terpusat (Python Backend REST API) secara real-time.

## Struktur Repositori
* `absensi/` : Source code aplikasi Android menggunakan Android Studio (Kotlin), Retrofit, dan DownloadManager.
* `serverapp/` : Backend API berbasis Flask, pemrosesan wajah dlib (`face_recognition`), otomasi rekapitulasi kehadiran harian, dan ekspor database ke Microsoft Excel.

## VII. Pembagian Kontribusi Anggota

| No | Nama Mahasiswa | NIM | Akun GitHub | Peran, Deskripsi Kontribusi & Tugas |
|:--:|:---|:---:|:---|:---|
| 1 | **Gali Armando** | 5233151035 | [@galiarmando](https://github.com/galiarmando) | **Merancang dan Membuat Struktur Backend** <br>- Mengembangkan Core AI Face Recognition Engine dengan pre-trained model `dlib`. <br>- Membangun arsitektur server REST API tanpa tampilan menggunakan **Flask**. <br>- Mengonfigurasi jalur tunneling publik via **Ngrok** agar server lokal Ubuntu bisa diakses oleh Android. <br>- Menyusun logika rekap absensi harian (Tepat Waktu/Terlambat/Tidak Hadir otomatis) dan fitur ekspor `.xlsx`. <br>- Bertanggung jawab penuh terhadap manajemen dan integrasi *Source Code* ke repositori GitHub kelompok. |
| 2 | **Teguh Arif Mediansyah** | 5233151037 | - | **Merancang dan Membuat Tampilan Frontend** <br>- Merancang antarmuka pengguna (UI/UX) aplikasi mobile pada Android Studio. <br>- Mengembangkan logika aplikasi client sisi depan menggunakan bahasa pemrograman **Kotlin**. <br>- Mengintegrasikan fitur kamera native Android untuk keperluan pendaftaran wajah dan scan absensi. <br>- Mengimplementasikan pustaka **Retrofit** untuk mengirimkan data Base64 gambar ke server Flask melalui jaringan internet. <br>- Mengaktifkan komponen audio respons kustom menggunakan **MediaPlayer** dan fitur unduh berkas menggunakan **DownloadManager**. |
| 3 | **Muhammad Munawwar** | 5233151027 | - | **Menyusun Laporan dan Membuat Flowchart** <br>- Menyusun dokumen Laporan Akhir kelompok dalam format PDF sesuai dengan sistematika panduan tugas. <br>- Merancang alur jalannya sistem absensi dalam bentuk *Flowchart* (Diagram Alur). <br>- Menganalisis kebutuhan fungsional dan non-fungsional dari aplikasi *Smart Attendance*. <br>- Menyusun dokumentasi petunjuk penggunaan aplikasi pada berkas eksternal proyek. |
| 4 | **Muhammad Naufal Ilham** | 5233151034 | - | **Menyusun Laporan dan Membuat Flowchart** <br>- Menyusun dokumen Laporan Akhir kelompok dalam format PDF sesuai dengan sistematika panduan tugas. <br>- Merancang arsitektur aplikasi dan pembuatan *Use Case Diagram* untuk Desain Sistem. <br>- Mengumpulkan referensi ilmiah, dokumentasi resmi, dan tutorial pendukung yang valid untuk daftar pustaka. <br>- Mempersiapkan materi dan draf berkas *slide* presentasi kelompok untuk sesi demonstrasi kelas. |

*Catatan: Seluruh pengerjaan kode program disatukan dan di-push secara kolektif menggunakan akun GitHub Gali Armando selaku penanggung jawab repositori.*
