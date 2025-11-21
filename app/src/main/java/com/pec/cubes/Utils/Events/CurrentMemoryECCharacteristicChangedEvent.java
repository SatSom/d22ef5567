package com.pec.cubes.Utils.Events;


public class CurrentMemoryECCharacteristicChangedEvent extends DeviceSpecificEvent {

    public final byte currentMemoryEC;

    /**
     * CurrentMemoryCharacteristicsChangedEvent is called to initialize a volume change event
     *
     * @param address       the address of the HA reporting its volume level.
     * @param currentMemoryEC current memory value
     **/
    public CurrentMemoryECCharacteristicChangedEvent(String address, byte currentMemoryEC) {
        super(address);
        this.currentMemoryEC = currentMemoryEC;
    }

    @Override
    public String toString() {
        return super.toString() + ",my CurrentMemoryECValueChanged{" +
                "MemoryEC=" + currentMemoryEC +
                '}';
    }
}
