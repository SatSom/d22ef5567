package com.pec.cubes.devices;

import static androidx.core.content.ContextCompat.registerReceiver;
import static com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions.withCrossFade;
import android.Manifest;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.*;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Space;
import android.widget.Toast;

import com.ark.ArkException;
import com.ark.CommunicationAdaptor;
import com.ark.Event;
import com.ark.EventHandler;
import com.ark.EventType;
import com.ark.Library;
import com.ark.ParameterList;
import com.ark.ParameterMemory;
import com.ark.ParameterMemoryList;
import com.ark.Product;
import com.ark.ProductDefinition;
import com.ark.ProductDefinitionList;
import com.ark.ProductManager;
import com.ark.WirelessCommunicationAdaptorStateType;
import com.clj.fastble.BleManager;
import com.clj.fastble.callback.BleGattCallback;
import com.clj.fastble.callback.BleReadCallback;
import com.clj.fastble.data.BleDevice;
import com.clj.fastble.exception.BleException;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.onsemi.androidble.BleUtil;
import com.pec.cubes.HA.ConnectionManager;
import com.pec.cubes.HA.Device;
import com.pec.cubes.HA.DeviceManager;
import com.pec.cubes.R;
import com.pec.cubes.Utils.BasePermissionFragment;
import com.pec.cubes.Utils.SDKSUtils;

import org.aviran.cookiebar2.CookieBar;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.ReentrantLock;

/**
 * A simple {@link Fragment} subclass.
 * create an instance of this fragment.
 */
public class DevicesFragment extends BasePermissionFragment {

    private String TAG = DevicesFragment.class.getName();
    private String targetMacAddress = "60:C0:BF:AF:17:79"; // مک آدرس دستگاه خود را اینجا وارد کنید
    private List<BluetoothGattCharacteristic> characteristics = new ArrayList<>();
    private int currentIndex = 0;
    private Handler handler = new Handler(Looper.getMainLooper());
    private BleDevice connectedDevice;


    private String knownSerialNumber = "14012402"; // سریال نامبر دستگاه که می‌دانید


    ShapeableImageView imageView;

    public int getImage(String imageName) {

        int drawableResourceId = this.getResources()
                .getIdentifier(imageName, "drawable", this.getActivity()
                        .getPackageName());
        return drawableResourceId;
    }


    @Override
    public View onCreateFragmentView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_devices, container, false);
//        SubsamplingScaleImageView imageView = (SubsamplingScaleImageView) rootView.findViewById(R.id.hearingAids);
//        imageView.setImage(ImageSource.resource(R.drawable.hearing_aid));
//        rootView = ConnectionManager.getInstance().setupWithFragmentView(
//                this, inflater, container, savedInstanceState,
//                R.layout.fragment_devices, this.);

        imageView = rootView.findViewById(R.id.hearingAids);
        MaterialButton pairBtn = rootView.findViewById(R.id.pairDeviceBtn);

        pairBtn.setOnClickListener(v -> switchToNewFragment());
        /*
        //! load image
        DrawableCrossFadeFactory factory =
                new DrawableCrossFadeFactory.Builder().setCrossFadeEnabled(true).build();
        Glide.with(this)
                .load(getImage("hearing_aid"))
                .transition(withCrossFade(factory))
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .skipMemoryCache( false )
                .placeholder(R.color.backgroundColor)
                .into(imageView);
        */

        ConnectionManager.getInstance().initialize(requireActivity());
        DeviceManager.getInstance().firstTimeInitialisation(requireActivity());
        Device nd = new Device(targetMacAddress, Device.Side.CENTRAL_LEFT);
//        nd.getVerifyConnect();

        /*BleManager.getInstance().init(requireActivity().getApplication());
        BleManager.getInstance()
                .enableLog(true)
                .setReConnectCount(1, 5000)
                .setSplitWriteNum(20)
                .setConnectOverTime(10000)
                .setOperateTimeout(5000);

        BleManager.getInstance().connect(targetMacAddress, new BleGattCallback() {
            @Override
            public void onStartConnect() {

            }

            @Override
            public void onConnectFail(BleDevice bleDevice, BleException exception) {

            }

            @Override
            public void onConnectSuccess(BleDevice bleDevice, BluetoothGatt gatt, int status) {

                Log.d(TAG, "اتصال موفقیت‌آمیز!");
                connectedDevice = bleDevice;
                collectAllCharacteristics(gatt);
                handler.postDelayed(() -> startReadingValues(), 500);
            }

            @Override
            public void onDisConnected(boolean isActiveDisConnected, BleDevice bleDevice, BluetoothGatt gatt, int status) {

            }
        });*/

//        try {
//            Setup();
//        } catch (Exception e) {
//            throw new RuntimeException(e);
//        }

        return rootView;
    }

    private void switchToNewFragment()
    {
        if (!this.readyPermissions) return;
        NavController navController = Navigation.findNavController(this.getView());
        navController.navigate(R.id.action_devicesFragment_to_deviceListFragment);
    }

    private void setDimensions(Space view, int width, int height){
        android.view.ViewGroup.LayoutParams params = view.getLayoutParams();
        params.width = width;
        params.height = height;
        view.setLayoutParams(params);
    }




    private void collectAllCharacteristics(BluetoothGatt gatt) {
        characteristics.clear();
        currentIndex = 0;

        List<BluetoothGattService> services = gatt.getServices();
        Log.d(TAG, "تعداد سرویس‌ها: " + services.size());

        for (BluetoothGattService service : services) {
            String serviceUuid = service.getUuid().toString();
            Log.d(TAG, "----------------------------------------");
            Log.d(TAG, "سرویس UUID: " + serviceUuid);

            List<BluetoothGattCharacteristic> chars = service.getCharacteristics();
            Log.d(TAG, "تعداد مشخصه‌ها در این سرویس: " + chars.size());

            for (BluetoothGattCharacteristic characteristic : chars) {
                Log.d(TAG, "مشخصه UUID: " + characteristic.getUuid().toString());

                // قابلیت‌های مشخصه
                int properties = characteristic.getProperties();
                if ((properties & BluetoothGattCharacteristic.PROPERTY_READ) > 0) {
                    characteristics.add(characteristic);
                    Log.d(TAG, "این مشخصه قابل خواندن است");
                } else {
                    Log.d(TAG, "این مشخصه قابل خواندن نیست");
                }
            }
        }

        Log.d(TAG, "تعداد کل مشخصه‌های قابل خواندن: " + characteristics.size());
    }

    private void startReadingValues() {
        if (characteristics.isEmpty()) {
            Log.d(TAG, "هیچ مشخصه قابل خواندنی یافت نشد");
            return;
        }

        readNextCharacteristic();
    }

    private void readNextCharacteristic() {
        if (currentIndex >= characteristics.size()) {
            Log.d(TAG, "تمام مقادیر خوانده شدند");
            return;
        }

        BluetoothGattCharacteristic characteristic = characteristics.get(currentIndex);
        String serviceUuid = characteristic.getService().getUuid().toString();
        String charUuid = characteristic.getUuid().toString();

        Log.d(TAG, "در حال خواندن مشخصه " + (currentIndex + 1) + "/" + characteristics.size());

        BleManager.getInstance().read(
                connectedDevice,
                serviceUuid,
                charUuid,
                new BleReadCallback() {
                    @Override
                    public void onReadSuccess(byte[] data) {
                        Log.d(TAG, "----------------------------------------");
                        Log.d(TAG, "سرویس UUID: " + serviceUuid);
                        Log.d(TAG, "مشخصه UUID: " + charUuid);

                        try {
                            // نمایش مقدار به صورت رشته
                            String stringValue = new String(data);
                            Log.i(TAG, "value string: " + stringValue);
                        } catch (Exception e) {
                            Log.d(TAG, "تبدیل به رشته با خطا مواجه شد");
                        }

                        // نمایش مقدار به صورت هگز
                        Log.e(TAG, "hex value: " + bytesToHex(data));

                        // برای برخی UUID‌های استاندارد، نام آنها را نمایش دهید
                        showKnownUuidName(charUuid);

                        // مشخصه بعدی را بخوانید
                        currentIndex++;
                        handler.postDelayed(() -> readNextCharacteristic(), 300);
                    }

                    @Override
                    public void onReadFailure(BleException exception) {
                        Log.e(TAG, "خطا در خواندن مشخصه [" + charUuid + "]: " + exception.toString());

                        // به مشخصه بعدی بروید
                        currentIndex++;
                        handler.postDelayed(() -> readNextCharacteristic(), 300);
                    }
                }
        );
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02X ", b));
        }
        return result.toString();
    }

    private void showKnownUuidName(String uuid) {
        switch (uuid.toLowerCase()) {
            case "00002a00-0000-1000-8000-00805f9b34fb":
                Log.d(TAG, "نام استاندارد: Device Name");
                break;
            case "00002a01-0000-1000-8000-00805f9b34fb":
                Log.d(TAG, "نام استاندارد: Appearance");
                break;
            case "00002a24-0000-1000-8000-00805f9b34fb":
                Log.d(TAG, "نام استاندارد: Model Number String");
                break;
            case "00002a25-0000-1000-8000-00805f9b34fb":
                Log.d(TAG, "نام استاندارد: Serial Number String");
                break;
            case "00002a26-0000-1000-8000-00805f9b34fb":
                Log.d(TAG, "نام استاندارد: Firmware Revision String");
                break;
            case "00002a27-0000-1000-8000-00805f9b34fb":
                Log.d(TAG, "نام استاندارد: Hardware Revision String");
                break;
            case "00002a28-0000-1000-8000-00805f9b34fb":
                Log.d(TAG, "نام استاندارد: Software Revision String");
                break;
            case "00002a29-0000-1000-8000-00805f9b34fb":
                Log.d(TAG, "نام استاندارد: Manufacturer Name String");
                break;
        }
    }


    void Setup() throws Exception {

        //----------------------------------------------------------------------
        Log.i(TAG, "In Setup " + Thread.currentThread().getId());

        BleUtil.BleManager_Init(requireActivity());

        // Get an instance of the Product Manager
        // This is where all interaction with the SDK starts
        productManager = ProductManager.getInstance();

        // Get an instance of the Event Handler
        // The Event Handler will provide asynchronous events pushed from the device
        eventHandler = productManager.getEventHandler();

        // Check the Event Handler for events for our tests
//        MonitorEventHandler();


        // Load the library file which has been stored by the app developer in the assets
        // folder

        String libraryPath = SDKSUtils.extractAsset(requireActivity(), "E7160SL.library");
        Log.i(TAG, libraryPath + " then\n");
        library = productManager.loadLibraryFromFile(libraryPath);

        // Get a list of all products within the library
        productList = library.getProducts();

//        Log.d(TAG, hearingAid_left.productList.getItem(0).getDescription());
        // For the purposes of the sample code here just get the first product in the list
        // There is only one product defined in the demo libary used here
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
        parameters  = memoryA.getParameters();

//        Log.d(TAG, "my value: " + hearingAid_left.parameters.getById("X_EQ_ChannelGain_dB[0]").getValue());

        // Get the parameter list from system memory
        systemParameters  = systemMemory.getParameters();

        // Get Bluetooth Adapter so we can turn Bluetooth off and on in tests
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();

//        commAdaptor = productManager.createWirelessCommunicationInterface(targetMacAddress);
//        commAdaptor.setVerifyNvmWrites(false);
//        commAdaptor.setEventHandler((eventHandler));
//        commAdaptor.connect();
    }

    private ProductManager productManager;
    private EventHandler eventHandler;
    private CommunicationAdaptor commAdaptor;
    private Library library;
    private ProductDefinitionList productList;
    private ProductDefinition productDefinition;
    private Product product;
    private ParameterMemoryList memories;
    private ParameterMemory memoryA;
    private ParameterMemory systemMemory;
    private ParameterList parameters;
    private ParameterList systemParameters;
    private BluetoothAdapter bluetoothAdapter;
    private static ReentrantLock eventHandlerLock = new ReentrantLock();
    private boolean testComplete = false;
    private Semaphore bluetoothOff = new Semaphore(0);
    private Semaphore bluetoothOn = new Semaphore(0);
    private String deviceName;
    private Semaphore connected = new Semaphore(0);
    private Semaphore disconnected = new Semaphore(0);
    private Semaphore deviceFound = new Semaphore(0);
    private void MonitorEventHandler() {
        // Events from the EventHandler instance obtained from the SDK must be checked for on a separate
        // thread in a loop.  EventHandler.getEvent() will return an event if present, otherwise it
        // will be a blocking call.  For this reason it is important to ensure that the work done here
        // be on its own thread.
        // Based on the event type appropriate action can be taken in your application.

        final int DEVICE_NAME = 0;
        final int OBJTWO = 1;

//        Runnable runnable = new Runnable() {
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {

                    eventHandlerLock.lock();
                    Log.i(TAG, "Starting Event Handler " + Thread.currentThread().getId());
                    while (!testComplete) {
                        Event event = eventHandler.getEvent();
                        EventType type = event.getType();

                        JSONObject jsonObject = new JSONObject(event.getData());
                        JSONArray jsonEvent = jsonObject.getJSONArray("Event");

                        JSONObject device;
                        JSONObject DeviceID;
                        switch (type) {

                            case kActiveEvent:
                                Log.i(TAG, type.name());
                                Log.i(TAG, event.getData());

                                JSONObject active = jsonEvent.getJSONObject(0);
                                Log.i(TAG, active.getString("IsActive"));

                                if (active.getInt("IsActive") == 0) {
                                    bluetoothOff.release();
                                    bluetoothOn.drainPermits();
                                }
                                if (active.getInt("IsActive") == 1) {
                                    bluetoothOn.release();
                                }
                                break;
                            case kScanEvent:
                                Log.i(TAG, type.name());
                                Log.i(TAG, event.getData());

                                device = jsonEvent.getJSONObject(DEVICE_NAME);
                                DeviceID = jsonEvent.getJSONObject(1);

                                if (device.getString("DeviceName").compareTo(deviceName) == 0) {
                                    Log.i(TAG, "Device Found " + DeviceID.getString("DeviceID"));
                                    String deviceAddress = DeviceID.getString("DeviceID");
                                    Log.i(TAG, "my deviceID : " + deviceAddress + ", " + targetMacAddress);
                                    deviceFound.release();
                                }
                                break;
                            case kConnectionEvent:
                                Log.i(TAG, type.name());
                                Log.i(TAG, event.getData());
                                JSONObject deviceConnStat = jsonEvent.getJSONObject(OBJTWO);
                                int state = deviceConnStat.getInt("ConnectionState");

                                if (state == WirelessCommunicationAdaptorStateType.kConnected.ordinal()) {
                                    connected.release();
                                    Log.i(TAG, "Received Connect " + Thread.currentThread().getId());
                                }
                                if (state == WirelessCommunicationAdaptorStateType.kDisconnected.ordinal()) {
                                    disconnected.release();
                                    Log.i(TAG, "Received Disconnect " + Thread.currentThread().getId());
                                }
                                break;
                            case kBatteryEvent:
                                Log.i(TAG, type.name());
                                Log.i(TAG, event.getData());
                                break;
                            case kVolumeEvent:
                            case kMemoryEvent:
                                Log.i(TAG, type.name());
                                Log.i(TAG, event.getData());
                                JSONObject memory = jsonEvent.getJSONObject(OBJTWO);
                                break;
                            case kExitEvent:
                                Log.i(TAG, type.name());
                                testComplete = true;
                        }

                    }

                    eventHandlerLock.unlock();
                    Log.i(TAG, "Exit Event Handler " + Thread.currentThread().getId());
                } catch (ArkException | JSONException e) {
                    Log.e(TAG, Objects.requireNonNull(e.getMessage()));
                }
            }
        });

//        AsyncTask.execute(runnable);
        thread.start();
    }
}