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

    private ListView ha_listView;
    private HA_ListAdapter ha_adapter;
    private ArrayList<HA_ItemModel> ha_itemList = new ArrayList<>();
    private View footerView;
    Sweetalert pDialog;
    protected boolean readyPermissions = false;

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

        });

        ha_listView.setAdapter(ha_adapter);

        if (!DeviceManager.getInstance().getModels().isEmpty())
        {
            isAvailableDevice = true;
            availableDevice();
        }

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
                .setTitleText("Searching for hearing aids…");
        pDialog.show();
        pDialog.setCancelable(false);

        // Two-phase first-pair flow. Phase 1: connectToFirstHearingAids
        // (OS bond + SDK adaptor setup, ends in PARTIAL_SUCCESS or CONNECTED).
        // Phase 2: wait until BOTH aids' battery + volume + memory + connected
        // signals are populated. Without phase 2 the dialog dismissed at
        // PARTIAL_SUCCESS and the user could enter HomeFragment with one side
        // still mid-handshake. Timeout 180 s so the slowest peer (~2 min in
        // observed cases) still resolves cleanly.
        final long startTs = System.currentTimeMillis();

        DeviceManager.getInstance().connectToFirstHearingAids(requireActivity())
                .thenAccept(result -> requireActivity().runOnUiThread(() -> {
                    if (result == DeviceManager.ConnectionStatus.NOT_CONNECTED) {
                        long ms = System.currentTimeMillis() - startTs;
                        Log.w(TAG, "first-pair phase-1 NOT_CONNECTED after " + ms + "ms");
                        pDialog.dismissWithAnimation();
                        Toast.makeText(getContext(),
                                "No hearing aids found. Make sure both are paired in Android Settings and powered on.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    long phase1Ms = System.currentTimeMillis() - startTs;
                    Log.i(TAG, "first-pair phase-1 done in " + phase1Ms + "ms (result=" + result + "), awaiting full readiness");

                    pDialog.setTitleText("Initializing both hearing aids…");

                    java.util.ArrayList<HA_ItemModel> items = DeviceManager.getInstance().getItems();
                    if (items.isEmpty()) {
                        pDialog.dismissWithAnimation();
                        Toast.makeText(getContext(),
                                "Pair flow reported connected but no item was saved. Try again.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    final HA_ItemModel item = items.get(items.size() - 1);

                    DeviceManager.getInstance().awaitItemFullyReady(item, 180_000L,
                            new DeviceManager.ReadyCallback() {
                                @Override
                                public void onReady() {
                                    requireActivity().runOnUiThread(() -> {
                                        long total = System.currentTimeMillis() - startTs;
                                        Log.i(TAG, "first-pair READY total=" + total + "ms (phase-1=" + phase1Ms + "ms phase-2=" + (total - phase1Ms) + "ms)");
                                        if (pDialog != null) pDialog.dismissWithAnimation();
                                        ha_adapter.notifyDataSetChanged();
                                    });
                                }

                                @Override
                                public void onTimeout(String missing) {
                                    requireActivity().runOnUiThread(() -> {
                                        long total = System.currentTimeMillis() - startTs;
                                        Log.w(TAG, "first-pair TIMEOUT after " + total + "ms - missing: " + missing);
                                        if (pDialog != null) pDialog.dismissWithAnimation();
                                        // Strict policy: mark the item not-connected so the
                                        // user can't tap into a half-broken state. They can
                                        // retry from the same screen.
                                        item.setConnected(false);
                                        ha_adapter.notifyDataSetChanged();
                                        Toast.makeText(getContext(),
                                                "Couldn't fully initialize both hearing aids in time. Please check both are on and try again.",
                                                Toast.LENGTH_LONG).show();
                                    });
                                }
                            });
                }));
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




}