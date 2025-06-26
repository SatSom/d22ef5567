package com.pec.cubes.devices;

import com.pec.cubes.HA.Device;

import java.io.Serializable;

public class DeviceData implements Serializable {
    private String address;
    private String peerAddress;
    private Side side;
    private String serialNumber;

    public DeviceData(String macAddress, String peerAddress, Side side, String serialNumber) {
        this.address = macAddress;
        this.peerAddress = peerAddress;
        this.side = side;
        this.serialNumber = serialNumber;
    }

    public String getAddress() { return address; }
    public String getPeerAddress() { return peerAddress; }
    public Side getSide() { return side; }
    public String getSerialNumber() { return serialNumber; }

    public void setAddress(String macAddress) { this.address = macAddress; }
    public void setPeerAddress(String peerAddress) { this.peerAddress = peerAddress; }
    public void setSide(Side side) { this.side = side; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }

    public enum Side {
        CENTRAL_LEFT,
        PERIPHERAL_RIGHT
    }
}