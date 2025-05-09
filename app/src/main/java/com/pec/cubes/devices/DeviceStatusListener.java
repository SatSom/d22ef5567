package com.pec.cubes.devices;

public interface DeviceStatusListener {
    void onBatteryChanged(int newBattery);
    void onConnectionChanged(boolean isConnected);
}

