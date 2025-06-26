package com.pec.cubes.HA;


import com.pec.cubes.devices.DeviceData;

public class HA_Model {
    private final String TAG = HA_Model.class.getName();

    private final String id;
    private final String modelName;
    private final DeviceData leftDeviceData;
    private final DeviceData rightDeviceData;
    private String serialNumberLeft;
    private String serialNumberRight;
    private boolean showSerialNumbers;

    public HA_Model(String id, String modelName, DeviceData deviceData1, DeviceData deviceData2) {
        this.id = id;
        this.modelName = modelName;

        if (deviceData1.getSide() == DeviceData.Side.CENTRAL_LEFT)
        {
            this.leftDeviceData = deviceData1;
            this.rightDeviceData = deviceData2;
        }
        else if (deviceData1.getSide() == DeviceData.Side.PERIPHERAL_RIGHT)
        {
            this.rightDeviceData = deviceData1;
            this.leftDeviceData = deviceData2;
        }
        else
        {
            this.rightDeviceData = deviceData1;
            this.leftDeviceData = deviceData2;
        }
    }

    // Getters و Setters
    public String getId() {
        return id;
    }

    public String getModelName() {
        return modelName;
    }

    public String getSerialNumberLeft() {
        return serialNumberLeft;
    }

    public String getSerialNumberRight() {
        return serialNumberRight;
    }

    public boolean isShowSerialNumbers() {
        return showSerialNumbers;
    }

    public DeviceData getLeftDeviceData() {
        return leftDeviceData;
    }

    public DeviceData getRightDeviceData() {
        return rightDeviceData;
    }
}
