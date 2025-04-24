package com.pec.cubes.Utils;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.pec.cubes.HA.ConnectionManager;

public abstract class BasePermissionFragment extends Fragment
        implements ConnectionManager.OnBluetoothGpsReadyListener, ConnectionManager.PermissionCallback {

    protected ConnectionManager connectionManager;
    protected boolean readyPermissions = false;

    // Flag to track if we were previously connected
    private boolean wasConnected = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Initialize ConnectionManager
        connectionManager = ConnectionManager.getInstance();
//        connectionManager.initialize(requireActivity());
        connectionManager.setBluetoothGpsReadyListener(this);
        connectionManager.setPermissionCallback(this);


        // Create and return view - این را در کلاس‌های فرزند پیاده‌سازی می‌کنید
        return onCreateFragmentView(inflater, container, savedInstanceState);
    }

    // متد abstract که در کلاس‌های فرزند پیاده‌سازی می‌شود
    protected abstract View onCreateFragmentView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState);

    // New abstract method for handling permission and connectivity changes
    protected abstract void onPermissionOrConnectivityChanged(boolean isReady);

    @Override
    public void onBluetoothOrGpsDisconnected() {
        readyPermissions = false;
        wasConnected = false;
        onPermissionOrConnectivityChanged(false);

        // نمایش پیام به کاربر
//        requireActivity().runOnUiThread(() ->
//                Toast.makeText(requireContext(),
//                        "بلوتوث یا GPS خاموش شده است. لطفاً آن‌ها را روشن کنید.",
//                        Toast.LENGTH_LONG).show());
        readyPermissions = connectionManager.check_Permissions_BluetoothAndGPS();
    }

    @Override
    public void onStart() {
        super.onStart();
//        requireActivity().runOnUiThread(() ->
//                Toast.makeText(requireContext(),
//                        "بلوتوث یا********.",
//                        Toast.LENGTH_LONG).show());
    }

    @Override
    public void onResume() {
        super.onResume();
        // Check permissions, Bluetooth and GPS
        readyPermissions = connectionManager.check_Permissions_BluetoothAndGPS();

        // If permissions were ready but now they're not, notify child classes
        if (wasConnected && !readyPermissions) {
            onPermissionOrConnectivityChanged(false);
            wasConnected = false;
        }
    }

    @Override
    public void onPermissionGranted() {
//         Permission granted, now check if BT and GPS are also ready
        connectionManager.check_Permissions_BluetoothAndGPS();
        connectionManager.checkBluetoothAndGPSState();
    }

    @Override
    public void onBluetoothGpsReady() {
        // این متد در کلاس‌های فرزند پیاده‌سازی می‌شود
        readyPermissions = true;
        wasConnected = true;
    }

//    @Override
//    public void onDestroyView() {
//        super.onDestroyView();
//        connectionManager.clearBluetoothGpsReadyListener();
//        // لغو ثبت BroadcastReceiver در زمان نابودی فرگمنت
//        if (connectionManager != null) {
//            connectionManager.unregisterReceivers();
//        }
//    }

    @Override
    public void onPause() {
        super.onPause();
        // Save current connectivity state
        wasConnected = readyPermissions;
    }

//    @Override
    public void onPermissionDenied() {
        readyPermissions = false;
        wasConnected = false;
        onPermissionOrConnectivityChanged(false);
//        Toast.makeText(requireContext(), "برای استفاده از اپلیکیشن CUBE، دسترسی‌های لازم باید فعال باشند", Toast.LENGTH_LONG).show();
    }

    // Helper method to check if we're ready to connect
    protected boolean isReadyToConnect() {
        return readyPermissions;
    }

}