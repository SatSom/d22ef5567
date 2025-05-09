package com.pec.cubes.devices;

import android.util.Log;

import com.pec.cubes.HA.Device;

public class HA_ItemModel {

    private final String TAG = HA_ItemModel.class.getName();
    private boolean isActive;
    private String leftSerialNumber;
    private String rightSerialNumber;
    private int leftBatteryLevel;
    private int rightBatteryLevel;
    private DeviceData leftDeviceData;
    private DeviceData rightDeviceData;
    private transient Device leftDevice;
    private transient Device rightDevice;

    private boolean isLeftConnected;
    private boolean isRightConnected;

    private boolean isConnected;
    private boolean serialVisible;

    private String name;

    public HA_ItemModel(String name, Device device1, Device device2) {
        Log.v(TAG, "device1: " + device1);
        if (device1.getSide() == Device.Side.CENTRAL_LEFT)
            setLeftDevice(device1);
        else setRightDevice(device1);

        if (device2.getSide() == Device.Side.CENTRAL_LEFT)
            setLeftDevice(device2);
        else setRightDevice(device2);

        this.leftDeviceData = leftDevice.getData();
        this.rightDeviceData = rightDevice.getData();

        getLeftSerial();
        getRightSerial();
        getLeftBatteryLevel();
        getRightBatteryLevel();


        Log.v(TAG, leftDevice.getConnected() + ", " + leftDevice.getData().isConnected());
        Log.v(TAG, rightDevice.getConnected() + ", " + rightDevice.getData().isConnected());



        this.name = name;
    }

    public Device getLeftDevice() {
        return leftDevice;
    }
    public Device getRightDevice() {
        return rightDevice;
    }
    public DeviceData getLeftDeviceData() {
        return leftDeviceData;
    }

    public DeviceData getRightDeviceData() {
        return rightDeviceData;
    }

    public void setLeftDevice(Device leftDevice) {
        this.leftDevice = leftDevice;
    }

    public void setRightDevice(Device rightDevice) {
        this.rightDevice = rightDevice;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public String getName() { return this.name; }
    public void setName(String name) { this.name = name; }

    public String getLeftSerial() {
        leftSerialNumber = leftDeviceData.getSerialNumber();
        return leftSerialNumber;
    }


    public String getRightSerial() {
        rightSerialNumber = rightDeviceData.getSerialNumber();
        return rightSerialNumber;
    }

    public Device getDevice(Device.Side side) {
        if (side == Device.Side.CENTRAL_LEFT)
            return leftDevice;
        else
            return rightDevice;
    }

    public void setDevice(Device device, Device.Side side) {
        if (side == Device.Side.CENTRAL_LEFT)
            this.leftDevice = device;
        else
            this.rightDevice = device;
    }

    public int getLeftBatteryLevel() {
        leftBatteryLevel = leftDeviceData.getBatteryLevel();
        return leftBatteryLevel;
    }


    public int getRightBatteryLevel() {
        rightBatteryLevel = rightDeviceData.getBatteryLevel();
        return rightBatteryLevel;
    }

    public boolean isLeftConnected() {
        isLeftConnected = leftDeviceData.isConnected();
        return isLeftConnected;
    }

    public boolean isRightConnected() {
        isRightConnected = rightDeviceData.isConnected();
        return isRightConnected;
    }


    public boolean isConnected() {
        return isConnected;
    }

    public void setConnected(boolean connected) {
        isConnected = connected;
    }

    public boolean isSerialVisible() {
        return serialVisible;
    }

    public void setSerialVisible(boolean visible) {
        this.serialVisible = visible;
    }

    // Optional: check if both devices are connected (if you have such a flag in Device)
    public boolean isFullyConnected() {
        return leftDevice != null && rightDevice != null;
    }
}
