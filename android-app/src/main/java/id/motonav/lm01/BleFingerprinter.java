package id.motonav.lm01;

import java.util.List;
import java.util.Locale;

/**
 * Fingerprints cheap BLE smartwatches (including Outro LM-01) from discovered GATT service UUIDs.
 */
public class BleFingerprinter {
    public static String fingerprint(List<String> serviceUuids) {
        if (serviceUuids == null || serviceUuids.isEmpty()) {
            return "Belum ada service UUID terbaca";
        }

        StringBuilder joined = new StringBuilder();
        for (String u : serviceUuids) {
            joined.append(u.toLowerCase(Locale.ROOT)).append(" ");
        }
        String s = joined.toString();

        if (s.contains("0000feea") || s.contains("0000fee9")) {
            return "Family: Da Fit / MoYoung (biasanya Realtek/GR5515/JL)\n"
                    + "Rekomendasi app: Da Fit\n"
                    + "Peluang hack BLE: Tinggi (protokol notifikasi & watchface sudah banyak di-reverse engineer).";
        }
        if (s.contains("6e400001-b5a3-f393-e0a9-e50e24dcca9e")) {
            return "Family: Nordic UART Service (NUS)\n"
                    + "Kemungkinan: FitCloudPro / Colmi / nRF52 / custom watch\n"
                    + "Peluang hack BLE: Sangat Tinggi (kanal serial TX/RX terbuka).";
        }
        if (s.contains("0000ae00") || s.contains("0000ae30") || s.contains("0000ae3a")) {
            return "Family: JieLi (JL AC695x / JL701x)\n"
                    + "Kemungkinan app: LaxasFit / HryFine / RDFit / GloryFit / FitPro\n"
                    + "Peluang hack BLE: Sedang (gunakan Notification Bridge sebagai jalur utama yang aman).";
        }
        if (s.contains("000001ff") || s.contains("000055ff")) {
            return "Family: GloryFit / VeryFit / RDFit\n"
                    + "Peluang hack BLE: Sedang (bisa diuji write packet lewat ble-toolkit).";
        }
        if (s.contains("0000fee0") || s.contains("0000fee1")) {
            return "Family: Huami / Zepp / Mi Band protocol\n"
                    + "Peluang hack BLE: Tinggi (didukung Gadgetbridge).";
        }
        if (s.contains("0000ff00") || s.contains("0000ff12") || s.contains("0000fff0")) {
            return "Family: Generic Chinese BLE Watch (Bluetrum / AB / FitPro / T500-series)\n"
                    + "Peluang hack BLE: Rendah-Sedang (Notification Bridge + ASCII Aman paling stabil!).";
        }
        if (s.contains("7905f431-b5ce-4e99-a40f-4b1e122d00d0")) {
            return "Family: Apple ANCS Notification Service terdeteksi\n"
                    + "Jam mendukung push notifikasi penuh; gunakan Notification Bridge di Android.";
        }
        return "Family: Tidak dikenal / proprietary UUID\n"
                + "Salin GATT dump ini dan jalankan ble-toolkit/gatt_dump.py untuk analisis lanjutan.";
    }
}
