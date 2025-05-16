package com.pec.cubes.devices;

import static androidx.core.content.ContextCompat.registerReceiver;
import static com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions.withCrossFade;
import static com.pec.cubes.MainActivity.clicked;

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
import com.clj.fastble.callback.BleWriteCallback;
import com.clj.fastble.data.BleDevice;
import com.clj.fastble.exception.BleException;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.onsemi.androidble.BleUtil;
import com.pec.cubes.HA.ConnectionManager;
import com.pec.cubes.HA.Device;
import com.pec.cubes.HA.DeviceManager;
import com.pec.cubes.Interfaces.ConnectionDeviceCallback;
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
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.CompletableFuture;

/**
 * A simple {@link Fragment} subclass.
 * create an instance of this fragment.
 */
public class DevicesFragment extends Fragment {

    private String TAG = DevicesFragment.class.getName();
    private String targetMacAddress = "60:C0:BF:AF:17:79"; // مک آدرس دستگاه خود را اینجا وارد کنید
    private List<BluetoothGattCharacteristic> characteristics = new ArrayList<>();
    private int currentIndex = 0;
    private Handler handler = new Handler(Looper.getMainLooper());
    private BleDevice connectedDevice;

    View rootView;

    private String knownSerialNumber = "14012402"; // سریال نامبر دستگاه که می‌دانید
    private boolean readyPermissions = false;

    ShapeableImageView imageView;

    public int getImage(String imageName) {

        int drawableResourceId = this.getResources()
                .getIdentifier(imageName, "drawable", this.getActivity()
                        .getPackageName());
        return drawableResourceId;
    }


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_devices, container, false);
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
//                connectedDevice = bleDevice;
//                collectAllCharacteristics(gatt);
//                handler.postDelayed(() -> startReadingValues(), 500);
                setMemory(bleDevice, 4);
                setVolume(bleDevice, 45);
            }

            @Override
            public void onDisConnected(boolean isActiveDisConnected, BleDevice bleDevice, BluetoothGatt gatt, int status) {

            }
        });*/

        rootView.post(() -> {
            if (!DeviceManager.getInstance().getDevices(getContext()).isEmpty())
            {
                ConnectionManager.getInstance().toConnect(DeviceManager.getInstance().getDevices(getContext())
                        .get(0).getLeftDeviceData().getAddress());
                ConnectionManager.getInstance().toConnect(DeviceManager.getInstance().getDevices(getContext())
                        .get(0).getRightDeviceData().getAddress());
                switchToNewFragment();
            }
        });

        return rootView;
    }

//    @Override
//    protected void onPermissionOrConnectivityChanged(boolean isReady) {
//
//    }

    private void switchToNewFragment()
    {

        clicked();
//        if (!this.readyPermissions) return;
//        connectionManager.unregisterReceivers();
        NavController navController = Navigation.findNavController(rootView);
        navController.navigate(R.id.action_devicesFragment_to_deviceListFragment);
    }

    private void setDimensions(Space view, int width, int height){
        android.view.ViewGroup.LayoutParams params = view.getLayoutParams();
        params.width = width;
        params.height = height;
        view.setLayoutParams(params);
    }


//    @Override
//    public void onStart() {
//        super.onStart();
//        connectionManager.registerReceivers();
//    }
//
//    @Override
//    public void onStop() {
//        super.onStop();
//        connectionManager.unregisterReceivers();
//    }
//@Override
//public void onResume() {
//    super.onResume();
//    // Check permissions, Bluetooth and GPS
//    readyPermissions = connectionManager.check_Permissions_BluetoothAndGPS();
//
//    // If permissions were ready but now they're not, notify child classes
//    if (wasConnected && !readyPermissions) {
//        onPermissionOrConnectivityChanged(false);
//        wasConnected = false;
//    }
//}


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

    /**
     * کلاس برای نمایش وضعیت اتصال به کاربر
     */
    /*private class ConnectionStatusCallback implements Device.DeviceStatusListener {
        private AlertDialog progressDialog;
        
        public ConnectionStatusCallback() {
            // ایجاد دیالوگ پیشرفت
            progressDialog = new AlertDialog.Builder(requireActivity())
                .setTitle("در حال اتصال")
                .setMessage("لطفاً منتظر بمانید...")
                .setCancelable(false)
                .create();
        }
        

        @Override
        public void onBatteryChanged(int newBattery) {
            requireActivity().runOnUiThread(() -> 
                Toast.makeText(requireActivity(), "سطح باتری: " + newBattery + "%", Toast.LENGTH_SHORT).show()
            );
        }
        
        @Override
        public void onConnectionChanged(boolean isConnected) {
            requireActivity().runOnUiThread(() -> {
                progressDialog.dismiss();
                
                if (isConnected) {
                    Toast.makeText(requireActivity(), "اتصال موفقیت‌آمیز بود!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireActivity(), "اتصال ناموفق بود. لطفاً دوباره تلاش کنید.", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }*/



    // تعریف UUID های مربوط به سرویس و خصوصیت‌ها
    // این UUIDها باید با دستگاه بلوتوث شما مطابقت داشته باشند
    private static final String SERVICE_UUID = "4F85A001-8262-11E5-84A0-0002A5D5C51B"; // UUID سرویس خود را اینجا وارد کنید
    private static final String VOLUME_CHARACTERISTIC_UUID = "4F85A002-8262-11E5-84A0-0002A5D5C51B"; // UUID خصوصیت کنترل صدا
    private static final String MEMORY_CHARACTERISTIC_UUID = "4F85A003-8262-11E5-84A0-0002A5D5C51B"; // UUID خصوصیت مموری
    private void setVolume(BleDevice bleDevice, int value) {
        byte[] data = new byte[]{(byte) value};
        BleManager.getInstance().write(
                bleDevice,
                SERVICE_UUID,
                VOLUME_CHARACTERISTIC_UUID,
                data,
                new BleWriteCallback() {
                    @Override
                    public void onWriteSuccess(int current, int total, byte[] justWrite) {
                        Toast.makeText(requireActivity(), "مقدار صدا با موفقیت تنظیم شد", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onWriteFailure(BleException exception) {
                        Toast.makeText(requireActivity(), "خطا در تنظیم صدا: " + exception.getDescription(), Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void setMemory(BleDevice bleDevice, int value) {
        byte[] data = new byte[]{(byte) value};
        BleManager.getInstance().write(
                bleDevice,
                SERVICE_UUID,
                MEMORY_CHARACTERISTIC_UUID,
                data,
                new BleWriteCallback() {
                    @Override
                    public void onWriteSuccess(int current, int total, byte[] justWrite) {
                        Toast.makeText(requireActivity(), "مقدار مموری با موفقیت تنظیم شد", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onWriteFailure(BleException exception) {
                        Toast.makeText(requireActivity(), "خطا در تنظیم مموری: " + exception.getDescription(), Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }


}