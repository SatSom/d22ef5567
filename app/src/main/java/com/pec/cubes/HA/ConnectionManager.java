package com.pec.cubes.HA;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import com.clj.fastble.BleManager;
import com.clj.fastble.callback.BleGattCallback;
import com.clj.fastble.data.BleDevice;
import com.clj.fastble.exception.BleException;
import com.pec.cubes.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class ConnectionManager {
    private static final String TAG = "ConnectionManager";
    private static ConnectionManager instance;

    private FragmentActivity activity;
    private BluetoothAdapter bluetoothAdapter;
    private PermissionCallback permissionCallback;
    private Runnable onPermissionGrantedCallback;
    private ActivityResultLauncher<String[]> permissionLauncher;
    private OnBluetoothGpsReadyListener bluetoothGpsReadyListener;

    // Singleton pattern implementation
    private ConnectionManager() {
        // Private constructor to prevent instantiation
    }

    public static synchronized ConnectionManager getInstance() {
        if (instance == null) {
            instance = new ConnectionManager();
        }
        return instance;
    }

    // در کلاس ConnectionManager
    public View setupWithFragmentView(Fragment fragment, LayoutInflater inflater, ViewGroup container,
                                      Bundle savedInstanceState, int layoutResId,
                                      OnBluetoothGpsReadyListener listener) {

        // مقداردهی ConnectionManager
        initialize(fragment.requireActivity());
        setBluetoothGpsReadyListener(listener);

        // ایجاد view فرگمنت
        return inflater.inflate(layoutResId, container, false);
    }

    // Initialize method instead of constructor
    public void initialize(FragmentActivity activity) {
        this.activity = activity;
        BleManager.getInstance().init(activity.getApplication());

        // Initialize BluetoothAdapter
        BluetoothManager bluetoothManager = (BluetoothManager) activity.getSystemService(Context.BLUETOOTH_SERVICE);
        if (bluetoothManager != null) {
            bluetoothAdapter = bluetoothManager.getAdapter();
        }

        // Initialize permission launcher
        setupPermissionLauncher();
    }

    // Setup permission launcher
    private void setupPermissionLauncher() {
        permissionLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                this::handlePermissionsResult
        );
//        permissionLauncher = activity.registerForActivityResult(
//                new ActivityResultContracts.StartActivityForResult(),
//        this::handlePermissionsResult
//        );
    }

    // Set permission callback
    public void setPermissionCallback(PermissionCallback callback) {
        this.permissionCallback = callback;
    }

    // Set listener for Bluetooth and GPS ready status
    public void setBluetoothGpsReadyListener(OnBluetoothGpsReadyListener listener) {
        this.bluetoothGpsReadyListener = listener;
    }

    // Handle permissions result
    public void handlePermissionsResult(Map<String, Boolean> result) {
        boolean allGranted = true;
        for (Boolean granted : result.values()) {
            if (!granted) {
                allGranted = false;
                break;
            }
        }

        if (allGranted) {
            Toast.makeText(activity, "All permissions were granted!", Toast.LENGTH_SHORT).show();
            if (permissionCallback != null) {
                permissionCallback.onPermissionGranted();
            }
            if (onPermissionGrantedCallback != null) {
                onPermissionGrantedCallback.run();
            }
        } else {
            Toast.makeText(activity, "Some permissions have not been granted! Please enable permissions.", Toast.LENGTH_LONG).show();
            if (permissionCallback != null) {
                permissionCallback.onPermissionDenied();
            }
        }
    }

    // Connect to device by MAC address
    public CompletableFuture<Boolean> toConnect(String macAddress) {
        CompletableFuture<Boolean> future = new CompletableFuture<>();

        BleManager.getInstance().connect(macAddress, new BleGattCallback() {
            @Override
            public void onStartConnect() {
                Log.d(TAG, "🔄 تلاش برای اتصال...");
            }

            @Override
            public void onConnectFail(BleDevice bleDevice, BleException exception) {
                Log.d(TAG, "❌ اتصال ناموفق!");
                future.complete(false);
            }

            @Override
            public void onConnectSuccess(BleDevice bleDevice, BluetoothGatt gatt, int status) {
                Log.d(TAG, "✅ اتصال موفقیت‌آمیز بود!");

                if (bleDevice.getDevice().getBondState() == BluetoothDevice.BOND_BONDED) {
                    Log.d(TAG, "BroadcastReceiver : BOND_BONDED.");
                }
                if (bleDevice.getDevice().getBondState() == BluetoothDevice.BOND_BONDING) {
                    Log.d(TAG, "BroadcastReceiver : BOND_BONDING.");
                }

                if (bleDevice.getDevice().getBondState() == BluetoothDevice.BOND_NONE) {
                    Log.d(TAG, "BroadcastReceiver : BOND_NONE.");
                    bleDevice.getDevice().createBond();
                }
                future.complete(true);
            }

            @Override
            public void onDisConnected(boolean isActiveDisConnected, BleDevice bleDevice, BluetoothGatt gatt, int status) {
                Log.d(TAG, "🔌 اتصال قطع شد!");
                future.complete(false);
            }
        });

        return future;
    }

    // Disconnect all devices
    public void disconnect() {
        BleManager.getInstance().disconnectAllDevice();
    }

    // Check if all required permissions are granted
    private boolean hasAllPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { // Android 13+
            return ContextCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) { // Android 12
            return ContextCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        } else { // Below Android 12
            return ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        }
    }

    // Request permissions and run callback when granted
    private void requestPermissionsAndRun(Runnable onGranted) {
        this.onPermissionGrantedCallback = onGranted;

        if (hasAllPermissions()) {
            onPermissionGrantedCallback.run();
        } else {
            List<String> permissions = new ArrayList<>();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissions.add(Manifest.permission.BLUETOOTH_SCAN);
                permissions.add(Manifest.permission.BLUETOOTH_CONNECT);
                permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
                permissions.add(Manifest.permission.POST_NOTIFICATIONS);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                permissions.add(Manifest.permission.BLUETOOTH_SCAN);
                permissions.add(Manifest.permission.BLUETOOTH_CONNECT);
                permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
            } else {
                permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
            }

            permissionLauncher.launch(permissions.toArray(new String[0]));
        }
    }

    // Show permission dialog
    private void showPermissionDialog() {
        new AlertDialog.Builder(activity, R.style.DarkDialogTheme)
                .setTitle("Need for access")
                .setMessage("To use this CUBE app, please enable the required permissions!")
                .setPositiveButton("Check", (dialog, which) -> {
                    dialog.dismiss();
                    requestPermissionsAndRun(() -> {
                        // Check Bluetooth and GPS state after permissions granted
                        checkBluetoothAndGPSState();
                    });
                })
                .setCancelable(false)
                .show();
    }

    // Open app settings
    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        Uri uri = Uri.fromParts("package", activity.getPackageName(), null);
        intent.setData(uri);
        activity.startActivity(intent);
    }

    // Check Bluetooth state
    private void checkBluetoothState() {
        if (bluetoothAdapter == null) {
            Toast.makeText(activity, "The device does not support Bluetooth.", Toast.LENGTH_LONG).show();
            return;
        }

        if (!bluetoothAdapter.isEnabled()) {
            Intent enableBTIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (ContextCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                    activity.startActivity(enableBTIntent);
                }
            } else {
                activity.startActivity(enableBTIntent);
            }
        }
    }

    // Check GPS state
    private void checkGPSState() {
        Intent locationIntent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
        activity.startActivity(locationIntent);
    }

    // Show retry Bluetooth dialog
    private void showRetryBTDialog() {
        new AlertDialog.Builder(activity, R.style.DarkDialogTheme)
                .setTitle("Enabling Bluetooth")
                .setMessage("Bluetooth must be enabled to use app CUBE. Would you like to try again?")
                .setPositiveButton("Yes", (dialog, which) -> checkBluetoothState())
                .setCancelable(false)
                .show();
    }

    // Show retry GPS dialog
    private void showRetryGPSDialog() {
        new AlertDialog.Builder(activity, R.style.DarkDialogTheme)
                .setTitle("Enabling GPS")
                .setMessage("GPS must be enabled to use app CUBE. Would you like to try again?")
                .setPositiveButton("Yes", (dialog, which) -> checkGPSState())
                .setCancelable(false)
                .show();
    }

    /**
     * Method to check permissions, Bluetooth and GPS in onResume
     * This should be called from Activity/Fragment's onResume method
     */
    public boolean check_Permissions_BluetoothAndGPS() {
        boolean allGranted = hasAllPermissions();

        if (allGranted) {
           return checkBluetoothAndGPSState();
        } else {
            showPermissionDialog();
        }
        return false;
    }

    // Check Bluetooth and GPS state
    private boolean checkBluetoothAndGPSState() {
        LocationManager locationManager = (LocationManager) activity.getSystemService(Context.LOCATION_SERVICE);
        boolean isBluetoothEnabled = bluetoothAdapter != null && bluetoothAdapter.isEnabled();
        boolean isGpsEnabled = locationManager != null && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);

        if (isGpsEnabled && isBluetoothEnabled) {
            // Both Bluetooth and GPS are enabled
            if (bluetoothGpsReadyListener != null) {
                bluetoothGpsReadyListener.onBluetoothGpsReady();
            }
            return true;
        } else if (!isGpsEnabled && !isBluetoothEnabled) {
            // Both Bluetooth and GPS are disabled
            showRetryGPSDialog();
        } else if (!isGpsEnabled) {
            // Only GPS is disabled
            showRetryGPSDialog();
        } else {
            // Only Bluetooth is disabled
            showRetryBTDialog();
        }
        return false;
    }

    // Interface for Permission Callback
    public interface PermissionCallback {
        void onPermissionGranted();
        void onPermissionDenied();
    }

    // Interface for Bluetooth and GPS ready status
    public interface OnBluetoothGpsReadyListener {
        void onBluetoothGpsReady();
    }
}