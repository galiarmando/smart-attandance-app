import cv2
import numpy as np
import face_recognition
import pickle
import base64
from flask import Flask, request, jsonify, send_file
from datetime import datetime
import pandas as pd
import os

app = Flask(__name__)

# Load Model Pickle saat Server Menyala
ENCODING_FILE = "encodings.pickle"
with open(ENCODING_FILE, "rb") as f:
    data_pickle = pickle.load(f)

known_encodings = data_pickle["encodings"]
known_metadata = data_pickle["metadata"]

# File Excel Database Absensi Lokal
EXCEL_FILE = "rekap_absensi.xlsx"

def inisialisasi_excel_jika_belum_ada():
    """Membuat file excel dengan header jika belum tersedia di server Flask"""
    if not os.path.exists(EXCEL_FILE):
        df = pd.DataFrame(columns=["Tanggal", "NIM", "Nama", "Kelas", "Jam Absen", "Keterangan"])
        df.to_excel(EXCEL_FILE, index=False)

inisialisasi_excel_jika_belum_ada()

@app.route('/scan', methods=['POST'])
def scan_face():
    try:
        data_input = request.get_json()
        if not data_input or 'image' not in data_input:
            return jsonify({"status": "ERROR", "message": "Gambar tidak dikirim"}), 400

        # Decode Base64 dari Android menjadi OpenCV Image
        image_data = data_input['image'].split(",")[1]
        image_bytes = base64.b64decode(image_data)
        nparr = np.frombuffer(image_bytes, np.uint8)
        frame = cv2.imdecode(nparr, cv2.IMREAD_COLOR)

        # Cari Wajah
        rgb = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)
        boxes = face_recognition.face_locations(rgb, model="hog")
        encodings = face_recognition.face_encodings(rgb, boxes)

        if not encodings:
            return jsonify({"status": "UNKNOWN", "message": "Wajah tidak terdeteksi!"})

        # Ambil sampel wajah pertama yang terdeteksi
        face_to_check = encodings[0]
        matches = face_recognition.compare_faces(known_encodings, face_to_check, tolerance=0.5)
        
        if True not in matches:
            return jsonify({"status": "UNKNOWN", "message": "Wajah tidak terdaftar!"})

        # Cari kecocokan terbaik (Euclidean Distance terkecil)
        face_distances = face_recognition.face_distance(known_encodings, face_to_check)
        best_match_index = np.argmin(face_distances)
        
        # Ekstrak Informasi Mahasiswa dari metadata yang cocok
        mhs = known_metadata[best_match_index]
        nama_mhs = mhs["nama"]
        nim_mhs = mhs["nim"]
        kelas_mhs = mhs["kelas"]

        # # ─── LOGIKA WAKTU ABSENSI ───
        # waktu_sekarang = datetime.now()
        # tanggal_str = waktu_sekarang.strftime("%Y-%m-%d")
        # jam_str = waktu_sekarang.strftime("%H:%M:%S")

        # ─── LOGIKA WAKTU ABSENSI ───
        waktu_sekarang = datetime.now()
        tanggal_str = waktu_sekarang.strftime("%Y-%m-%d")
        jam_str = waktu_sekarang.strftime("%H:%M:%S")

        # Atur batas waktu jam menit secara presisi
        jam_08_00 = waktu_sekarang.replace(hour=8, minute=0, second=0, microsecond=0)
        jam_08_15 = waktu_sekarang.replace(hour=8, minute=15, second=59, microsecond=0)
        
        # Penentuan status keterangan berdasarkan range jam
        if waktu_sekarang <= jam_08_00:
            keterangan = "Hadir"
        elif jam_08_00 < waktu_sekarang <= jam_08_15:
            keterangan = "Terlambat"
        else:
            keterangan = "Tidak Hadir"

        # Batas Jam Terlambat: 08:15
        jam_batas = waktu_sekarang.replace(hour=8, minute=15, second=0, microsecond=0)
        
        if waktu_sekarang > jam_batas:
            keterangan = "Terlambat"
        else:
            keterangan = "Hadir Tepat Waktu"

        # Simpan atau Update Record ke Excel
        df = pd.read_excel(EXCEL_FILE)
        
        # Cek apakah hari ini NIM tersebut sudah pernah absen?
        sudah_absen = df[(df["Tanggal"] == tanggal_str) & (df["NIM"] == int(nim_mhs))]
        
        if not sudah_absen.empty:
            return jsonify({
                "status": "SUCCESS",
                "nama": nama_mhs, "nim": nim_mhs, "timestamp": jam_str,
                "message": f"Halo {nama_mhs}, Anda sudah melakukan absensi hari ini!"
            })

        # Masukkan baris baru ke Excel
        new_row = {
            "Tanggal": tanggal_str,
            "NIM": int(nim_mhs),
            "Nama": nama_mhs,
            "Kelas": kelas_mhs,
            "Jam Absen": jam_str,
            "Keterangan": keterangan
        }
        df = pd.concat([df, pd.DataFrame([new_row])], ignore_index=True)
        df.to_excel(EXCEL_FILE, index=False)

        return jsonify({
            "status": "SUCCESS",
            "nama": nama_mhs,
            "nim": nim_mhs,
            "timestamp": jam_str,
            "message": f"Absen berhasil! Status: {keterangan}"
        })

    except Exception as e:
        return jsonify({"status": "ERROR", "message": str(e)}), 500


@app.route('/rekap_harian', methods=['GET'])
def rekap_harian():
    """
    Endpoint Otomatis: Memeriksa siapa saja mahasiswa yang ADA di dataset pickle 
    tetapi TIDAK MELAKUKAN SCAN pada tanggal hari ini, lalu menandai mereka 'Tidak Hadir' di Excel.
    """
    tanggal_hari_ini = datetime.now().strftime("%Y-%m-%d")
    df = pd.read_excel(EXCEL_FILE)

    # Ambil daftar seluruh NIM unik mahasiswa yang ada di dataset pickle
    semua_mahasiswa_terdaftar = []
    seen_nim = set()
    for item in known_metadata:
        if item["nim"] not in seen_nim:
            semua_mahasiswa_terdaftar.append(item)
            seen_nim.add(item["nim"])

    # Loop setiap mahasiswa terdaftar untuk dicek kehadirannya hari ini
    for mhs in semua_mahasiswa_terdaftar:
        nim_mhs = int(mhs["nim"])
        
        # Cari apakah NIM ini punya record absen di tanggal hari ini?
        record_hari_ini = df[(df["Tanggal"] == tanggal_hari_ini) & (df["NIM"] == nim_mhs)]
        
        if record_hari_ini.empty:
            # Jika kosong, berarti mahasiswa ini bolos / tidak scan hari ini! Masukkan ke Excel sebagai 'Tidak Hadir'
            new_row = {
                "Tanggal": tanggal_hari_ini,
                "NIM": nim_mhs,
                "Nama": mhs["nama"],
                "Kelas": mhs["kelas"],
                "Jam Absen": "-",
                "Keterangan": "Tidak Hadir"
            }
            df = pd.concat([df, pd.DataFrame([new_row])], ignore_index=True)

    df.to_excel(EXCEL_FILE, index=False)
    
    # Kirim file Excel langsung agar bisa di-download lewat browser laptop atau disimpan
    return send_file(EXCEL_FILE, as_attachment=True)

@app.route('/reset_test', methods=['POST'])
def reset_test():
    """
    Endpoint Revisi: Ketika tombol keluar di-klik, periksa siapa saja mahasiswa terdaftar
    yang belum melakukan scan hari ini, lalu tandai mereka sebagai 'Tidak Hadir' di Excel.
    """
    try:
        if not os.path.exists(EXCEL_FILE):
            inisialisasi_excel_jika_belum_ada()
            
        tanggal_hari_ini = datetime.now().strftime("%Y-%m-%d")
        df = pd.read_excel(EXCEL_FILE)

        if not df.empty:
            df["NIM"] = df["NIM"].astype(str)

        # Ambil daftar semua mahasiswa terdaftar di dataset pickle
        semua_mahasiswa_terdaftar = []
        seen_nim = set()
        for item in known_metadata:
            if item["nim"] not in seen_nim:
                semua_mahasiswa_terdaftar.append(item)
                seen_nim.add(item["nim"])

        # Cari mahasiswa yang belum ada record-nya hari ini
        for mhs in semua_mahasiswa_terdaftar:
            nim_mhs = str(mhs["nim"])
            
            # Cek apakah NIM ini sudah punya record absen (baik Hadir/Terlambat) hari ini?
            record_hari_ini = df[(df["Tanggal"] == tanggal_hari_ini) & (df["NIM"] == nim_mhs)]
            
            if record_hari_ini.empty:
                # Jika tidak ada, berarti teman Anda otomatis ditandai 'Tidak Hadir'
                new_row = {
                    "Tanggal": tanggal_hari_ini,
                    "NIM": mhs["nim"],
                    "Nama": mhs["nama"],
                    "Kelas": mhs["kelas"],
                    "Jam Absen": "-",
                    "Keterangan": "Tidak Hadir"
                }
                df = pd.concat([df, pd.DataFrame([new_row])], ignore_index=True)

        df.to_excel(EXCEL_FILE, index=False)
        return jsonify({"status": "SUCCESS", "message": "Mahasiswa lain berhasil ditandai Tidak Hadir!"})
        
    except Exception as e:
        print(f"💥 Gagal memproses auto tidak hadir: {str(e)}")
        return jsonify({"status": "ERROR", "message": str(e)}), 500

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000, debug=True)




