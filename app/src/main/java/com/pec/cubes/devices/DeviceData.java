package com.pec.cubes.devices;

import com.pec.cubes.HA.Device;

public class DeviceData {
    private String serialNumber;
    private int batteryLevel;
    private boolean isConnected;
    private Device.Side side;
    private String address;
    private String peerAddress;

    public void setAddress(String address) {
        this.address = address;
    }

    public String getAddress() {
        return address;
    }


    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public int getBatteryLevel() {
        return batteryLevel;
    }

    public void setBatteryLevel(int batteryLevel) {
        this.batteryLevel = batteryLevel;
    }

    public boolean isConnected() {
        return isConnected;
    }

    public void setConnected(boolean connected) {
        isConnected = connected;
    }

    public Device.Side getSide() {
        return side;
    }

    public void setSide(Device.Side side) {
        this.side = side;
    }

    public String getPeerAddress() {
        return peerAddress;
    }

    public void setPeerAddress(String peerAddress) {
        this.peerAddress = peerAddress;
    }
}
