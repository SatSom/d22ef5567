package com.pec.cubes.HA;


public class HA_Model {
    private final String TAG = HA_Model.class.getName();

    private String id;
    private String modelName;
    private String leftDeviceAddress;
    private String rightDeviceAddress;
    private String serialNumberLeft;
    private String serialNumberRight;
    private boolean showSerialNumbers;

    public HA_Model(String id, String modelName, String leftDeviceAddress, String rightDeviceAddress,
                    String serialNumberLeft, String serialNumberRight) {
        this.id = id;
        this.modelName = modelName;
        this.leftDeviceAddress = leftDeviceAddress;
        this.rightDeviceAddress = rightDeviceAddress;
        this.serialNumberLeft = serialNumberLeft;
        this.serialNumberRight = serialNumberRight;
        this.showSerialNumbers = false; // پیش‌فرض: عدم نمایش سریال نامبر
    }

    // Getters و Setters
    public String getId() {
        return id;
    }

    public String getModelName() {
        return modelName;
    }

    public String getLeftDeviceAddress() {
        return leftDeviceAddress;
    }

    public String getRightDeviceAddress() {
        return rightDeviceAddress;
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

    public void toggleSerialNumberVisibility() {
        this.showSerialNumbers = !this.showSerialNumbers;
    }

}
