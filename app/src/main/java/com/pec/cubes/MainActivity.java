package com.pec.cubes;

import static android.Manifest.permission.BLUETOOTH;
import static android.Manifest.permission.BLUETOOTH_SCAN;

import static com.pec.cubes.HA.Device.convertHexStringToIntArray;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.content.pm.PackageManager;
import android.os.Bundle;

import androidx.annotation.RequiresApi;
import androidx.annotation.RequiresPermission;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.*;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import android.Manifest;
import android.content.Context;
import android.os.*;
import android.util.Log;

import com.ark.ArkException;
import com.ark.AsyncResult;
import com.ark.CommunicationAdaptor;
import com.ark.CommunicationPort;
import com.ark.ConnectedDeviceList;
import com.ark.Event;
import com.ark.EventHandler;
import com.ark.EventType;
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
import com.ark.WirelessProgrammerType;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.onsemi.androidble.BleUtil;
import com.pec.cubes.HA.BleSyncService;
import com.pec.cubes.HA.ConnectionManager;
import com.pec.cubes.HA.DeviceManager;
import com.pec.cubes.Utils.Events.ScanEvent;
import com.pec.cubes.Utils.EventsHadlers.EventReceiver;
import com.pec.cubes.Utils.SDKSUtils;
import com.pec.cubes.databinding.ActivityMainBinding;
import com.pec.cubes.devices.SharedViewModel;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;


import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;


import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import iam.thevoid.batteryview.BatteryView;


public class MainActivity extends AppCompatActivity
        implements ConnectionManager.OnBluetoothGpsReadyListener, ConnectionManager.PermissionCallback {

    private boolean readyPermissions = false;

    // Flag to track if we were previously connected
    private boolean wasConnected = false;

    public static final int BLE_ENABLE_CODE = 2;
    private static final int REQUEST_BLUETOOTH_SCAN = 1;
    private static final String TAG = MainActivity.class.getSimpleName();
    ActivityMainBinding binding;
//    MaterialTextView connectionTxet;

//    ViewPager2 viewPager2;
//    ArrayList<Fragment> fragmentArrayList = new ArrayList<>();
//    BottomNavigationView bottomNavigationView;
    private ConnectionManager connectionManager;


    private String offlineDeviceAddress = "60:C0:BF:AF:17:79";
    private String pairedDeviceName = "Ezairo 7160SL";
    private String deviceAddress = "60:C0:BF:AF:17:79";
    private String deviceName;

    private boolean doubleBackToExitPressedOnce = false;
    private Toast backToast;

    private static ReentrantLock eventHandlerLock = new ReentrantLock();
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

    private static Boolean clickedAddDevices = false;
    public static void clicked()
    {
        clickedAddDevices = true;
    }
//    public static Boolean
    public enum ReadWriteMode
    {
        NVM,
        RAM,
        NVM_ALL,
        CANCELLED
    };

    public static final String[] BLUETOOTH_PERMISSIONS_S = {BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT};

    private Semaphore connected = new Semaphore(0);
    private Semaphore disconnected = new Semaphore(0);
    private Semaphore deviceFound = new Semaphore(0);
    private boolean testComplete = false;
    private Semaphore bluetoothOff = new Semaphore(0);
    private Semaphore bluetoothOn = new Semaphore(0);

    private static final String[] LOCATION_PERMS = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION,
            Manifest.permission.BLUETOOTH_ADMIN, BLUETOOTH
    };
    private static final int INITIAL_REQUEST = 1337;
    private static final int LOCATION_REQUEST = INITIAL_REQUEST + 3;

    private NavController navController;

    @RequiresApi(api = Build.VERSION_CODES.S)
    @RequiresPermission
            (value = "android.permission.BLUETOOTH_CONNECT")

    private static final int REQUEST_ENABLE_BT = 1;

    LinearLayout leftBatteryLayout, rightBatteryLayout;
    BatteryView leftBatteryView, rightBatteryView;
    TextView leftBatteryTV, rightBatteryTV;

    /**
     * One-shot Android 13+ POST_NOTIFICATIONS permission request. Without
     * it the foreground service still runs, but the notification is hidden
     * which makes some OEMs more aggressive about killing the service.
     */
    private final androidx.activity.result.ActivityResultLauncher<String>
            requestPostNotificationsLauncher = registerForActivityResult(
                    new androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                    granted -> Log.d(TAG, "POST_NOTIFICATIONS granted=" + granted));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);


//        binding = ActivityMainBinding.inflate(getLayoutInflater());
//        setContentView(binding.getRoot());
        setContentView(R.layout.activity_main);

        // Ask for POST_NOTIFICATIONS (Android 13+) and a battery-optimization
        // exemption on first launch. Both improve foreground-service survival;
        // both are skipped silently if already granted / declined.
        maybeRequestPostNotifications();
        maybeRequestBatteryOptimizationExemption();

//        window.setFlags(
//                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
//                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
//        )

        getWindow().addFlags(
//                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        );

        StrictMode.ThreadPolicy policy = new StrictMode.ThreadPolicy.Builder().permitAll().build();
        StrictMode.setThreadPolicy(policy);

        ShimmerFrameLayout shimmerTitle = findViewById(R.id.shimmerImageTitle);
        shimmerTitle.stopShimmer();
        shimmerTitle.hideShimmer();

        leftBatteryLayout = findViewById(R.id.batteryLeftLayout);
        leftBatteryView =   findViewById(R.id.leftBatteryMain);
        leftBatteryTV = findViewById(R.id.leftBattery_tvMain);
        rightBatteryLayout = findViewById(R.id.batteryRightLayout);
        rightBatteryView =   findViewById(R.id.rightBatteryMain);
        rightBatteryTV = findViewById(R.id.rightBattery_tvMain);

        // مقداردهی اولیه ConnectionManager
        connectionManager = ConnectionManager.getInstance();
        connectionManager.initialize(this);
        connectionManager.setBluetoothGpsReadyListener(this);
        connectionManager.setPermissionCallback(this);

        DeviceManager.getInstance().firstTimeInitialisation(this);
        // Defensive: make sure the foreground service is running. SplashActivity
        // is the normal entry point and starts it; this covers cold-starts that
        // skip Splash (deep links, restored backstack, etc.). The service holds
        // the SDK adaptors alive across the process boundary so reopening the
        // app finds them already warm. Idempotent - re-starting a running
        // service just delivers another onStartCommand which the service
        // ignores.
        BleSyncService.start(this);
        DeviceManager.getInstance().warmInitSavedPair(this);

        SharedViewModel vm = new ViewModelProvider(this).get(SharedViewModel.class);

        vm.getLeftBattery().observe(this, level -> {

            if (level == null) return;          // اگه مقدار نیومده، هیچی نکن
            if (level <= 0) {                    // اگه مقدار اولیه‌ی -1 بود
                leftBatteryLayout.setAlpha(0f);
                return;
            }
            leftBatteryLayout.setAlpha(1f);
            int safeLevel = Math.min(100, Math.max(0, level.intValue())); // کَلمپ 0..100
            leftBatteryView.setBatteryLevel(safeLevel);
            leftBatteryTV.setText(safeLevel + "%");
        });

        vm.getRightBattery().observe(this, level ->{
            if (level == null || level <= 0) {
                rightBatteryLayout.setAlpha(0f);
                return;
            }

            rightBatteryLayout.setAlpha(1f);
            int safeLevel = Math.min(100, Math.max(0, level.intValue())); // کَلمپ 0..100
            rightBatteryView.setBatteryLevel(safeLevel);
            rightBatteryTV.setText(safeLevel + "%");
        });

//        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
//                .findFragmentById(R.id.nav_graph_devices);
//        NavController navController = navHostFragment.getNavController();

//        initialActionNvaigationBar();
//        binding.bottomNavigationView.setSelectedItemId(R.id.devicesScreen);

//        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment);
//        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);
//        NavigationUI.setupWithNavController(bottomNavigationView, navController);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        navController = navHostFragment.getNavController();
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);
//        NavigationUI.setupWithNavController(bottomNavigationView, navController);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            // جلوگیری از کلیک‌های تکراری روی همون Fragment
            if (itemId == navController.getCurrentDestination().getId()) {
                return true;
            }

            switch (itemId) {
                case R.id.devicesFragment:
                    if (clickedAddDevices || !DeviceManager.getInstance().getModels().isEmpty())
                        navController.navigate(R.id.deviceListFragment);
                    else
                        navController.navigate(R.id.devicesFragment);
                    return true;

                case R.id.supportFragment:
                    navController.navigate(R.id.supportFragment);
                    return true;

                case R.id.menuFragment:
                    navController.navigate(R.id.aboutFragment);
                    return true;
            }
            return false;
        });

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            int destId = destination.getId();

            // کنترل visibility
            if (destId == R.id.homeFragment) {
                bottomNavigationView.setVisibility(View.GONE);
            } else {
                bottomNavigationView.setVisibility(View.VISIBLE);
            }

            // روشن کردن دکمه مربوطه
            Menu menu = bottomNavigationView.getMenu();
            for (int i = menu.size()-1; i > -1; --i) {
                MenuItem item = menu.getItem(i);
                item.setChecked(item.getItemId() == destId);
            }
        });

/*
        bottomNavigationView.setOnItemSelectedListener(item -> {


            switch (item.getItemId()) {
                case R.id.devicesFragment:
                    Log.d(TAG, "destId: " + item.getItemId());
                    if (clickedAddDevices || !DeviceManager.getInstance().getModels().isEmpty())
                        navController.navigate(R.id.deviceListFragment);
                    else navController.navigate(R.id.devicesFragment);
                    item.setChecked(true);
                    return true;
                case R.id.supportFragment:
                    Log.d(TAG, "destId: " + item.getItemId());
                    navController.navigate(R.id.supportFragment);
                    item.setChecked(true);
                    return true;
                case R.id.menuFragment:
                    Log.d(TAG, "destId: " + item.getItemId());
                    navController.navigate(R.id.menuFragment);
                    item.setChecked(true);
                    return true;
            }
            return false;
        });



        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            int destId = destination.getId();

            if (destId == R.id.homeFragment) {
                bottomNavigationView.setVisibility(View.GONE);
            } else {
                bottomNavigationView.setVisibility(View.VISIBLE);
            }

             Log.d(TAG, "1-destId: " + destId);

            if (destId == R.id.devicesFragment) {
                bottomNavigationView.setSelectedItemId(R.id.devicesFragment);
                bottomNavigationView.getMenu().findItem(R.id.devicesFragment).setChecked(true);
            } else if (destId == R.id.supportFragment) {
                bottomNavigationView.setSelectedItemId(R.id.supportFragment);
                bottomNavigationView.getMenu().findItem(R.id.supportFragment).setChecked(true);
            } else if (destId == R.id.menuFragment) {
                bottomNavigationView.setSelectedItemId(R.id.menuFragment);
                bottomNavigationView.getMenu().findItem(R.id.menuFragment).setChecked(true);
            } else {
                // این قسمت برای فرگمنت‌های داخلی هست که نمی‌خوای bottomNavigationView چیزی رو نشون بده یا تغییر بده
            }
        });
*/


        /*Thread thread = new Thread(() -> {
            try {
                Setup();

                ConnectAndReconnect();
            } catch (Exception e) {
                Log.v(TAG, "kharrrrrrrr ;D  " + e.getMessage());
            }
            // اینجا کد مورد نظر خودت را قرار بده
            System.out.println("کد شما در یک thread دیگر اجرا شد!");
        });

        thread.start(); // اجرای thread جدید

        System.out.println("کد اصلی در حال اجرا...");
*/


    }

    /**
     * Request POST_NOTIFICATIONS on Android 13+. We use the
     * ActivityResultContracts launcher (registered as a field above);
     * no-op on older Android where the permission is auto-granted at
     * install time. Idempotent - launcher.launch() is a no-op if already
     * granted.
     */
    private void maybeRequestPostNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) return;
        requestPostNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    /** Prefs key flagging that we've already shown the battery-opt
     *  exemption dialog at least once. Don't nag if the user declined. */
    private static final String PREF_BATTERY_OPT_PROMPTED = "battery_opt_prompted";

    /**
     * Show the system "ignore battery optimization" dialog at most once
     * per install. Without it Oplus / Realme (and most aggressive OEMs)
     * will eventually kill our foreground service while backgrounded,
     * causing a cold-start hit on next open. The OS-shown dialog asks
     * the user to confirm; we don't trigger it again whether they accept
     * or decline so we never nag.
     */
    private void maybeRequestBatteryOptimizationExemption() {
        android.os.PowerManager pm =
                (android.os.PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm == null) return;
        if (pm.isIgnoringBatteryOptimizations(getPackageName())) return;
        android.content.SharedPreferences prefs =
                getSharedPreferences("DevicePreferences", MODE_PRIVATE);
        if (prefs.getBoolean(PREF_BATTERY_OPT_PROMPTED, false)) return;
        prefs.edit().putBoolean(PREF_BATTERY_OPT_PROMPTED, true).apply();
        try {
            android.content.Intent i = new android.content.Intent(
                    android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            i.setData(android.net.Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (android.content.ActivityNotFoundException e) {
            Log.w(TAG, "battery-opt dialog not available on this device: " + e.getMessage());
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        // ثبت BroadcastReceiver در onStart اکتیویتی
        connectionManager.registerReceivers();
    }

    @Override
    protected void onStop() {
        super.onStop();
        // لغو ثبت BroadcastReceiver در onStop اکتیویتی
        connectionManager.unregisterReceivers();
    }
    @Override
    public void onBluetoothOrGpsDisconnected() {
        readyPermissions = false;
        wasConnected = false;
//        onPermissionOrConnectivityChanged(false);

        // نمایش پیام به کاربر
//        requireActivity().runOnUiThread(() ->
//                Toast.makeText(requireContext(),
//                        "بلوتوث یا GPS خاموش شده است. لطفاً آن‌ها را روشن کنید.",
//                        Toast.LENGTH_LONG).show());
        readyPermissions = connectionManager.check_Permissions_BluetoothAndGPS();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Check permissions, Bluetooth and GPS
        readyPermissions = connectionManager.check_Permissions_BluetoothAndGPS();

        // If permissions were ready but now they're not, notify child classes
        if (wasConnected && !readyPermissions) {
//            onPermissionOrConnectivityChanged(false);
            wasConnected = false;
        }
    }

    @Override
    public void onPermissionGranted() {
//         Permission granted, now check if BT and GPS are also ready
        connectionManager.check_Permissions_BluetoothAndGPS();
        connectionManager.checkBluetoothAndGPSState();
    }

    @Override
    public void onBluetoothGpsReady() {
        // این متد در کلاس‌های فرزند پیاده‌سازی می‌شود
        readyPermissions = true;
        wasConnected = true;
    }
    @Override
    public void onPause() {
        super.onPause();
        // Save current connectivity state
        wasConnected = readyPermissions;
    }

    //    @Override
    public void onPermissionDenied() {
        readyPermissions = false;
        wasConnected = false;
//        onPermissionOrConnectivityChanged(false);
//        Toast.makeText(requireContext(), "برای استفاده از اپلیکیشن CUBE، دسترسی‌های لازم باید فعال باشند", Toast.LENGTH_LONG).show();
    }

    // Helper method to check if we're ready to connect
    protected boolean isReadyToConnect() {
        return readyPermissions;
    }



    private BroadcastReceiver mBroadCastReceiverPair = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            final String action = intent.getAction();

            if (action.equals(BluetoothDevice.ACTION_BOND_STATE_CHANGED)) {
                BluetoothDevice mDevice = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);

                if (ActivityCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    // TODO: Consider calling
                    //    ActivityCompat#requestPermissions
                    // here to request the missing permissions, and then overriding
                    //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                    //                                          int[] grantResults)
                    // to handle the case where the user grants the permission. See the documentation
                    // for ActivityCompat#requestPermissions for more details.
                    return;
                }
                if (mDevice.getBondState() == BluetoothDevice.BOND_BONDED) {
                    Log.d("MYBLUETOOTH", "BroadcastReceiver : BOND_BONDED.");
                 }
                if (mDevice.getBondState() == BluetoothDevice.BOND_BONDING) {
                    Log.d("MYBLUETOOTH", "BroadcastReceiver : BOND_BONDING.");
                }

                if (mDevice.getBondState() == BluetoothDevice.BOND_NONE) {
                    Log.d("MYBLUETOOTH", "BroadcastReceiver : BOND_NONE.");
                }
            }
        }
    };

    @Override
    protected void onDestroy() {
        // mReceiver is never registered anywhere in this Activity, so an
        // unconditional unregisterReceiver(mReceiver) throws
        // IllegalArgumentException ("Receiver not registered") and crashes
        // the app on every destroy/relaunch (config-change, etc.). Guard it.
        try {
            unregisterReceiver(mReceiver);
        } catch (IllegalArgumentException ignored) {
            // not registered — nothing to unregister
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {//Press the back button again to exit!

        boolean isExitingApp = navController.getCurrentBackStack().getValue().size() <= 2;

        if (isExitingApp) {
            if (doubleBackToExitPressedOnce) {
                super.onBackPressed(); // خروج واقعی
                return;
            }

            this.doubleBackToExitPressedOnce = true;
            Toast.makeText(this, "Press the back button again to exit!", Toast.LENGTH_SHORT).show();

            new Handler().postDelayed(() -> doubleBackToExitPressedOnce = false, 2000);
        } else {
            super.onBackPressed(); // حالت عادی، فقط یک بار
        }
    }

    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                BluetoothDevice device = intent
                        .getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                Log.i(TAG+" BT", device.getName() + "\n" + device.getAddress());
            }
        }
    };


/*
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        switch (requestCode) {
            case BLE_ENABLE_CODE:
                if (resultCode != RESULT_OK) {
//                    Configuration.instance().showMessage(getString(R.string.bluetooth_disabled), this);
                    finish();
                } else if (resultCode == RESULT_OK) {
//                    Configuration.instance().showMessage(getString(R.string.bluetooth_enabled), this);
                }
        }
    }
*/

    private boolean canAccessLocation() {
        return (hasPermission(LOCATION_PERMS[0], LOCATION_PERMS[1]));
    }

    private boolean hasPermission(String perm, String perm2) {
        return (PackageManager.PERMISSION_GRANTED == checkSelfPermission(perm)) && (PackageManager.PERMISSION_GRANTED == checkSelfPermission(perm2));
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {

        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        Log.d(TAG, "requestCode: " + requestCode);

        switch (requestCode) {
            case LOCATION_REQUEST:
                if (canAccessLocation()) {
                    Toast.makeText(this, getString(R.string.msg_permission_granted), Toast.LENGTH_SHORT).show();
                }
                break;

        }
    }




    // Create a BroadcastReceiver for ACTION_FOUND.
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                // Discovery has found a device. Get the BluetoothDevice
                // object and its info from the Intent.
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (ActivityCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    // TODO: Consider calling
                    //    ActivityCompat#requestPermissions
                    // here to request the missing permissions, and then overriding
                    //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                    //                                          int[] grantResults)
                    // to handle the case where the user grants the permission. See the documentation
                    // for ActivityCompat#requestPermissions for more details.
                    return;
                }
                String deviceName = device.getName();
                String deviceHardwareAddress = device.getAddress(); // MAC address
                Log.i(TAG, "Connected device ID: " + deviceHardwareAddress);
            }
        }
    };



    public void checkPermission(String permission, int requestCode)
    {
        // Use this check to determine whether Bluetooth classic is supported on the device.
// Then you can selectively disable BLE-related features.
        boolean bluetoothAvailable = getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH);

// Use this check to determine whether BLE is supported on the device. Then
// you can selectively disable BLE-related features.
        boolean bluetoothLEAvailable = getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE);
        // Checking if permission is not granted
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_DENIED) {
            ActivityCompat.requestPermissions(this, new String[] { permission }, requestCode);
        }
        else {
            Toast.makeText(this, "Permission already granted", Toast.LENGTH_SHORT).show();
        }
    }

    void myCjeck() throws Exception {
        deviceName = pairedDeviceName;
        ConnectedDeviceList deviceList =  productManager.wirelessGetConnectedDevices();
        int count = deviceList.getCount();
        Log.i(TAG, "Number of connected device found: " + count);
        if (count > 0) {
            for (int i = 0; i < count; i++) {
                String name = deviceList.getItem(i).getName();
                Log.i(TAG, "Connected device name: " + name);
                if (name.equals(deviceName))
                {
                    deviceAddress = deviceList.getItem(i).getId();
                    Log.i(TAG, "Connected device ID: " + deviceAddress);
                    deviceFound.release();
                }
            }
        }
    }

    void Setup() throws Exception {

        //----------------------------------------------------------------------
        Log.i(TAG, "In Setup " + Thread.currentThread().getId());
//        Context appContext = InstrumentationRegistry.getTargetContext();
//        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();

        // For the Android SDK we need to pass in the application context
        // via the following API call.  This should always be done first.
        BleUtil.BleManager_Init(this);

        // Get an instance of the Product Manager
        // This is where all interaction with the SDK starts
        productManager = ProductManager.getInstance();
//        hearingAid_right.productManager = ProductManager.getInstance();

        // Get an instance of the Event Handler
        // The Event Handler will provide asynchronous events pushed from the device
        eventHandler = productManager.getEventHandler();
//        hearingAid_right.eventHandler = hearingAid_right.productManager.getEventHandler();

        // Check the Event Handler for events for our tests
        MonitorEventHandler();


        // Load the library file which has been stored by the app developer in the assets
        // folder
        //String libraryPath = SDKSUtils.extractAsset(appContext, "E7150SL.library");
        String libraryPath = SDKSUtils.extractAsset(this, "E7160SL.library");
        Log.i(TAG, libraryPath + " then\n");
        library = productManager.loadLibraryFromFile(libraryPath);

        // Get a list of all products within the library
        productList = library.getProducts();
//        hearingAid_right.productList = hearingAid_right.library.getProducts();

//        Log.d(TAG, hearingAid_left.productList.getItem(0).getDescription());
        // For the purposes of the sample code here just get the first product in the list
        // There is only one product defined in the demo libary used here
        productDefinition = productList.getItem(0);
//        hearingAid_right.productDefinition = hearingAid_right.productList.getItem(0);

        // Create an instance of this product from its definition
        product = productDefinition.createProduct();
//        hearingAid_right.product = hearingAid_right.productDefinition.createProduct();

        // From the product get the parameter memory list
        memories = product.getMemories();
//        hearingAid_right.memories = hearingAid_right.product.getMemories();

        // For the purposes of the sample code here just get the first memory in the list
        memoryA = memories.getItem(0);
//        hearingAid_right.memoryA = hearingAid_right.memories.getItem(0);

        // From the product get the system memory
        systemMemory = product.getSystemMemory();
//        hearingAid_right.systemMemory = hearingAid_right.product.getSystemMemory();

        // Get the parameter list from the first memory
        parameters  = memoryA.getParameters();
//        hearingAid_right.parameters = hearingAid_right.memoryA.getParameters();

//        Log.d(TAG, "my value: " + hearingAid_left.parameters.getById("X_EQ_ChannelGain_dB[0]").getValue());

        // Get the parameter list from system memory
        systemParameters  = systemMemory.getParameters();
//        hearingAid_right.systemParameters = hearingAid_right.systemMemory.getParameters();

        // Get Bluetooth Adapter so we can turn Bluetooth off and on in tests
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();

        commAdaptor = productManager.createWirelessCommunicationInterface(deviceAddress);
        commAdaptor.setVerifyNvmWrites(false);
        commAdaptor.setEventHandler((eventHandler));
        commAdaptor.connect();
    }

    public void ScanForDevice() throws Exception {
        // Check for connected devices before scanning
        deviceName = pairedDeviceName;
        ConnectedDeviceList deviceList =  productManager.wirelessGetConnectedDevices();
        int count = deviceList.getCount();
        Log.i(TAG, "ScanForDevice Number of connected device found: " + count);
        if (count > 0) {
            for (int i = 0; i < count; i++) {
                String name = deviceList.getItem(i).getName();
                Log.i(TAG, "ScanForDevice Connected device name: " + name);
                if (name.equals(deviceName))
                {
                    deviceAddress = deviceList.getItem(i).getId();
                    Log.i(TAG, "ScanForDevice Connected device ID: " + deviceAddress);
                    deviceFound.release();
                }
            }
        }
        boolean noDeviceFound = false;

        AsyncResult asyncScan = null;
        if (deviceAddress.length() == 0) {
            asyncScan = productManager.beginScanForWirelessDevices(WirelessProgrammerType.kPlatformDefault, "", CommunicationPort.kLeft, "", false);
            WaitUntilFinished(asyncScan);
        }

        if (!deviceFound.tryAcquire(30L, TimeUnit.SECONDS)) {
            noDeviceFound = true;
        }


        if (asyncScan != null) {
            productManager.endScanForWirelessDevices(asyncScan);
        }

        if (noDeviceFound) {
            throw new RuntimeException();
        }
    }

    private boolean WaitUntilFinished(AsyncResult asyncResult) throws Exception {
        // This helper function will monitor the AsyncResult instance returned by all
        // SDK asynchronous API calls (ones that are prefixed with "begin"). It will wait
        // until the AsyncResult indicates that the API call has completed and that the
        // progress value increments.

        int timeOut;
        int sleep = 50; //ms
        boolean isFinished = false;
        int progress = 0;
        int previous_progress = 0;
        int print_progress = 0;
        int initial_timeout = 60000; //ms -> 60 seconds

        timeOut = initial_timeout;

        Log.i(TAG, "WaitUntilFinished Async call started.  Waiting to finished...");
        while (!isFinished && (timeOut > 0)) {
            isFinished = asyncResult.isIsFinished();
            progress = asyncResult.getProgressValue();
            Thread.sleep(sleep);

            if (progress >= print_progress + 5) {
                Log.i(TAG, "WaitUntilFinished Progress: " + progress);
                print_progress = progress;
            }

            // Decrement the timeout only if we are not making progress.
            // If the progress bar is moving then reset the timeout.
            // We need the way we handle the timeout to be a bit dynamic to account
            // for some programmers that are much slower than others
            timeOut = (progress > previous_progress) ? initial_timeout : timeOut - sleep;
            previous_progress = progress;
        }

        // Once an asynchronous call has completed its progress value will always be 100
        try {
            asyncResult.getResult();
        }
        catch  ( ArkException e) {
            Log.i(TAG, e.getMessage());
            throw e;
        }
        progress = asyncResult.getProgressValue();


        Log.i(TAG, "WaitUntilFinished Async call finished, " + progress);
        return isFinished;
    }

    @SuppressLint("MissingPermission")
    public void TearDown() throws Exception {
        Log.i(TAG, "In TearDown " + Thread.currentThread().getId());

        // Just incase a test fails without re-enabling bluetooth, do so here
        int state = bluetoothAdapter.getState();
        if (state == BluetoothAdapter.STATE_OFF) {
            bluetoothAdapter.enable();
        }

        eventHandler.exit();
        Thread.sleep(2000);

        BleUtil.BleManager_DeInit();
        Thread.sleep(3000);
    }


    private static final int DEVICE_NAME = 0;
    private static final int DEVICE_MAC = 1;
    private static final int DEVICE_RSSI = 2;
    private static final int MANUFACTURING_DATA = 3;

    private AsyncResult asyncResult;
    private EventReceiver<ScanEvent> scanEventEventReceiver = new EventReceiver<ScanEvent>() {
        @Override
        public void onEvent(String name, ScanEvent data) throws JSONException {

            try {
                JSONObject jsonObject = new JSONObject(data.data);
                JSONArray scanEvent = jsonObject.getJSONArray(getString(R.string.event_json_obj));
                JSONObject manufacturingData = scanEvent.getJSONObject(MANUFACTURING_DATA);

                String manuData = manufacturingData.getString(getString(R.string.device_manu_data_json));

                Log.d(TAG, "0scanEvent: " + scanEvent + ", manufacturingData: " + manuData );
                parseJsonData(data);
                /*try {
//                    HearingAidModel.Side advertisingSide = (manuData.substring(4, 6).equals(getString(R.string.left_advertising_data))) ? HearingAidModel.Side.Left : HearingAidModel.Side.Right;
                    if (advertisingSide == side) {
                        BLEDeviceWrapper deviceWrapper = parseJsonData(data);

                        if (!isDuplicate(deviceWrapper)) {
                            bleDeviceList.add(deviceWrapper);
                            bleAdaptor.notifyDataSetChanged();
                        }
                    }
                } catch (StringIndexOutOfBoundsException e) {
                    Log.e(TAG, e.getMessage());
                }*/

            } catch (JSONException e) {
                Log.e(TAG, e.getMessage());
            }
        }
    };

    private void parseJsonData(ScanEvent data) throws JSONException {
        JSONObject jsonObject = new JSONObject(data.data);
        JSONArray scanEvent = jsonObject.getJSONArray(getString(R.string.event_json_obj));
        JSONObject deviceName = scanEvent.getJSONObject(DEVICE_NAME);
        JSONObject deviceMAC = scanEvent.getJSONObject(DEVICE_MAC);
        JSONObject deviceRSSI = scanEvent.getJSONObject(DEVICE_RSSI);
        JSONObject manufacturingData = scanEvent.getJSONObject(MANUFACTURING_DATA);

        Log.d(TAG, "0deviceName: " + deviceName + ", deviceMAC: " + deviceMAC + ", deviceRSSI: " + deviceRSSI + ", manufacturingData: " + manufacturingData);
        Log.d(TAG, "1deviceName: " + deviceName.getString(getString(R.string.device_name_json)) + ", deviceMAC: " + deviceMAC.getString(getString(R.string.device_id_json))
                + ", deviceRSSI: " + deviceRSSI.getInt(getString(R.string.device_rssi_json)) + ", manufacturingData: " + manufacturingData.getString(getString(R.string.device_manu_data_json)));
//        return new BLEDeviceWrapper(deviceMAC.getString(getString(R.string.device_id_json)), deviceName.getString(getString(R.string.device_name_json)), deviceRSSI.getInt(getString(R.string.device_rssi_json)), manufacturingData.getString(getString(R.string.device_manu_data_json)), side);
    }



    private void startScanning() {
        try {
            Log.e(TAG, "ooooooi");
//            asyncResult = Configuration.getProductManager().beginScanForWirelessDevices(WirelessProgrammerType.kPlatformDefault, "", Configuration.instance().communicationPort, "", false);
            productManager.beginScanForWirelessDevices(WirelessProgrammerType.kPlatformDefault, "", CommunicationPort.kLeft, "", false);
            Log.e(TAG, "iiioooooooooo");
        } catch (ArkException e) {
            Log.e(TAG, "1- kherrror + " + e.getMessage());
        } catch (Exception e) {
            Log.e(TAG, "2 - kherrror + " + e.getMessage());
        }
    }


    private final String password = "EF0FDB0C01E2B47132D1AED0";
    public void ConnectAndReconnect() throws Exception {
        Thread.sleep(4000);
//        ScanForDevice();
//        commAdaptor = productManager.createWirelessCommunicationInterface(deviceAddress);
//        commAdaptor.setVerifyNvmWrites(false);
//        commAdaptor.setEventHandler((eventHandler));
        boolean failed = false;

//        product.setCurrentMemory(ParameterSpace.kNvmMemory2);

//        commAdaptor.connect();

        if (!connected.tryAcquire(40L, TimeUnit.SECONDS)) {
            Log.e(TAG, "ConnectAndReconnect Connect "+0+" Failed: " + Thread.currentThread().getId());
            failed = true;
        }

        //commAdaptor.detectDevice();
        //product.initializeDevice(commAdaptor);
        //product.readParameters(ParameterSpace.kNvmMemory0);
        ParameterSpace memory = ParameterSpace.kActiveMemory;
        ReadWriteMode mode = ReadWriteMode.RAM;
        CommunicationPort programmerPort = CommunicationPort.kLeft;

        AsyncResult asyncLeft = null;
/*
        asyncLeft = commAdaptor.beginDetectDevice();
        WaitUntilFinished(asyncLeft);
        Log.d(TAG, "beginDetectDevice: " + asyncLeft.isIsFinished());

        asyncLeft = product.beginInitializeDevice(commAdaptor);
        WaitUntilFinished(asyncLeft);
        Log.d(TAG, "beginInitializeDevice: " + asyncLeft.isIsFinished());

//        asyncLeft = product.beginConfigureDevice();
//        WaitUntilFinished(asyncLeft);
//        Log.d(TAG, "beginConfigureDevice: " + asyncLeft.isIsFinished());
        product.configureDevice();


*/




        commAdaptor.detectDevice();//Thread.sleep(2000);
        int[] keys = convertHexStringToIntArray(password, 96, 4);
        commAdaptor.unlockParameterAccess(keys[0], keys[1], keys[2], keys[3]);

        Log.v(TAG, " ;D ;D;D ;D;D ;D;D ;D");

        product.initializeDevice(commAdaptor);//Thread.sleep(2000);
//        product.configureDevice();//Thread.sleep(2000);


        int numberOfMemories = productDefinition.getNumberOfMemories();
        ParameterSpace[] paramSpaceValues = ParameterSpace.values();

        Log.d(TAG, "current memory name: " + product.getCurrentMemory().name() + ", value: " + product.getCurrentMemory().value() + ", numberOfMemories: " + numberOfMemories);


//        for (int i=0; i < numberOfMemories; i++) {
//            asyncLeft = product.beginReadParameters(paramSpaceValues[i]);
////            WaitUntilFinished(asyncLeft);
////            product.readParameters(paramSpaceValues[i]);
//        }

//        WaitUntilFinished(asyncLeft);

//        Log.d(TAG, "reads " + asyncLeft.isIsFinished());

        asyncLeft = product.beginReadParameters(ParameterSpace.kSystemActiveMemory);
        WaitUntilFinished(asyncLeft);
        Log.d(TAG, "kSystemActiveMemory: " + asyncLeft.isIsFinished());
        asyncLeft = product.beginReadParameters(ParameterSpace.kActiveMemory);
        WaitUntilFinished(asyncLeft);
        Log.d(TAG, "kActiveMemory: " + asyncLeft.isIsFinished());
        asyncLeft = product.beginReadParameters(ParameterSpace.kNvmMemory1);
        WaitUntilFinished(asyncLeft);
        Log.d(TAG, "kNvmMemory1: " + asyncLeft.isIsFinished());
        asyncLeft = product.beginReadParameters(ParameterSpace.kNvmMemory2);
        WaitUntilFinished(asyncLeft);
        Log.d(TAG, "kNvmMemory2: " + asyncLeft.isIsFinished());
        asyncLeft = product.beginReadParameters(ParameterSpace.kNvmMemory3);
        WaitUntilFinished(asyncLeft);
        Log.d(TAG, "kNvmMemory3: " + asyncLeft.isIsFinished());

        try
        {
//            getValue(FindParameter("X_EQ_ChannelGain_dB[7]", 0));
//            getValue(FindParameter("X_EQ_ChannelGain_dB[7]", 1));
//            getValue(FindParameter("X_EQ_ChannelGain_dB[7]", 2));
//            getValue(FindParameter("X_EQ_ChannelGain_dB[7]", 3));
//
//            write_param_file(productManager, ParameterSpace.kNvmMemory3, ReadWriteMode.NVM,
//                    CommunicationPort.kLeft, 28);

//            ParameterList params =  product.getMemories().getItem(0).getParameters();
//            Parameter wirelessEnable = params.getById("X_EQ_ChannelGain_dB[7]");
////            Log.d(TAG, "0 - wirelessEnable: " + wirelessEnable.isBooleanValue() + ", " + wirelessEnable.getType() + ", " + wirelessEnable.getValue());
//            wirelessEnable.setValue(17);
//            ParameterSpace p = ParameterSpace.kNvmMemory0;
//
//            product.beginWriteParameters();
//            Log.d(TAG, "wirelessEnable: " + wirelessEnable.isBooleanValue() + ", " + wirelessEnable.getType() + ", " + wirelessEnable.getValue());


            EnableWirelessSettings(product, deviceName, programmerPort);
//            write_param_file(productManager, "product", memory, mode, programmerPort);
//            ReadParametersAsync(programmerPort, memory, mode);
        }
        catch (Exception ex)
        {
            Log.d(TAG, "0-ConnectAndReconnect Failed => " + ex.toString());
            productManager.close();
        }

//


        if(failed)
            Log.d(TAG, "ConnectAndReconnect Failed ...");
    }
    public void ReadParametersAsync(CommunicationPort port, ParameterSpace memory, ReadWriteMode mode) throws ArkException, InterruptedException {
//        if (!_connectionmanager.StillThere(port))
//        {
//            throw new InvalidOperationException("Check device failed");
//        }
        ArrayList<ParameterSpace> steplist = new ArrayList<>();
        switch (mode)
        {
            case NVM:
                // Restore Current Memory from NVM"
                steplist.add(memory);
                steplist.add(ParameterSpace.kSystemNvmMemory);
                break;
            case RAM:
                // Read RAM
                steplist.add(ParameterSpace.kActiveMemory);
                steplist.add(ParameterSpace.kSystemActiveMemory);
                break;
            default:
                throw new RuntimeException();
        }

        ReadParametersBlocking(steplist);
    }
    /// <summary>
    /// Read parameters
    /// </summary>
    /// <param name="steplist"></param>
    /// <param name="progress"></param>
    /// <returns></returns>
    private void ReadParametersBlocking(List<ParameterSpace> steplist) throws ArkException, InterruptedException {
        for (int i = 0; i < steplist.size(); i++)
        {
            var step = steplist.get(i);
            var monitor = product.beginReadParameters(step);
            int lastreportedpr = 0;

            while (!monitor.isIsFinished())
            {
                // wait
                wait(50);
                var maxsteps = monitor.getProgressMaximum();
                var pr = monitor.getProgressValue();
                if (maxsteps > 0)
                {
                    if (lastreportedpr != pr)
                    {
                        var diff = pr - lastreportedpr;
                        lastreportedpr = pr;
                        int progress = (int)((((double)pr / maxsteps) * ((double)100 / steplist.size())) + ((double)i * 100 / steplist.size()));
                        Log.d(TAG, "progress: " + progress);
                    }
                }
            }
            monitor.getResult(); // will throw error if needed
        }
    }


    private void EnableWirelessSettings(Product product, String deviceName, CommunicationPort port) throws Exception {
        // The following helper function will find the wireless enable parameter and ensure
        // that it is enabled.  By default wireless functionality is disabled on the device.

        // Some sample code will be writing to the device or performing a configure which will
        // burn all parameters in every memory to the device.  When this happens we want to ensure
        // that the sample code does not inadvertently disable wireless functionality on the device.

//        ParameterList params = product.getMemories().getItem(2).getParameters();

//        Parameter wirelessEnable = params.getById("X_EQ_ChannelGain_dB[14]");
        ParameterList params =  product.getMemories().getItem(0).getParameters();
                //product.getSystemMemory().getParameters();
        Parameter wirelessEnable = params.getById("X_EQ_ChannelGain_dB[1]");
        Parameter wirelessEnable2 = params.getById("X_EQ_ChannelGain_dB[2]");
        Parameter wirelessEnable3 = params.getById("X_EQ_ChannelGain_dB[3]");
        Parameter wirelessEnable4 = params.getById("X_EQ_ChannelGain_dB[4]");
        Parameter wirelessEnable5 = params.getById("X_EQ_ChannelGain_dB[5]");
        Parameter wirelessEnable6 = params.getById("X_EQ_ChannelGain_dB[6]");
        Parameter wirelessEnable7 = params.getById("X_EQ_ChannelGain_dB[7]");
        Parameter wirelessEnable8 = params.getById("X_EQ_ChannelGain_dB[8]");
        Parameter wirelessEnable9 = params.getById("X_EQ_ChannelGain_dB[9]");
        Parameter wirelessEnable10 = params.getById("X_EQ_ChannelGain_dB[10]");
        Parameter wirelessEnable11 = params.getById("X_EQ_ChannelGain_dB[11]");
        Parameter wirelessEnable12 = params.getById("X_EQ_ChannelGain_dB[12]");
        Log.d(TAG, "wirelessEnable: " + wirelessEnable.getUnits() + ", " + wirelessEnable.getType() + ", " + wirelessEnable.getValue());
//        commAdaptor.lockParameterAccess();
        wirelessEnable.setValue(19);
        wirelessEnable2.setValue(19);
        wirelessEnable3.setValue(19);
//        wirelessEnable4.setValue(19);
//        wirelessEnable5.setValue(19);
//        wirelessEnable6.setValue(19);
//        wirelessEnable7.setValue(19);
//        wirelessEnable8.setValue(19);
//        wirelessEnable9.setValue(11);
//        wirelessEnable10.setValue(11);
//        wirelessEnable11.setValue(11);
//        wirelessEnable12.setValue(11);
        long startTime = System.currentTimeMillis();
        Log.e(TAG, "time startted");
        write_param_file(productManager, wirelessEnable, ParameterSpace.kActiveMemory,
                ReadWriteMode.RAM, CommunicationPort.kLeft, 15);
        long estimatedTime = System.currentTimeMillis() - startTime;
        Log.e(TAG, "time elapsed: " + estimatedTime + ", m: " + product.getCurrentMemory().name()+ ", " + wirelessEnable.getValue());

        //Parameter earParam = params.getById("X_FWK_Ear");
//        earParam.setValue( (port == CommunicationPort.kLeft) ? 0 : 1 );
//
//        String paddedName = Strings.padStart(deviceName,15,'\0');//padEnd(deviceName,15,'\0');
//
//        for(int i = 0; i < 5; i++) {
//            Parameter nameParam = params.getById("X_RF_DeviceName"+i);
//            nameParam.setValue(((((int) paddedName.charAt(i * 3)) << 16) & 0xFF0000) |
//                    ((((int) paddedName.charAt(i * 3 + 1)) << 8) & 0xFF00) |
//                    (((int) paddedName.charAt(i * 3 + 2)) & 0xFF));
        //}
    }
    public void write_param_file(ProductManager pm, Parameter parameter, ParameterSpace memory, ReadWriteMode mode,
                                       CommunicationPort programmerPort, int value) throws Exception {
        //var lib = product + ".library";

        //pm.Initialize(lib, memory, programmer: programmer);

//        SetValueFromFile(parameter, value+"");
//        product.setCurrentMemory(ParameterSpace.kNvmMemory1);
        //await pm.ConnectAsync(programmerPort);



        WriteParametersAsync(programmerPort, memory, mode);
    }

    private Parameter FindParameter(String name, int memory) throws ArkException {

        try (ParameterMemory mems = GetMemory(memory)) {
            Log.e(TAG, "OOOKKK ");
            return mems.getParameters().getById(name);
        }
        catch (ArkException e)
        {
            Log.e(TAG, "my error : " + e.getMessage());
            return null;
        }
    }
    private ParameterMemory GetMemory (int mem) throws ArkException {
//        Log.i(TAG, "all count memories: " + memories.getCount());
        return memories.getItem(mem);
    }

    private void getValue(Parameter param) throws ArkException {
        Log.d(TAG, param.getValue() + ", " + param.getType() + ", " + param.getDescription() );
    }

    public Parameter FindSystemParameter(String name) throws ArkException {
        return systemMemory.getParameters().getById(name);
    }

    /// <summary>
    /// Async Write operation
    /// </summary>
    /// <param name="param"></param>
    public void WriteParametersAsync(CommunicationPort port, ParameterSpace memory, ReadWriteMode mode) throws Exception {
//        if (!_connectionmanager.StillThere(port))
//        {
//            throw new RuntimeException("Check device failed");
//        }
        ArrayList<ParameterSpace> steplist = new ArrayList<>();
        switch (mode)
        {
            case NVM:
                // Restore Current Memory from NVM"
                steplist.add((ParameterSpace)memory);
                steplist.add(ParameterSpace.kSystemNvmMemory);
                break;
            case RAM:
                // Read RAM
                steplist.add(ParameterSpace.kActiveMemory);
                steplist.add(ParameterSpace.kSystemActiveMemory);
                break;
            case NVM_ALL:
                // Restore Current Memory from NVM"
                steplist.add(ParameterSpace.kNvmMemory0);
                steplist.add(ParameterSpace.kNvmMemory1);
                steplist.add(ParameterSpace.kNvmMemory2);
                steplist.add(ParameterSpace.kNvmMemory3);
                steplist.add(ParameterSpace.kNvmMemory4);
                steplist.add(ParameterSpace.kNvmMemory5);
                steplist.add(ParameterSpace.kNvmMemory6);
                steplist.add(ParameterSpace.kNvmMemory7);
                steplist.add(ParameterSpace.kSystemNvmMemory);
                break;
            default:
                throw new RuntimeException();
        }

//        AsyncResult monitor = null;
//        for (int i = 0; i < steplist.size(); i++)
//        {
//            ParameterSpace step = steplist.get(i);
//            monitor = product.beginWriteParameters(step);
//        }
//        WaitUntilFinished(monitor);
        WriteParametersBlocking(steplist);
    }

    /// <summary>
    /// Begin write params started flag for test purposes
    /// </summary>
    public boolean bwpstarted = false;
    /// <summary>
    /// Read parameters
    /// </summary>
    /// <param name="steplist"></param>
    /// <param name="progress"></param>
    /// <returns></returns>
    private void WriteParametersBlocking(List<ParameterSpace> steplist) throws Exception {
        for (int i = 0; i < steplist.size(); i++)
        {
            ParameterSpace step = steplist.get(i);
            AsyncResult monitor = product.beginWriteParameters(step);
            bwpstarted = true;
            int lastreportedpr = 0;

            Log.d(TAG, "first");
//            WaitUntilFinished(monitor);

            while (!monitor.isIsFinished())
            {
                // wait
//                Thread.sleep(500);
                int maxsteps = monitor.getProgressMaximum();
                int pr = monitor.getProgressValue();
                if (maxsteps > 0)
                {
                    if (lastreportedpr != pr)
                    {
                        var diff = pr - lastreportedpr;
                        lastreportedpr = pr;
                        int progress = (int)((((double)pr / maxsteps) * ((double)100 / steplist.size())) + ((double)i * 100 / steplist.size()));
                        Log.d(TAG, "progress: " + progress);
                    }
                }
            }
            bwpstarted = false;
            monitor.getResult(); // will throw error if needed
        }
    }

    public void SetValueFromFile(Parameter p, String s)
    {
        try
        {
            switch (p.getType())
            {
                case kBoolean:
                    p.setBooleanValue(Boolean.parseBoolean(s));
                    break;
                case kByte:
                case kInteger:
                case kIndexedList:
                case kIndexedTextList:
                    p.setValue(Integer.parseInt(s));
                    break;
                case kDouble:
                    double value = Double.parseDouble(s);
                    double roundedValue = Math.round(value * 10000.0) / 10000.0;
                    p.setDoubleValue(roundedValue);
                    break;
                case kUnknownType:
                    Log.d(TAG, "SetValueFromFile ParameterType.kUnknownType Unknown");
                    break;
            }
        }
        catch (ArkException e) {
            throw new RuntimeException("My Unexpected Parameter file value " + e);
        }
    }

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
                                    deviceAddress = DeviceID.getString("DeviceID");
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


    private void requestPermissions(String bluetoothScan, int requestCode) {
        if (ContextCompat.checkSelfPermission(getApplicationContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.BLUETOOTH_ADMIN,
                    BLUETOOTH

            }, 0);
        }
    }


    private void initialActionNvaigationBar() {
//        replaceFragment(new DevicesFragment());
//        replaceFragment(new MenuFragment());
/*
        binding.bottomNavigationView.setOnItemSelectedListener(item -> {

            switch (item.getItemId()){
                case R.id.homeScreen:
                    replaceFragment(new HomeFragment());
                    break;
                case R.id.devicesScreen:

//                    Fragment devices = new DevicesFragment();

//                    replaceFragment(devices);
                    NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment);
                    navController.navigate(R.id.devicesFragment);

                    break;
                case R.id.supportScreen:
                    replaceFragment(new SupportFragment());
                    break;
                case R.id.menuScreen:
                    replaceFragment(new MenuFragment());
                    break;
            }

            return true;
        });*/
    }
    private void replaceFragment(Fragment fragment){
//        FragmentManager fragmentManager = getSupportFragmentManager();
//        FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();
//        fragmentTransaction.setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out);
//        fragmentTransaction.replace(R.id.frame_layout, fragment);
//        fragmentTransaction.commit();
    }
}



