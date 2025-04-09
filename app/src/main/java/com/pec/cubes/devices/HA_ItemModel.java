package com.pec.cubes.devices;

public class HA_ItemModel {
    private boolean isActive;
    private String randomNumber;

    public HA_ItemModel() {
        this.isActive = false;
        this.randomNumber = "Random Number";
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public String getRandomNumber() {
        return randomNumber;
    }

    public void setRandomNumber(String randomNumber) {
        this.randomNumber = randomNumber;
    }
}
