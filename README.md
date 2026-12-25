# MotoNav LM-01 — Navigasi Motor untuk Outro Smartwatch LM-01

Project software hack siap pakai untuk mengubah **Outro Smartwatch LM-01** (`2.01"` TFT `240×296`, Bluetooth 5.4, IP68, 230mAh) menjadi **penunjuk navigasi turn-by-turn di motor** tanpa bongkar hardware dan tanpa risiko brick.

![Preview HUD MotoNav LM-01 (240x296)](assets/motonav_lm01_preview_sheet.png)

> **Download APK siap install:** [`android-app/motonav-outro-lm01.apk`](android-app/motonav-outro-lm01.apk) (**42 KB**, signed & verified, Android 8.0+ / API 26–34).  
> Lihat juga tab **Releases** untuk unduhan versi rilis terbaru.

---

## Ringkasan Fitur

- **Notification Bridge (Anti-Brick):** menangkap notifikasi navigasi live dari **Google Maps**, **Waze**, **OsmAnd**, dan **HERE WeGo** (Bahasa Indonesia & Inggris).
- **Smart Throttler:** mencegah jam bergetar terus-menerus — hanya mengirim & menggetarkan jam saat belokan berubah atau melewati checkpoint jarak (`1000m → 500m → 300m → 150m → 50m → 25m → 0m`).
- **Mode ASCII Aman (`<<`, `>>`, `^`, `U>`):** solusi jika firmware LM-01 merender panah Unicode sebagai kotak kosong (`□`).
- **Mode ID Baru (Anti-Skip):** membatalkan ID notifikasi lama dan mengirim ID baru agar aplikasi bawaan (*Da Fit / GloryFit / FitCloudPro / dll.*) tetap menggetarkan jam di tiap belokan.
- **Simulasi Rute Motor bawaan:** uji 6 tahap rute Jakarta langsung dari rumah tanpa perlu berkendara.
- **BLE 5.4 Recon & GATT Dumper:** tersedia **langsung di dalam APK Android** maupun sebagai **CLI Python** (`ble-toolkit/ble_recon.py`) untuk mengidentifikasi chipset/protokol asli Outro LM-01.
- **HUD Asset Generator `240×296`:** menghasilkan kartu panah kontras tinggi PNG + raw `RGB565` (`142.080 byte`) untuk eksperimen hack lanjutan *Direct BLE Image Push*.

---

## Kenapa pakai 2 jalur hack?

Smartwatch murah seperti Outro LM-01 memakai SoC tertutup (umumnya keluarga **JieLi / Bluetrum / Da Fit / GloryFit**). Mem-flash firmware sembarangan berisiko langsung *brick*. Karena itu project ini menyediakan **2 jalur yang realistis & aman**:

1. **Jalur 1 — Notification Bridge (`android-app/`):** langsung jalan di HP Android tanpa risiko *brick* dengan meneruskan belokan dari Google Maps/Waze/OsmAnd ke popup notifikasi jam.
2. **Jalur 2 — BLE 5.4 Recon & Renderer (`ble-toolkit/`):** memetakan UUID GATT & keluarga protokol Outro LM-01 serta menyiapkan frame `240×296` PNG + `RGB565` untuk eksperimen *Direct BLE Image Push*.

---

## Struktur Project

```text
outro-lm01-motonav/
├── android-app/
│   ├── motonav-outro-lm01.apk         # APK siap install (42 KB, sudah signed!)
│   ├── build_apk.sh                   # Script build APK cepat (aapt2 + javac + d8 + apksigner)
│   ├── AndroidManifest.xml
│   └── src/main/
│       ├── java/id/motonav/lm01/
│       │   ├── MainActivity.java      # UI kokpit gelap + preview LM-01 + simulasi rute
│       │   ├── BleReconActivity.java  # Scanner & GATT dumper BLE 5.4 di HP
│       │   ├── NavListenerService.java# NotificationListenerService (Maps/Waze/OsmAnd)
│       │   ├── NavParser.java         # Parser arah & jarak Indonesia + Inggris
│       │   ├── NavThrottler.java      # Pembatas spam getar berbasis checkpoint jarak
│       │   ├── NavFormatter.java      # Formatter Unicode & ASCII Aman untuk layar 240x296
│       │   ├── MotoNavEmitter.java    # Pengirim notifikasi high-priority (ID Baru)
│       │   ├── MotoNavPrefs.java      # Penyimpanan pengaturan
│       │   ├── NavState.java          # Model data navigasi
│       │   └── BleFingerprinter.java  # Detektor keluarga chipset/protokol BLE
│       └── res/                       # Layout XML, dark theme, ikon vektor
├── ble-toolkit/
│   ├── ble_recon.py                   # CLI Python BLE scanner, GATT dumper, probe packet
│   ├── nav_renderer.py                # Generator kartu HUD 240x296 (PNG + RGB565)
│   └── requirements.txt
├── assets/                            # Hasil render HUD 240x296 + preview sheet
└── tests/
    ├── MotoNavCoreTest.java           # 27 unit test core parser/throttler/formatter/BLE
    └── test_toolkit.py                # Test fingerprint & ukuran exact RGB565
```

---

## Cara Pakai (5 Menit Langsung Jalan)

### 1. Install APK di HP Android
Copy file `android-app/motonav-outro-lm01.apk` ke HP Android lalu install (atau lewat kabel USB + ADB):

```bash
adb install -r android-app/motonav-outro-lm01.apk
```

> Catatan: Karena ini APK sideload pribadi, Android akan meminta izin **"Install dari sumber tidak dikenal"** dan di Android 13+ kadang perlu buka **Info Aplikasi → titik tiga kanan atas → Izinkan setelan terbatas (Allow restricted settings)** sebelum bisa mengaktifkan Akses Notifikasi.

### 2. Beri Izin di Dalam Aplikasi
1. Buka **MotoNav LM-01**
2. Tekan **Akses Maps** → aktifkan toggle **MotoNav LM-01**
3. Tekan **Izin Notif** → pilih **Izinkan** (Android 13+)

### 3. Setting di Aplikasi Bawaan Outro LM-01 (Da Fit / GloryFit / FitCloudPro / dll.)
1. Pastikan Outro LM-01 sudah terhubung Bluetooth ke HP.
2. Masuk ke menu **Notifikasi / Pesan** di aplikasi bawaan jam.
3. **Nyalakan notifikasi untuk aplikasi `MotoNav LM-01`**.
4. *(Sangat disarankan saat riding)* Matikan notifikasi aplikasi yang mengganggu (WhatsApp grup, Shopee, IG) supaya layar jam hanya menampilkan navigasi!

### 4. Tes di Rumah Dulu!
1. Tekan **Test 1 Belokan** atau **▶ Simulasi Rute Motor** di dalam aplikasi.
2. Periksa layar Outro LM-01:
   - Jika panah `⬅` / `➡` tampil rapi → biarkan **Mode ASCII Aman** mati.
   - Jika muncul kotak kosong (`□`) → nyalakan **Mode ASCII Aman** (`<<` / `>>`).
   - Jika notifikasi belokan ke-2 tidak menggetarkan jam → pastikan **ID Baru** menyala.

### 5. Agar Tidak Dimatikan Sistem Android (Xiaomi/Oppo/Vivo/Samsung)
- Masuk **Info Aplikasi MotoNav LM-01 → Baterai → Tidak Dibatasi (Unrestricted)**.
- Kunci (lock) aplikasi MotoNav di layar Recent Apps agar `NotificationListenerService` tetap hidup saat HP masuk saku.

---

## Hack Lanjut: Identifikasi Chipset Asli Outro LM-01

Kalau nanti kamu ingin membuat **push gambar full-screen `240×296` langsung lewat BLE** (tanpa lewat popup notifikasi aplikasi bawaan):

1. Buka **MotoNav LM-01 → BLE 5.4 Recon & GATT Dump** (putuskan dulu dari app bawaan jika jam tidak mau tampil saat scan).
2. Tap **Outro LM-01**, lalu tekan **Salin Dump**.
3. Atau lewat laptop dengan Python:

```bash
pip install -r ble-toolkit/requirements.txt
python3 ble-toolkit/ble_recon.py scan
python3 ble-toolkit/ble_recon.py dump AA:BB:CC:DD:EE:FF
```

Hasil UUID service akan otomatis memberi tahu keluarga protokol jam (misal `0000feea` untuk **Da Fit**, `6e400001` untuk **Nordic UART**, atau `0000ae00` untuk **JieLi**). Dengan hasil dump itu, kita bisa langsung lanjut bikin script **Direct BLE Image Push** memakai frame `.rgb565` di folder `assets/`.

---

## Build Ulang & Menjalankan Test

```bash
# Rebuild APK (butuh Android SDK build-tools 35 & platform android-34)
bash android-app/build_apk.sh

# Regenerate HUD 240x296 & jalankan test Python
python3 tests/test_toolkit.py

# Jalankan 27 unit test Java core
java -cp tests/out MotoNavCoreTest
```

---

## Tips Keamanan Berkendara di Motor
- Letakkan Outro LM-01 di **bracket stang tahan getar** atau pakai di pergelangan tangan kiri (jangan lihat jam terus-menerus saat kecepatan tinggi — andalkan **getaran** sebelum belokan).
- Gunakan **brightness maksimal** & **waktu layar menyala lebih lama** (jika tersedia di pengaturan LM-01) supaya tetap terbaca di bawah terik matahari.
- Simpan HP di tas/saku yang tertutup rapat agar aman dari hujan, panas, dan jambret; biar Outro LM-01 (IP68) yang berada di luar!
