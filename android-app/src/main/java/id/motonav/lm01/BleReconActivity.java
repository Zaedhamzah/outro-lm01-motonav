package id.motonav.lm01;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Built-in BLE 5.4 Recon Scanner to identify the exact chipset & GATT protocol of Outro LM-01.
 */
public class BleReconActivity extends Activity {
    private static final int REQ_BLE_PERMS = 201;
    private static final long SCAN_TIMEOUT_MS = 10000L;

    private BluetoothManager btManager;
    private BluetoothAdapter btAdapter;
    private BluetoothLeScanner leScanner;
    private BluetoothGatt activeGatt;
    private boolean isScanning = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, BluetoothDevice> foundDevices = new LinkedHashMap<>();
    private final List<String> displayRows = new ArrayList<>();
    private ArrayAdapter<String> listAdapter;

    private TextView tvStatus;
    private TextView tvDump;
    private Button btnScan;
    private Button btnCopy;

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            BluetoothDevice dev = result.getDevice();
            if (dev == null) return;
            String addr = dev.getAddress();
            String name = "(tanpa nama)";
            try {
                if (dev.getName() != null && !dev.getName().isEmpty()) {
                    name = dev.getName();
                } else if (result.getScanRecord() != null && result.getScanRecord().getDeviceName() != null) {
                    name = result.getScanRecord().getDeviceName();
                }
            } catch (SecurityException ignored) {
            }

            if (!foundDevices.containsKey(addr)) {
                foundDevices.put(addr, dev);
                String tag = isLikelyWatch(name) ? " [WATCH!]" : "";
                displayRows.add(name + tag + "\n" + addr + "  |  RSSI " + result.getRssi() + " dBm");
                runOnUiThread(() -> listAdapter.notifyDataSetChanged());
            }
        }

        @Override
        public void onScanFailed(int errorCode) {
            runOnUiThread(() -> {
                isScanning = false;
                btnScan.setText("Scan Ulang BLE");
                tvStatus.setText("Scan gagal (error " + errorCode + "). Coba aktifkan Lokasi/GPS.");
            });
        }
    };

    private boolean isLikelyWatch(String name) {
        String n = name.toLowerCase();
        return n.contains("lm-01") || n.contains("lm01") || n.contains("outro")
                || n.contains("watch") || n.contains("colmi") || n.contains("p8")
                || n.contains("smart") || n.contains("band") || n.contains("fit");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ble_recon);

        tvStatus = findViewById(R.id.tvBleStatus);
        tvDump = findViewById(R.id.tvGattDump);
        btnScan = findViewById(R.id.btnBleScan);
        btnCopy = findViewById(R.id.btnCopyDump);
        Button btnBack = findViewById(R.id.btnBleBack);
        ListView lvDevices = findViewById(R.id.lvBleDevices);

        listAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayRows);
        lvDevices.setAdapter(listAdapter);

        btManager = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        if (btManager != null) {
            btAdapter = btManager.getAdapter();
        }

        btnBack.setOnClickListener(v -> finish());
        btnScan.setOnClickListener(v -> {
            if (isScanning) {
                stopScan();
            } else {
                startScanWithPerms();
            }
        });
        btnCopy.setOnClickListener(v -> copyDump());

        lvDevices.setOnItemClickListener((parent, view, position, id) -> {
            stopScan();
            List<String> keys = new ArrayList<>(foundDevices.keySet());
            if (position >= 0 && position < keys.size()) {
                BluetoothDevice dev = foundDevices.get(keys.get(position));
                connectAndDump(dev);
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_BLE_PERMS) {
            if (hasBlePermissions()) {
                startScanWithPerms();
            } else {
                tvStatus.setText("Izin Bluetooth/Lokasi ditolak. Berikan izin di Info Aplikasi.");
            }
        }
    }

    private void addPreknownDevices() {
        try {
            if (btManager != null) {
                List<BluetoothDevice> connected = btManager.getConnectedDevices(BluetoothProfile.GATT);
                for (BluetoothDevice dev : connected) {
                    String addr = dev.getAddress();
                    if (!foundDevices.containsKey(addr)) {
                        String name = dev.getName() != null ? dev.getName() : "(connected)";
                        foundDevices.put(addr, dev);
                        displayRows.add(name + " [TERHUBUNG]\n" + addr + "  |  GATT Aktif");
                    }
                }
            }
            if (btAdapter != null) {
                Set<BluetoothDevice> bonded = btAdapter.getBondedDevices();
                if (bonded != null) {
                    for (BluetoothDevice dev : bonded) {
                        String addr = dev.getAddress();
                        if (!foundDevices.containsKey(addr)) {
                            String name = dev.getName() != null ? dev.getName() : "(paired)";
                            if (isLikelyWatch(name) || dev.getType() != BluetoothDevice.DEVICE_TYPE_CLASSIC) {
                                foundDevices.put(addr, dev);
                                displayRows.add(name + " [PAIRED]\n" + addr + "  |  Tap untuk dump");
                            }
                        }
                    }
                }
            }
        } catch (SecurityException ignored) {
        }
    }

    private void startScanWithPerms() {
        if (btAdapter == null || !btAdapter.isEnabled()) {
            tvStatus.setText("Bluetooth mati. Aktifkan Bluetooth terlebih dahulu.");
            return;
        }
        if (!hasBlePermissions()) {
            if (Build.VERSION.SDK_INT >= 31) {
                requestPermissions(new String[]{
                        "android.permission.BLUETOOTH_SCAN",
                        "android.permission.BLUETOOTH_CONNECT"
                }, REQ_BLE_PERMS);
            } else {
                requestPermissions(new String[]{
                        "android.permission.ACCESS_FINE_LOCATION"
                }, REQ_BLE_PERMS);
            }
            return;
        }

        foundDevices.clear();
        displayRows.clear();
        addPreknownDevices();
        listAdapter.notifyDataSetChanged();

        leScanner = btAdapter.getBluetoothLeScanner();
        if (leScanner == null) {
            tvStatus.setText("BLE scanner tidak tersedia di perangkat ini.");
            return;
        }

        try {
            isScanning = true;
            btnScan.setText("Stop Scan");
            tvStatus.setText("Scanning BLE (10 dtk)... Jika LM-01 tak muncul, putuskan dulu dari app bawaan & aktifkan GPS.");
            ScanSettings settings = new ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                    .build();
            leScanner.startScan(null, settings, scanCallback);
            handler.postDelayed(this::stopScan, SCAN_TIMEOUT_MS);
        } catch (SecurityException e) {
            tvStatus.setText("Izin Bluetooth ditolak: " + e.getMessage());
            isScanning = false;
            btnScan.setText("Mulai Scan BLE");
        }
    }

    private void stopScan() {
        if (!isScanning) return;
        isScanning = false;
        try {
            if (leScanner != null) {
                leScanner.stopScan(scanCallback);
            }
        } catch (SecurityException ignored) {
        }
        btnScan.setText("Scan Ulang BLE");
        tvStatus.setText("Ditemukan " + foundDevices.size() + " perangkat. Tap Outro LM-01 (atau perangkat [PAIRED]) untuk dump GATT.");
    }

    private void connectAndDump(BluetoothDevice device) {
        if (device == null) return;
        closeGatt();
        tvStatus.setText("Menghubungkan ke " + device.getAddress() + "...");
        tvDump.setText("Membaca GATT Services & Characteristics...");

        try {
            activeGatt = device.connectGatt(this, false, new BluetoothGattCallback() {
                @Override
                public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
                    if (newState == BluetoothProfile.STATE_CONNECTED) {
                        runOnUiThread(() -> tvStatus.setText("Terhubung! Mendeteksi service GATT..."));
                        try {
                            gatt.discoverServices();
                        } catch (SecurityException ignored) {
                        }
                    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                        runOnUiThread(() -> tvStatus.setText("Koneksi terputus (status " + status + ")."));
                    }
                }

                @Override
                public void onServicesDiscovered(BluetoothGatt gatt, int status) {
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        runOnUiThread(() -> tvStatus.setText("Gagal membaca service (status " + status + ")."));
                        return;
                    }
                    String report = buildGattReport(device, gatt.getServices());
                    runOnUiThread(() -> {
                        tvStatus.setText("GATT Dump selesai! " + gatt.getServices().size() + " service ditemukan.");
                        tvDump.setText(report);
                    });
                }
            });
        } catch (SecurityException e) {
            tvStatus.setText("Izin CONNECT ditolak: " + e.getMessage());
        }
    }

    private String buildGattReport(BluetoothDevice device, List<BluetoothGattService> services) {
        List<String> uuids = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        String name = "";
        try {
            name = device.getName() == null ? "(unknown)" : device.getName();
        } catch (SecurityException ignored) {
        }
        sb.append("=== OUTRO LM-01 BLE GATT DUMP ===\n");
        sb.append("Device: ").append(name).append("\n");
        sb.append("MAC   : ").append(device.getAddress()).append("\n\n");

        for (BluetoothGattService svc : services) {
            String su = svc.getUuid().toString();
            uuids.add(su);
            sb.append("[SVC] ").append(su).append("\n");
            for (BluetoothGattCharacteristic ch : svc.getCharacteristics()) {
                sb.append("  └─ ").append(ch.getUuid().toString())
                        .append("  [").append(propsToString(ch.getProperties())).append("]\n");
            }
        }
        sb.append("\n=== HASIL FINGERPRINT ===\n");
        sb.append(BleFingerprinter.fingerprint(uuids)).append("\n");
        return sb.toString();
    }

    private String propsToString(int props) {
        List<String> p = new ArrayList<>();
        if ((props & BluetoothGattCharacteristic.PROPERTY_READ) != 0) p.add("R");
        if ((props & BluetoothGattCharacteristic.PROPERTY_WRITE) != 0) p.add("W");
        if ((props & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) p.add("WNR");
        if ((props & BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) p.add("N");
        if ((props & BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0) p.add("I");
        return String.join(",", p);
    }

    private void copyDump() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("LM-01 GATT Dump", tvDump.getText().toString()));
            Toast.makeText(this, "GATT Dump disalin ke clipboard!", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean hasBlePermissions() {
        if (Build.VERSION.SDK_INT >= 31) {
            return checkSelfPermission("android.permission.BLUETOOTH_SCAN") == PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission("android.permission.BLUETOOTH_CONNECT") == PackageManager.PERMISSION_GRANTED;
        }
        return checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == PackageManager.PERMISSION_GRANTED;
    }

    private void closeGatt() {
        if (activeGatt != null) {
            try {
                activeGatt.close();
            } catch (SecurityException ignored) {
            }
            activeGatt = null;
        }
    }

    @Override
    protected void onDestroy() {
        stopScan();
        closeGatt();
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
