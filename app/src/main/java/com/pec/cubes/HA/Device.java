package com.pec.cubes.HA;

import android.content.Context;
import android.util.Log;

import com.ark.ArkException;
import com.ark.CommunicationAdaptor;
import com.ark.DeviceInfo;
import com.ark.Library;
import com.ark.Parameter;
import com.ark.ParameterList;
import com.ark.ParameterMemory;
import com.ark.ParameterMemoryList;
import com.ark.ParameterSpace;
import com.ark.Product;
import com.ark.ProductDefinition;
import com.ark.ProductDefinitionList;
import com.ark.ProductManager;
import com.ark.WirelessCommunicationAdaptorStateType;
import com.ark.WirelessControl;
import com.pec.cubes.Interfaces.ConnectionDeviceCallback;
import com.pec.cubes.Utils.Events.BatteryEvents.BatteryStateChangedEvent;
import com.pec.cubes.Utils.Events.ConnectionEvents.ConnectionStateChangedEvent;
import com.pec.cubes.Utils.Events.CurrentMemoryCharacteristicChangedEvent;
import com.pec.cubes.Utils.Events.VolumeEvents.VolumeChangeEvent;
import com.pec.cubes.Utils.EventsHadlers.EventBus;
import com.pec.cubes.Utils.EventsHadlers.EventReceiver;
import com.pec.cubes.Utils.SDKSUtils;

import java.io.IOException;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

public class Device {
    private final String TAG = Device.class.getName();
    private final String password = "EF0FDB0C01E2B47132D1AED0";
    //----------------------------------------------------------- Lib Vars:
    public CommunicationAdaptor communicationAdaptor;
    public WirelessControl wirelessControl;
    public Product product;
    public ProductDefinitionList productList;
    public ProductDefinition productDefinition;
    public ParameterMemoryList memories;
    public ParameterMemory memoryA;
    public ParameterMemory systemMemory;
    public ParameterList parameters;
    public ParameterList systemParameters;
    //---------------------------------------
    //----------------------------------------------------------- Lib Vars.

    /**
     * Variable indicating if this HA is connected or not
     */
    private boolean connected;
    public int connectionStatus = 1;
    private ConnectionDeviceCallback connectionDeviceCallback;
    public void setConnectionListener(ConnectionDeviceCallback listener) {
        this.connectionDeviceCallback = listener;
    }
    /**
     * The volume of the hearing aid, we expect this to be 5 by default
     */
    public int volume = 100;
    /**
     * The current memory of the hearing aid, we expect this to be 0 by default
     */
    public int currentMemory = 0;
    /**
     * The last reported level of the battery for the hearing aid.
     */
    private int batteryLevel = -1;
    /**
     * variable that stores the manufacturer specific data information
     */
    private String address;
    private Side side = null;
    private String firmwareVersion;
    private boolean cleanUp = false;
    private boolean isConfigured = false;
    private String serialNumber;

    public interface ParameterListener {
        void onSuccess();
        void onFailed();
    }

    /**
     * Constructor for a hearing aid.
     * This method saves the side locally that it represents and registers to receive all events that
     * pertain to it (such as volume level change etc.)
     *
     * @param side The side on which the hearing aid will be worn, this is immutable
     */
    public Device(String macAddress, Side side) {
        this.address = macAddress;
        this.side = side;

        initParameters();
        setWirelessControlAndMemoryValues();
        EventBus.registerReceiver(ConnectionStateChangedHandler, ConnectionStateChangedEvent.class.getName());
    }

    private void initParameters() {
        try {
            productList = DeviceManager.getEzairoLib().getProducts();

            // For the purposes of the sample code here just get the first product in the list
            // There is only one product defined in the demo library used here
            productDefinition = productList.getItem(0);

            // Create an instance of this product from its definition
            product = productDefinition.createProduct();

            // From the product get the parameter memory list
            memories = product.getMemories();

            // For the purposes of the sample code here just get the first memory in the list
            memoryA = memories.getItem(0);

            // From the product get the system memory
            systemMemory = product.getSystemMemory();

            // Get the parameter list from the first memory
            parameters = memoryA.getParameters();

            // Get the parameter list from system memory
            systemParameters = systemMemory.getParameters();
        } catch (ArkException e) {
            Log.e(TAG, e.getMessage());
        }
    }

    private void setWirelessControlAndMemoryValues() {
        CompletableFuture.runAsync(() -> {
            try {
                communicationAdaptor = DeviceManager.getProductManager().createWirelessCommunicationInterface(address);
                communicationAdaptor.setEventHandler(DeviceManager.getProductManager().getEventHandler());
                wirelessControl = DeviceManager.getProductManager().getWirelessControl();
                wirelessControl.setCommunicationAdaptor(communicationAdaptor);
                Log.e(TAG, "*********************************************");
            } catch (ArkException e) {
                Log.e(TAG, e.getMessage());
            }
            Log.e(TAG, "-------------------------");
        });
    }

    public void toConnectDevice() {

        CompletableFuture.runAsync(() -> {
            try {
                communicationAdaptor.connect();
            } catch (ArkException e) {
                Log.e(TAG, e.getMessage());
            }
        });
    }

    public void toDisconnectDevice() {

        CompletableFuture.runAsync(() -> {
            try {
                communicationAdaptor.disconnect();
            } catch (ArkException e) {
                Log.e(TAG, e.getMessage());
            }
        });
    }

    private void whenDisconnected() {
        connected = false;
        isConfigured = false;
        // if (Configuration.instance().autoConnect && autoConnect) {
        //     try {
        //         Log.e(TAG, "Attempting Reconnect");
        //         communicationAdaptor.connect();
        //     } catch (ArkException e) {
        //         Log.e(TAG, e.getMessage());
        //     }
        // } else {
        if (cleanUp) {
            try {
                communicationAdaptor.closeDevice();
            } catch (ArkException e) {
                Log.e(TAG, e.getMessage());
                e.printStackTrace();
            }
            unregisterReceivers();
        }

        // }
    }

    private void whenConnected() {
        Log.v(TAG, "++++++++++++++++++++++++++++++++++");
        try {
            batteryLevel = wirelessControl.getBatteryLevel();

            //sync values to whats saved if not default
            if (volume != wirelessControl.getVolume())
                wirelessControl.setVolume(volume);

            if (currentMemory != wirelessControl.getCurrentMemory().ordinal() - 4)
                wirelessControl.setCurrentMemory(ParameterSpace.values()[currentMemory + 4]);

        } catch (ArkException e) {
            Log.e(TAG, e.getMessage());
        }
//        setNumberOfMemories();
//        registerReceiver();
        boolean connectDeviceState = getVerifyConnect().join();
        setConnected(connectDeviceState);
        Log.v(TAG, "Connect Device State: " + connectDeviceState);
    }

    public CompletableFuture<Boolean> getVerifyConnect()
    {
        return CompletableFuture.supplyAsync(() -> {
            try {
                DeviceInfo cdi = communicationAdaptor.detectDevice();

                String info = MessageFormat.format("LibraryId {0}\n", cdi.getLibraryId());
                info += MessageFormat.format("ProductId {0}\n", cdi.getProductId());
                info += MessageFormat.format("ChipId {0}\n", cdi.getChipId());
                info += MessageFormat.format("ChipVersion {0}\n", cdi.getChipVersion());
                info += MessageFormat.format("HybridId {0}\n", cdi.getHybridId());
                info += MessageFormat.format("FirmwareId {0}\n", cdi.getFirmwareId());
                info += MessageFormat.format("SerialId {0}\n", cdi.getSerialId());
                info += MessageFormat.format("IsValid {0}\n", cdi.isIsValid());
                info += MessageFormat.format("ParameterLockState {0}\n", cdi.isParameterLockState());
                info += MessageFormat.format("RadioBootloaderVersion {0}\n", cdi.getRadioBootloaderVersion());
                info += MessageFormat.format("RadioSoftDeviceVersion {0}\n", cdi.getRadioSoftDeviceVersion());
                info += MessageFormat.format("RadioApplicationVersion {0}\n", cdi.getRadioApplicationVersion());
                info += MessageFormat.format("HybridSerial {0}\n", cdi.getHybridSerial());
                info += MessageFormat.format("HybridRevision {0}\n", cdi.getHybridRevision());
                info += MessageFormat.format("FirmwareVersion {0}\n", cdi.getFirmwareVersion());

                communicationAdaptor.lockParameterAccess();
                int[] keys = convertHexStringToIntArray(password, 96, 4);
                communicationAdaptor.unlockParameterAccess(keys[0], keys[1], keys[2], keys[3]);

                product.initializeDevice(communicationAdaptor);
                Log.i(TAG, info);

                setSerial(cdi.getSerialId()+"");
                setFirmwareVersion(cdi.getFirmwareVersion());

                Parameter param = parameters.getItem(15);
                Log.d(TAG, "parameter: " + param.getId() + ", " + param.getName()
                        + ", " + param.getType() + ", " + param.getValue());

                Log.i(TAG, "m: " + wirelessControl.getCurrentMemory().name() +
                        ", " + wirelessControl.getCurrentMemory().value());

            } catch (ArkException e) {
                Log.e(TAG, "I Can't to detect device because " + e.getMessage());
                connectionDeviceCallback.onFailure(e.getMessage());
                return false;
            }
            connectionDeviceCallback.onSuccess();
            return true;
        });
    }

    private void issueConfigurationChangedEvent() {
        Configuration.instance().issueConfigurationChangedEvent(address);
    }


    public void cleanup() {
        cleanUp = true;
    }

    /**
     * Method to register this hearing aid for all events it would be interested in such as the
     * volume level change event etc.
     */
    void registerReceiver() {
        EventBus.registerReceiver(currentMemoryChangedEventHandler, CurrentMemoryCharacteristicChangedEvent.class.getName());
        EventBus.registerReceiver(BatteryStateChangedHandler, BatteryStateChangedEvent.class.getName());
        EventBus.registerReceiver(volumeChangeEvent, VolumeChangeEvent.class.getName());
        EventBus.registerReceiver(ConnectionStateChangedHandler, ConnectionStateChangedEvent.class.getName());
    }

    /**
     * Method to register this hearing aid for all events it would be interested in such as the
     * volume level change event etc.
     */
    public void unregisterReceivers() {

        EventBus.unregisterReceiver(BatteryStateChangedHandler);
        EventBus.unregisterReceiver(ConnectionStateChangedHandler);
        EventBus.unregisterReceiver(volumeChangeEvent);
        EventBus.unregisterReceiver(currentMemoryChangedEventHandler);
    }


    public String getAddress() {
        return address;
    }

    public Side getSide() {
        return side;
    }


    public void setAddress(String address) { this.address = address; }

    public void setSide(Side side) {
        this.side = side;
    }


    public enum Side {
        CENTRAL_LEFT,
        PERIPHERAL_RIGHT
    }

    private EventReceiver<ConnectionStateChangedEvent> ConnectionStateChangedHandler
            = new EventReceiver<ConnectionStateChangedEvent>() {
        @Override
        public void onEvent(String name, ConnectionStateChangedEvent data) {
            if (data.address.equals(address)) {
                connectionStatus = data.connectionStatus;
                if (WirelessCommunicationAdaptorStateType.kDisconnected.ordinal() == data.connectionStatus) {
                    whenDisconnected();
                } else if (WirelessCommunicationAdaptorStateType.kConnected.ordinal() == data.connectionStatus) {
                    whenConnected();
                }
                issueConfigurationChangedEvent();
            }
        }
    };
    private EventReceiver<BatteryStateChangedEvent> BatteryStateChangedHandler
            = new EventReceiver<BatteryStateChangedEvent>() {
        @Override
        public void onEvent(String name, BatteryStateChangedEvent data) {
            if (data.address.equals(address)) {
                if (data.level != batteryLevel) {
                    batteryLevel = data.level;
                    issueConfigurationChangedEvent();
                }
            }

        }
    };
    private EventReceiver<CurrentMemoryCharacteristicChangedEvent> currentMemoryChangedEventHandler = new EventReceiver<CurrentMemoryCharacteristicChangedEvent>() {

        @Override
        public void onEvent(String name, CurrentMemoryCharacteristicChangedEvent data) {
            if (data.address.equals(address)) {
                if (data.currentMemory != currentMemory) {
                    currentMemory = data.currentMemory;
                    issueConfigurationChangedEvent();
                }
            }
        }
    };
    private EventReceiver<VolumeChangeEvent> volumeChangeEvent = new EventReceiver<VolumeChangeEvent>() {
        @Override
        public void onEvent(String name, VolumeChangeEvent data) {

            if (data.address.equals(address)) {
                if (volume != data.volume) {
                    Log.i(TAG, "EV volume of side " + side + "is " + data.volume);
                    volume = data.volume;
                    issueConfigurationChangedEvent();
                }
            }
        }
    };


    public String getSerial() {
        return this.serialNumber;
    }

    public void setSerial(String serial) {
        serial = serial.replaceAll(",", "");
        this.serialNumber = serial;
    }



    // Optional future support:
    // public boolean isConnected() { return isConnected; }
    // public void setConnected(boolean connected) { this.isConnected = connected; }

    // public long getLastConnectedTime() { return lastConnectedTime; }
    // public void setLastConnectedTime(long lastConnectedTime) { this.lastConnectedTime = lastConnectedTime; }

    private DeviceStatusListener statusListener;

    public interface DeviceStatusListener {
        void onBatteryChanged(int newBattery);
        void onConnectionChanged(boolean isConnected);
    }

    public void setStatusListener(DeviceStatusListener listener) {
        this.statusListener = listener;
    }

    public int getBattery() {
        return this.batteryLevel;
    }

    public void setBattery(int battery) {
        if (this.batteryLevel != battery) {
            this.batteryLevel = battery;
            if (statusListener != null) {
                statusListener.onBatteryChanged(battery);
            }
        }
    }

    public boolean getConnected() {
        return connected;
    }

    public void setConnected(boolean connected) {
        if (this.connected != connected) {
            this.connected = connected;
            if (statusListener != null) {
                statusListener.onConnectionChanged(connected);
            }
        }
    }

    public String getFirmwareVersion() {
        return firmwareVersion;
    }
    public void setFirmwareVersion(String firmwareVersion) {
        this.firmwareVersion = firmwareVersion;
    }




    private  boolean validateHexString(String hexString, int lengthInBits) {
        if (lengthInBits % 4 != 0) {
            return false;
        }

        int maxSize = lengthInBits / 4;
        boolean isHex = Pattern.matches("\\A\\b[0-9a-fA-F]+\\b\\Z", hexString);

        return isHex && hexString.length() <= maxSize;
    }

    private  String[] splitHexString(String hexString, int lengthInBits, int splitNumber) {
        int lengthInHexChars = lengthInBits / 4;
        int maxSizeInHexChars = lengthInHexChars / splitNumber;
        String[] splitString = new String[splitNumber];
        String segment = hexString;

        for (int i = 0; i < splitNumber; i++) {
            if (segment.length() > maxSizeInHexChars) {
                splitString[i] = segment.substring(segment.length() - maxSizeInHexChars);
                segment = segment.substring(0, segment.length() - maxSizeInHexChars);
            } else if (segment.length() > 0) {
                splitString[i] = segment;
                segment = "";
            } else {
                splitString[i] = "0";
            }
        }

        return splitString;
    }

    private int[] convertHexStringToIntArray(String hexString, int lengthInBits, int splitNumber) {
        if (hexString == null) {
            return null;
        }

        if (validateHexString(hexString, lengthInBits)) {
            String[] splitString = splitHexString(hexString, lengthInBits, splitNumber);
            int[] splitInt = new int[splitString.length];

            for (int i = 0; i < splitString.length; i++) {
                splitInt[i] = Integer.parseUnsignedInt(splitString[i], 16);
            }

            return splitInt;
        } else {
            return null;
        }
    }

    private String decimalsToMac(int first, int last) {
        String firstHex = String.format("%06X", first); // 6 رقم هگز
        String lastHex = String.format("%06X", last);

        String part1 = String.join(":", firstHex.split("(?<=\\G..)"));
        String part2 = String.join(":", lastHex.split("(?<=\\G..)"));

        return part1 + ":" + part2;
    }

    private ArrayList<Integer> macToDecimals(String mac) {
        String[] parts = mac.split(":");
        String firstThree = String.join("", Arrays.copyOfRange(parts, 0, 3));
        String lastThree = String.join("", Arrays.copyOfRange(parts, 3, 6));

        int firstDecimal = Integer.parseInt(firstThree, 16);
        int lastDecimal = Integer.parseInt(lastThree, 16);

        ArrayList<Integer> arrayList = new ArrayList<Integer>();
        arrayList.add(firstDecimal); arrayList.add(lastDecimal);
        return arrayList;
    }

}