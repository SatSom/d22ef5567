package com.pec.cubes.devices;

import android.util.Log;

import com.pec.cubes.HA.Device;

public class HA_ItemModel {

    private final String TAG = HA_ItemModel.class.getName();
    private boolean isActive;
    private final DeviceData leftDeviceData;
    private final DeviceData rightDeviceData;
//    private transient Device leftDevice;
//    private transient Device rightDevice;
    private final Device leftDevice;
    private final Device rightDevice;

    private boolean serialVisible = false;

    private String name;

    private boolean isConnected;
    private boolean isConnecting;
    private int id;

    public HA_ItemModel(int id, String name, Device device1, Device device2) {
        Log.v("com.pec.cubes.HA.Device***", "in model: => device1: " + device1 + ", device2: " + device1);
        this.name = name;
        this.id = id;

        if (device1.getDeviceData().getSide() == DeviceData.Side.CENTRAL_LEFT)
        {
            this.leftDevice = device1;
            this.leftDeviceData = device1.getDeviceData();

            this.rightDevice = device2;
            this.rightDeviceData = device2.getDeviceData();
        }
        else if (device1.getDeviceData().getSide() == DeviceData.Side.PERIPHERAL_RIGHT)
        {
            this.rightDevice = device1;
            this.rightDeviceData = device1.getDeviceData();

            this.leftDevice = device2;
            this.leftDeviceData = device2.getDeviceData();
        }
        else
        {
            this.rightDevice = device1;
            this.rightDeviceData = device1.getDeviceData();

            this.leftDevice = device2;
            this.leftDeviceData = device2.getDeviceData();
        }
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

//    public void setLeftDevice(Device leftDevice) {
//        this.leftDevice = leftDevice;
//    }
//
//    public void setRightDevice(Device rightDevice) {
//        this.rightDevice = rightDevice;
//    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public String getName() { return this.name; }
    public void setName(String name) { this.name = name; }

    public Device getDevice(DeviceData.Side side) {
        if (side == DeviceData.Side.CENTRAL_LEFT)
            return leftDevice;
        else
            return rightDevice;
    }

//    public void setDevice(Device device, Device.Side side) {
//        if (side == Device.Side.CENTRAL_LEFT)
//            this.leftDevice = device;
//        else
//            this.rightDevice = device;
//    }

    public boolean isSerialVisible() {
        return serialVisible;
    }

    public boolean toggleSerialVisible() {
        this.serialVisible = !this.serialVisible;
        return this.serialVisible;
    }

    public boolean isConnected() {
        return isConnected;
    }

    public void setConnected(boolean connected) {
        isConnected = connected;
    }

    public boolean isConnecting() {
        return isConnecting;
    }

    public void setConnecting(boolean connecting) {
        isConnecting = connecting;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }
}
