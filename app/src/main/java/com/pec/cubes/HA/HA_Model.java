package com.pec.cubes.HA;


import com.pec.cubes.devices.DeviceData;

public class HA_Model {
    private final String TAG = HA_Model.class.getName();

    private final int id;
    private final String modelName;
    private final DeviceData leftDeviceData;
    private final DeviceData rightDeviceData;
    private String serialNumberLeft;
    private String serialNumberRight;
    private String leftMacAddress;
    private String rightMacAddress;

    public HA_Model(int id, String modelName, DeviceData deviceData1, DeviceData deviceData2) {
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

        setLeftMacAddress(this.leftDeviceData.getAddress());
        setRightMacAddress(this.rightDeviceData.getAddress());
        setSerialNumberLeft(this.leftDeviceData.getSerialNumber());
        setSerialNumberRight(this.rightDeviceData.getSerialNumber());
    }

    // Getters و Setters
    public int getId() {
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


    public DeviceData getLeftDeviceData() {
        return leftDeviceData;
    }

    public DeviceData getRightDeviceData() {
        return rightDeviceData;
    }

    public String getRightMacAddress() {
        return rightMacAddress;
    }

    public void setRightMacAddress(String rightMacAddress) {
        this.rightMacAddress = rightMacAddress;
    }

    public String getLeftMacAddress() {
        return leftMacAddress;
    }

    public void setLeftMacAddress(String leftMacAddress) {
        this.leftMacAddress = leftMacAddress;
    }

    public void setSerialNumberLeft(String serialNumberLeft) {
        this.serialNumberLeft = serialNumberLeft;
    }

    public void setSerialNumberRight(String serialNumberRight) {
        this.serialNumberRight = serialNumberRight;
    }

    /**
     * Two HA_Models are the same physical pair iff they share the same
     * left+right MAC addresses. Without this override, addModel_Item's dedupe
     * guard (`if (_model.equals(newModel)) return;`) used Object reference
     * equality and never fired, so every scan / "Add devices" appended a
     * duplicate entry — the cause of "many Q30 in the list".
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof HA_Model)) return false;
        HA_Model other = (HA_Model) o;
        return java.util.Objects.equals(this.leftMacAddress,  other.leftMacAddress)
            && java.util.Objects.equals(this.rightMacAddress, other.rightMacAddress);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(leftMacAddress, rightMacAddress);
    }
}
