package com.pec.cubes.Utils;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.pec.cubes.HA.ConnectionManager;

public abstract class BasePermissionFragment extends Fragment implements ConnectionManager.OnBluetoothGpsReadyListener {

    protected ConnectionManager connectionManager;
    protected boolean readyPermissions = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Initialize ConnectionManager
        connectionManager = ConnectionManager.getInstance();
        connectionManager.initialize(requireActivity());
        connectionManager.setBluetoothGpsReadyListener(this);

        // Create and return view - این را در کلاس‌های فرزند پیاده‌سازی می‌کنید
        return onCreateFragmentView(inflater, container, savedInstanceState);
    }

    // متد abstract که در کلاس‌های فرزند پیاده‌سازی می‌شود
    protected abstract View onCreateFragmentView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState);

    @Override
    public void onResume() {
        super.onResume();
        // Check permissions, Bluetooth and GPS
        readyPermissions = connectionManager.check_Permissions_BluetoothAndGPS();
    }

    @Override
    public void onBluetoothGpsReady() {
        // این متد در کلاس‌های فرزند پیاده‌سازی می‌شود
        readyPermissions = true;
    }
}