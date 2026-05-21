package com.pec.cubes.devices;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.graphics.Color;
import android.os.Bundle;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.NavHostFragment;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.pec.cubes.HA.Device;
import com.pec.cubes.HA.DeviceManager;
import com.pec.cubes.HA.HA_Model;
import com.pec.cubes.Interfaces.ConnectionDeviceCallback;
import com.pec.cubes.R;

import org.aviran.cookiebar2.CookieBar;

import java.util.ArrayList;

import taimoor.sultani.sweetalert2.Sweetalert;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link DeviceListFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
@SuppressLint("MissingPermission")

public class DeviceListFragment extends Fragment {

    ShimmerFrameLayout shimmerTitle;
    BottomNavigationView bottomNavigationView;
    private final String TAG = DeviceListFragment.class.getName();
    ConstraintLayout searchBtn;
    CircularProgressIndicator circularProgressIndicator;
    TextView availableDevices_search_tv;
    boolean isAvailableDevice = false;
//    private String targetMacAddress = "60:C0:BF:AF:17:79"; // مک آدرس دستگاه خود را اینجا وارد کنید

    private ListView ha_listView;
    private HA_ListAdapter ha_adapter;
    private ArrayList<HA_ItemModel> ha_itemList = new ArrayList<>();
//    private ArrayList<HA_Model> ha_modelList = new ArrayList<>();
    private View footerView;
    Sweetalert pDialog;
    protected boolean readyPermissions = false;
    long startTime;

    private boolean isConnectionInProgress = false;


    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    public DeviceListFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment DeviceListFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static DeviceListFragment newInstance(String param1, String param2) {
        DeviceListFragment fragment = new DeviceListFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
            mParam2 = getArguments().getString(ARG_PARAM2);
        }
        Sweetalert.DARK_STYLE = true;
    }


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View rootView = inflater.inflate(R.layout.fragment_device_list, container, false);

        searchBtn = rootView.findViewById(R.id.btnSearch);
        circularProgressIndicator = searchBtn.findViewById(R.id.progressSearch);
        availableDevices_search_tv = searchBtn.findViewById(R.id.deviceSearch_txt);

        searchBtn.setOnClickListener(view -> startSearch());

        shimmerTitle = requireActivity().findViewById(R.id.shimmerImageTitle);
        bottomNavigationView = requireActivity().findViewById(R.id.bottomNavigationView);



        ha_listView = rootView.findViewById(R.id.ha_listView);

//        footerView = getLayoutInflater().inflate(R.layout.button_footer, ha_listView, false);
        footerView = inflater.inflate(R.layout.button_footer, null, false);
        MaterialButton addHABtn = footerView.findViewById(R.id.addHABtn);
        ha_listView.addFooterView(footerView);
        footerView.setVisibility(View.GONE);
        addHABtn.setOnClickListener(view -> startSearch2());

//        ha_modelList = DeviceManager.getInstance().getModels(getContext());
        ha_itemList = DeviceManager.getInstance().getItems();

        ha_adapter = new HA_ListAdapter(requireContext(), ha_itemList, getViewLifecycleOwner());
        ha_adapter.setOnItemClickListener(new HA_ListAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(HA_ItemModel item, int position) {

                Log.d(TAG, "postion: " + position);

                if (DeviceManager.getInstance().getModels().isEmpty())
                    return;

                // Mark this item as active BEFORE navigating. SharedViewModel
                // .bindToDevices snapshots DeviceManager.*Live() the first time
                // a child fragment opens, and is alreadyBound-guarded - if
                // idConnection is still -1 at that moment, the snapshot is
                // DEFAULT_CONNECTED / DEFAULT_VOLUME (static fallbacks) and
                // the UI is dashed + sliders grayed forever. softConnect's
                // own path sets idConnection inside its lambda, but the
                // "item.isConnected() -> immediate navigate" branch (taken
                // right after a fresh pair where createModelAndItem set
                // item.setConnected(true) but never touched idConnection)
                // skipped it.
                DeviceManager.getInstance().setIdConnection(item.getId());

                // Re-entrant tap while a softConnect is in flight: bail with a
                // toast BEFORE creating pDialog. The previous order created the
                // dialog, showed it, then early-returned, stranding "Connecting..."
                // on screen with no path to dismissal until the in-flight future
                // resolved. Keep pDialog ownership inside this handler only.
                if (isConnectionInProgress) {
                    requireActivity().runOnUiThread(() ->
                            Toast.makeText(getContext(), "Connecting, please wait....", Toast.LENGTH_SHORT).show());
                    return;
                }

                // Stage 5b: if either side's Device LiveData already reports
                // connected (warm-init's kConnected event fired during splash),
                // navigate IMMEDIATELY - no Connecting dialog, no softConnect
                // wait for onDeepSuccess. HomeFragment binds to the live
                // LiveData (idConnection was set above), so as the SDK's
                // post-connect reads finish, the volume/battery/memory
                // values populate in place. The other side, if still
                // connecting, will paint itself when its kConnected arrives
                // (HomeFragment's left/right toast logic doesn't fire while
                // ANY side is up). Drops warm tap from ~7-9 s to ~instant
                // once at least one side is up.
                boolean leftLive  = Boolean.TRUE.equals(
                        item.getLeftDevice().getConnectionStatus().getValue());
                boolean rightLive = Boolean.TRUE.equals(
                        item.getRightDevice().getConnectionStatus().getValue());

                if (item.isConnected() || leftLive || rightLive) {
                    item.setConnected(true);
                    requireActivity().runOnUiThread(() -> {
                        disconnectAllExcept(item);
                        NavController navController = NavHostFragment.findNavController(DeviceListFragment.this);

                        if (navController.getCurrentDestination() != null &&
                                navController.getCurrentDestination().getId() == R.id.deviceListFragment) {

                            Bundle bundle = new Bundle();
                            bundle.putInt("itemId", item.getId());
                            navController.navigate(R.id.action_deviceListFragment_to_homeFragment, bundle);
                        }
                    });

                } else {
                    // Cold tap: nothing connected yet. Show the dialog and run
                    // softConnect; navigate when onDeepSuccess fires (real
                    // values populated, no dashes).
                    pDialog = new Sweetalert(requireActivity(), Sweetalert.PROGRESS_TYPE)
                            .setTitleText("Connecting....");
                    pDialog.show();
                    pDialog.setCancelable(false);

                    isConnectionInProgress = true;
                    disconnectAllExcept(item);

                    DeviceManager.getInstance().softConnect(requireActivity(), item)
                            .thenAccept(result -> {
                                if (result == DeviceManager.ConnectionStatus.NOT_CONNECTED) {

                                    isConnectionInProgress = false;
                                    requireActivity().runOnUiThread(() -> {
                                        pDialog.dismissWithAnimation();
                                        Toast.makeText(getContext(), "Try again", Toast.LENGTH_SHORT).show();
                                    });
                                }
                                else {
                                    item.setConnected(true);
                                    isConnectionInProgress = false;

                                    requireActivity().runOnUiThread(() -> {
                                        pDialog.dismissWithAnimation();
                                        ha_adapter.notifyDataSetChanged();
//                                        Toast.makeText(getContext(), "اتصال موفق. رفتن به صفحه بعد...", Toast.LENGTH_SHORT).show();

                                        NavController navController = NavHostFragment.findNavController(DeviceListFragment.this);
                                        if (navController.getCurrentDestination() != null &&
                                                navController.getCurrentDestination().getId() == R.id.deviceListFragment) {

                                            Bundle bundle = new Bundle();
                                            bundle.putInt("itemId", item.getId());
                                            navController.navigate(R.id.action_deviceListFragment_to_homeFragment, bundle);
                                        }
                                    });

//                                    NavController navController = Navigation.findNavController(rootView);
//                                    navController.navigate(R.id.action_deviceListFragment_to_homeFragment);
                                }
                            });
                }

            }

            /*@Override
            public void onSerialButtonClick(HA_ItemModel item, int position) {
                // منطق نمایش سریال می‌تواند اینجا باشد
                boolean currentVisibility = item.isSerialVisible();
                item.setSerialVisible(!currentVisibility);  // تغییر وضعیت نمایش
                ha_adapter.notifyDataSetChanged();          // به‌روزرسانی ویو
            }

            @Override
            public void onRequestDisconnectOthers(HA_ItemModel currentItem) {
                for (HA_ItemModel item : ha_itemList) {
                    if (!item.equals(currentItem)) {
                        if (item.isLeftConnected()) {
                            deviceManager.disconnect(item.getLeftDevice());
                            item.setLeftConnected(false);
                        }
                        if (item.isRightConnected()) {
                            deviceManager.disconnect(item.getRightDevice());
                            item.setRightConnected(false);
                        }
                    }
                }
                ha_adapter.notifyDataSetChanged();
            }*/

        });

        ha_listView.setAdapter(ha_adapter);

        if (!DeviceManager.getInstance().getModels().isEmpty())
        {
            isAvailableDevice = true;
            availableDevice();
        }

        // I think this is error: ;D ;D
//        ConnectionManager.getInstance().initialize(requireActivity());

        // Show searching dialog
        /*DpDialog = new Sweetalert(requireActivity(), Sweetalert.PROGRESS_TYPE)
                .setTitleText("Searching for Hearing Aids")
                .setContentText("Please be patient and Don't exit app!");
        pDialog.show();
        pDialog.setCancelable(false);

        startTime = System.currentTimeMillis();

        evice nd = new Device(targetMacAddress, Device.Side.CENTRAL_LEFT, "");
        nd.setConnectionListener(new ConnectionDeviceCallback() {
            @Override
            public void onSuccess() {
                requireActivity().runOnUiThread(() -> {
                    Log.v(TAG, "first peer find: " + nd.getBinauralPeerAddress());
                    Toast.makeText(getContext(), "Connected to first device \n and try to another!", Toast.LENGTH_LONG).show();
                    try2ConnectPeer(targetMacAddress, nd.getBinauralPeerAddress(), Device.Side.PERIPHERAL_RIGHT);
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                requireActivity().runOnUiThread(() -> {
                    pDialog.dismissWithAnimation();
                    Toast.makeText(getContext(), errorMessage, Toast.LENGTH_LONG).show();
                });
            }
        });*/

        return rootView;
    }

    private void disconnectAllExcept(HA_ItemModel keepItem) {
        for (HA_ItemModel item : DeviceManager.getInstance().getItems()) {
            if (item != keepItem && item.isConnected()) {
                DeviceManager.getInstance().disconnectAllExcept(keepItem.getId());
                item.setConnected(false);
            }
        }
        ha_adapter.notifyDataSetChanged();
    }


    private void try2ConnectPeer(String mainAddress, String peerAddress, DeviceData.Side peerSide)
    {
        // Show searching dialog
        pDialog.setTitleText("Searching for Peer Hearing Aid");

        Device nd = new Device(new DeviceData(mainAddress, peerAddress, peerSide, ""));
        nd.setConnectionListener(new ConnectionDeviceCallback() {
            @Override
            public void onSuccess() {
                requireActivity().runOnUiThread(() -> {
                    pDialog.dismissWithAnimation();
                    Log.v(TAG, "second peer find: " + nd.getDeviceData().getPeerAddress());
                    Toast.makeText(getContext(), "The search is completed.", Toast.LENGTH_SHORT).show();
                    long estimatedTime = System.currentTimeMillis() - startTime;
                    Log.e(TAG, "time elapsed: " + estimatedTime);
                });
            }

            @Override
            public void onDeepSuccess() {

            }

            @Override
            public void onFailure(String errorMessage) {
                requireActivity().runOnUiThread(() -> {
                    pDialog.dismissWithAnimation();
                    Toast.makeText(getContext(), errorMessage, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void startSearch() {
        for (int i = 0; i < bottomNavigationView.getMenu().size(); i++)
            bottomNavigationView.getMenu().getItem(i).setEnabled(false);

        CookieBar.build(requireActivity())           // Provide activity, using this@MainActivity / getActivity() or otherwise
                .setTitle("Start")         // String resources are also supported
                .setMessage("The bottom navigation is disabled")     // i.e. R.string.message
                .show();                    // Cookies are displayed at the top by default

        if (isAvailableDevice) return;

        circularProgressIndicator.setVisibility(View.VISIBLE);
        searchBtn.setEnabled(false);
//        DeviceManager.ConnectionStatus status =
//                DeviceManager.getInstance().connectToHearingAids(requireActivity()).join();
//        resultConnectionMessage(status);

        // Show searching dialog
//        pDialog = new Sweetalert(requireActivity(), Sweetalert.PROGRESS_TYPE)
//                .setTitleText("Searching for Hearing Aids")
//                .setContentText("Please be patient as it may take some time....");
//        pDialog.show();
//        pDialog.setCancelable(false);

        // Start the search process
//        DeviceManager.getInstance().connectToHearingAids(requireActivity())
//                .thenAccept(status -> {
//                    requireActivity().runOnUiThread(() -> {
////                        pDialog.dismissWithAnimation();
//                        resultConnectionMessage(status);
//                    });
//                });
        DeviceManager.getInstance().connectToFirstHearingAids(requireActivity())
                .thenAccept(result -> {
//                    String m = result.second;

                    requireActivity().runOnUiThread(() -> {
//            pDialog.dismissWithAnimation();
                        Log.d("ConnectionInfo", "Connected to: ");
                        resultConnectionMessage(result, "");
                    });
                });
    }

    private void startSearch2() {

        pDialog = new Sweetalert(requireActivity(), Sweetalert.PROGRESS_TYPE)
                .setTitleText("Searching...");
        pDialog.show();
        pDialog.setCancelable(false);

        DeviceManager.getInstance().connectToFirstHearingAids(requireActivity())
                .thenAccept(result -> {

                    requireActivity().runOnUiThread(() -> {
                        pDialog.dismissWithAnimation();

                        ha_adapter.notifyDataSetChanged();
                    });
                });
    }

    private void search() {
        pDialog = new Sweetalert(requireActivity(), Sweetalert.PROGRESS_TYPE)
                .setTitleText("Scanning");
        pDialog.show();
        pDialog.setCancelable(false);

        DeviceManager.getInstance().newScan(requireActivity())
                .thenAccept(status -> {
                    requireActivity().runOnUiThread(() -> {
                        pDialog.dismissWithAnimation();
                        resultConnectionMessage(status, "");
                    });
                });
    }

    private void switchAvailableDeviceButton()
    {
        CookieBar.build(requireActivity())           // Provide activity, using this@MainActivity / getActivity() or otherwise
                .setTitle("Start")         // String resources are also supported
                .setMessage("The bottom navigation is enabled")     // i.e. R.string.message
                .show();
        for (int i = 0; i < bottomNavigationView.getMenu().size(); i++)
            bottomNavigationView.getMenu().getItem(i).setEnabled(true);

        bottomNavigationView.setOnTouchListener(null);  // لمس‌ها آزاد می‌شن

        if (isAvailableDevice) return;
        availableDevice();
    }

    private void availableDevice()
    {
        isAvailableDevice = true;
        circularProgressIndicator.setVisibility(View.GONE);
        searchBtn.setEnabled(false);
        ObjectAnimator
                .ofFloat(availableDevices_search_tv, "alpha", 0f, 1f)
                .setDuration(500).start(); availableDevices_search_tv.setText(" My Hearing Aids");
        searchBtn.getBackground().setTint(Color.TRANSPARENT);
        int initialPadding = searchBtn.getPaddingStart();
        ValueAnimator animator = ValueAnimator.ofInt(initialPadding, 0);
        animator.setDuration(500);
        animator.addUpdateListener(animation -> {
            int currentPadding = (int) animation.getAnimatedValue();
            searchBtn.setPadding(currentPadding, searchBtn.getPaddingTop(),
                    currentPadding, searchBtn.getPaddingBottom());
        });
        animator.start();

        // Make footer visible
        footerView.setVisibility(View.VISIBLE);
        Log.d("FOOTER", "Footer count: " + ha_listView.getFooterViewsCount());

    }

    // متد کمکی برای بررسی وجود دستگاه فعال
    private boolean isActiveDeviceExists() {
        for (HA_ItemModel item : ha_itemList) {
            if (item.isActive()) {
                return true;
            }
        }
        return false;
    }

    /*private void connectOnlyThisDevice(HA_ItemModel selectedItem, int position) {
        // نمایش دیالوگ در حال اتصال
        pDialog = new Sweetalert(requireActivity(), Sweetalert.PROGRESS_TYPE)
                .setTitleText("در حال اتصال")
                .setContentText("لطفاً صبر کنید...");
        pDialog.show();
        pDialog.setCancelable(false);

        // قطع کردن همه دستگاه‌ها
        ConnectionManager.getInstance().disconnect();

        // تنظیم وضعیت فعال برای آیتم انتخاب شده و غیرفعال کردن بقیه
        for (HA_ItemModel item : ha_itemList) {
            item.setActive(false);
            item.setConnected(false);
            item.setLeftConnected(false);
            item.setRightConnected(false);
        }

        selectedItem.setActive(true);

        // اتصال به دستگاه انتخاب شده
        Device device = selectedItem.getDevice();
        if (device != null) {
            // تلاش برای اتصال به دستگاه چپ
            if (device.getAddress() != null && !device.getAddress().isEmpty()) {
                ConnectionManager.getInstance().toConnect(device.getAddress())
                        .thenAccept(isLeftConnected -> {
                            selectedItem.setLeftConnected(isLeftConnected);

                            // تلاش برای اتصال به دستگاه راست
                            if (device.getPairedAddress() != null && !device.getPairedAddress().isEmpty()) {
                                ConnectionManager.getInstance().toConnect(device.getPairedAddress())
                                        .thenAccept(isRightConnected -> {
                                            selectedItem.setRightConnected(isRightConnected);

                                            // تعیین وضعیت کلی اتصال
                                            DeviceManager.ConnectionStatus status;
                                            if (isLeftConnected && isRightConnected) {
                                                status = DeviceManager.ConnectionStatus.CONNECTED;
                                                selectedItem.setConnected(true);
                                            } else if (isLeftConnected || isRightConnected) {
                                                status = DeviceManager.ConnectionStatus.PARTIAL_SUCCESS;
                                                selectedItem.setConnected(true);
                                            } else {
                                                status = DeviceManager.ConnectionStatus.NOT_CONNECTED;
                                                selectedItem.setConnected(false);
                                            }

                                            // بروزرسانی UI در thread اصلی
                                            requireActivity().runOnUiThread(() -> {
                                                pDialog.dismissWithAnimation();
                                                ha_adapter.notifyDataSetChanged();
                                                resultConnectionMessage(status);
                                            });
                                        });
                            } else {
                                // فقط دستگاه چپ داریم
                                DeviceManager.ConnectionStatus status = isLeftConnected ?
                                        DeviceManager.ConnectionStatus.PARTIAL_SUCCESS :
                                        DeviceManager.ConnectionStatus.NOT_CONNECTED;

                                selectedItem.setConnected(isLeftConnected);

                                requireActivity().runOnUiThread(() -> {
                                    pDialog.dismissWithAnimation();
                                    ha_adapter.notifyDataSetChanged();
                                    resultConnectionMessage(status);
                                });
                            }
                        });
            } else {
                // هیچ آدرس MAC معتبری وجود ندارد
                requireActivity().runOnUiThread(() -> {
                    pDialog.dismissWithAnimation();
                    ha_adapter.notifyDataSetChanged();
                    resultConnectionMessage(DeviceManager.ConnectionStatus.NOT_CONNECTED);
                });
            }
        } else {
            // دستگاه نامعتبر است
            requireActivity().runOnUiThread(() -> {
                pDialog.dismissWithAnimation();
                ha_adapter.notifyDataSetChanged();
                resultConnectionMessage(DeviceManager.ConnectionStatus.NOT_CONNECTED);
            });
        }
    }*/

    private void resultConnectionMessage(DeviceManager.ConnectionStatus status, String message)
    {
        Log.v(TAG, "result status: " + status + ", msg: " + message);
        switch (status) {
            case NOT_CONNECTED:
                new Sweetalert(requireActivity(), Sweetalert.ERROR_TYPE)
                        .setTitleText("Oops...")
                        .setContentText(message + "Not found or cannot to connect 😓")
                        .show();
                circularProgressIndicator.setVisibility(View.GONE);
                searchBtn.setEnabled(true);
                break;

            case CONNECTED:
                /*new Sweetalert(requireActivity(), Sweetalert.SUCCESS_TYPE)
                        .setTitleText("Good job!")
                        .setContentText("I found pair hearing aids! 😀")
                        .show();*/
//                updateDevicesList();
                switchAvailableDeviceButton();
                break;

            case PARTIAL_FAILURE:
//                new Sweetalert(requireActivity(), Sweetalert.WARNING_TYPE)
//                        .setTitleText("One HA!")
//                        .setContentText("You would need two paired hearing aids together! 🧐")
//                        .show();
                Toast.makeText(getContext(), "One HA! \n You would need two paired hearing aids together! 🧐", Toast.LENGTH_LONG).show();
//                updateDevicesList();
                switchAvailableDeviceButton();
                break;

            case PARTIAL_SUCCESS:
//                new Sweetalert(requireActivity())
//                        .setTitleText("I found only one hearing aid! 🙂")
//                        .show();
                Toast.makeText(getContext(), "One HA! \n You would need two hearing aids together! 🧐", Toast.LENGTH_LONG).show();

//                updateDevicesList();
                switchAvailableDeviceButton();
                break;
        }
//        if (!status.equals(DeviceManager.ConnectionStatus.NOT_CONNECTED))
//            add_HA_LIST(1);
    }


//    @Override
//    public void onResume() {
//        super.onResume();
//        registerDeviceUpdates();
//    }
//
//    @Override
//    public void onPause() {
//        super.onPause();
//        unregisterDeviceUpdates();
//    }
//
//    private void registerDeviceUpdates() {
//        // ثبت برای به‌روزرسانی‌های دستگاه‌ها
//        DeviceManager.getInstance().registerDeviceUpdateListener(() -> {
//            if (getActivity() != null) {
//                getActivity().runOnUiThread(() -> {
////                    updateDevicesList();
//                    ha_adapter.notifyDataSetChanged();
//                });
//            }
//        });
//    }
//
//    private void unregisterDeviceUpdates() {
//        DeviceManager.getInstance().unregisterDeviceUpdateListener();
//    }


}