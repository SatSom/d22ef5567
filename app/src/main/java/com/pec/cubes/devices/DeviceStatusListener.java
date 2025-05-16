package com.pec.cubes.devices;

import com.pec.cubes.HA.Device;

public interface DeviceStatusListener {
//    void onBatteryChanged(int newBattery);
//    void onConnectionChanged(boolean isConnected);
//    void onDeviceUpdated(Device device);
    void onBatteryLevelChanged(Device device, int newBatteryLevel);
    void onConnectionChanged(Device device, boolean isConnected);
}

