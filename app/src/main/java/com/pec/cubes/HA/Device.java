package com.pec.cubes.HA;

import androidx.annotation.NonNull;

import java.util.ArrayList;

public class Device {

    public enum Side {
        CENTRAL_LEFT,
        PERIPHERAL_RIGHT
    }

    private String macAddress;
    private Side side;
    private String pairedMacAddress;
    private Side pairedSide;

    public Device(String macAddress, Side side, String pairedMacAddress, Side pairedSide) {
        this.macAddress = macAddress;
        this.side = side;
        this.pairedMacAddress = pairedMacAddress;
        this.pairedSide = pairedSide;
    }

    public String getMacAddress() {
        return macAddress;
    }

    public Side getSide() {
        return side;
    }

    public String getPairedMacAddress() {
        return pairedMacAddress;
    }

    public Side getPairedSide() {
        return pairedSide;
    }

    public void setMacAddress(String macAddress) {
        this.macAddress = macAddress;
    }

    public void setSide(Side side) {
        this.side = side;
    }

    public void setPairedMacAddress(String pairedMacAddress) {
        this.pairedMacAddress = pairedMacAddress;
    }

    public void setPairedSide(Side pairedSide) {
        this.pairedSide = pairedSide;
    }

    @NonNull
    @Override
    public String toString() {
        return "MAC Address: " + macAddress + ", Side: " + side +
                ", Paired MAC: " + pairedMacAddress + ", Paired Side: " + pairedSide;
    }
}