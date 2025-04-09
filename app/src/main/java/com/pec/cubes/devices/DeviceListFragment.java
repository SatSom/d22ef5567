package com.pec.cubes.devices;

import static com.pec.cubes.HA.Configuration.loadArray;
import static com.pec.cubes.HA.Configuration.saveArray;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.graphics.Color;
import android.os.Bundle;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.TextView;

import com.clj.fastble.BleManager;
import com.clj.fastble.callback.BleGattCallback;
import com.clj.fastble.callback.BleReadCallback;
import com.clj.fastble.callback.BleScanCallback;
import com.clj.fastble.data.BleDevice;
import com.clj.fastble.exception.BleException;
import com.clj.fastble.scan.BleScanRuleConfig;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.kongzue.dialogx.dialogs.PopTip;
import com.kongzue.dialogx.dialogs.TipDialog;
import com.kongzue.dialogx.dialogs.WaitDialog;
import com.pec.cubes.HA.Configuration;
import com.pec.cubes.HA.ConnectionManager;
import com.pec.cubes.HA.DeviceManager;
import com.pec.cubes.Interfaces.ConnectionDeviceCallback;
import com.pec.cubes.R;
import com.pec.cubes.Utils.BasePermissionFragment;

import org.aviran.cookiebar2.CookieBar;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import taimoor.sultani.sweetalert2.Sweetalert;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link DeviceListFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
@SuppressLint("MissingPermission")

public class DeviceListFragment extends Fragment {

    ShimmerFrameLayout shimmerTitle;
    private final String TAG = DeviceListFragment.class.getName();
    ConstraintLayout searchBtn;
    CircularProgressIndicator circularProgressIndicator;
    TextView availableDevices_search_tv;
    ConstraintLayout rootSearchLayout;
    boolean isAvailableDevice = false;

    private ListView ha_listView;
    private HA_ListAdapter ha_adapter;
    private List<HA_ItemModel> ha_itemList;
    private View footerView;
    Sweetalert pDialog;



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
        rootSearchLayout = searchBtn.findViewById(R.id.back_root_search);

        searchBtn.setOnClickListener(view -> startSearch());

        shimmerTitle = requireActivity().findViewById(R.id.shimmerImageTitle);

        ha_listView = rootView.findViewById(R.id.ha_listView);
        ha_itemList = new ArrayList<>();

        ha_adapter = new HA_ListAdapter(getContext(), ha_itemList);
        ha_listView.setAdapter(ha_adapter);

        footerView = getLayoutInflater().inflate(R.layout.button_add_ha, ha_listView, false);
        ha_listView.addFooterView(footerView);
        footerView.setVisibility(View.GONE);
        footerView.setOnClickListener(view -> search());

//        firstTimeInitialize();
        return rootView;
    }

    private void startSearch() {

        CookieBar.build(requireActivity())           // Provide activity, using this@MainActivity / getActivity() or otherwise
                .setTitle("TITLE")         // String resources are also supported
                .setMessage("MESSAGE")     // i.e. R.string.message
                .show();                    // Cookies are displayed at the top by default
//        if (isAvailableDevice) return;
//        DeviceManager.ConnectionStatus status =
//                DeviceManager.getInstance().connectToHearingAids(requireActivity());
//
//        resultConnectionMessage(status);
//
        circularProgressIndicator.setVisibility(View.VISIBLE);
        searchBtn.setEnabled(false);

        Log.d(TAG, "ooohhooo");
    }

    private void search() {
        DeviceManager.getInstance().newScan(requireActivity());
    }

    private void firstTimeInitialize()
    {
        if (!DeviceManager.getInstance().getDevices(requireActivity()).isEmpty())
            switchAvailableDeviceButton();

//---------------------------------------------------------------------------------------------
//        pDialog_addDevice = new Sweetalert(requireActivity(), Sweetalert.PROGRESS_TYPE)
//                .setTitleText("Scanning");
//        pDialog_addDevice.show();
//        pDialog_addDevice.setCancelable(false);

//        TipDialog.show("Success!", WaitDialog.TYPE.SUCCESS);
    }

    private void switchAvailableDeviceButton()
    {
        if (isAvailableDevice) return;
        isAvailableDevice = true;
        circularProgressIndicator.setVisibility(View.GONE);
        searchBtn.setEnabled(false);
        ObjectAnimator
                .ofFloat(availableDevices_search_tv, "alpha", 0f, 1f)
                .setDuration(500).start(); availableDevices_search_tv.setText(" My Hearing Aids");
        rootSearchLayout.getBackground().setTint(Color.TRANSPARENT);
        int initialPadding = rootSearchLayout.getPaddingStart();
        ValueAnimator animator = ValueAnimator.ofInt(initialPadding, 0);
        animator.setDuration(500);
        animator.addUpdateListener(animation -> {
            int currentPadding = (int) animation.getAnimatedValue();
            rootSearchLayout.setPadding(currentPadding, rootSearchLayout.getPaddingTop(), currentPadding, rootSearchLayout.getPaddingBottom());
        });
        animator.start();
        add_HA_LIST(1);
    }

    private void add_HA_LIST(int i)
    {
        ha_adapter.notifyDataSetChanged();
        for (int k = 0; k < i; k++)
            ha_itemList.add(new HA_ItemModel());
    }

    private void resultConnectionMessage(DeviceManager.ConnectionStatus status)
    {
        switch (status)
        {
            case NOT_CONNECTED:
                new Sweetalert(requireActivity(), Sweetalert.ERROR_TYPE)
                        .setTitleText("Oops...")
                        .setContentText("Not found any hearingAids!\uD83D\uDE13")
                        .show();
                break;
            case CONNECTED:
                new Sweetalert(requireActivity(), Sweetalert.SUCCESS_TYPE)
                        .setTitleText("Good job!")
                        .setContentText("I found pair hearingAids!\uD83D\uDE00")
                        .show();
                break;
            case PARTIAL_FAILURE:
                new Sweetalert(requireActivity(), Sweetalert.WARNING_TYPE)
                        .setTitleText("One HA!")
                        .setContentText("You would tow pair hearingAids together!\uD83E\uDDD0")
                        .show();
                break;
            case PARTIAL_SUCCESS:
                new Sweetalert(requireActivity())
                        .setTitleText("I found only one hearingAid!\uD83D\uDE42")
                        .show();
                break;
        }

        if (!status.equals(DeviceManager.ConnectionStatus.NOT_CONNECTED))
            add_HA_LIST(1);
    }
    enum Side {
        left,
        right
    }
}