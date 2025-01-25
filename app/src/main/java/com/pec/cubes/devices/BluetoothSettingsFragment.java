package com.pec.cubes.devices;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager.widget.ViewPager;
import androidx.viewpager2.widget.ViewPager2;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Adapter;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.pec.cubes.R;
import com.pec.cubes.databinding.FragmentBluetoothSettingsBinding;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link BluetoothSettingsFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class BluetoothSettingsFragment extends Fragment {

    FragmentBluetoothSettingsBinding binding;
    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    public BluetoothSettingsFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment BluetoothSettingsFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static BluetoothSettingsFragment newInstance(String param1, String param2) {
        BluetoothSettingsFragment fragment = new BluetoothSettingsFragment();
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
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

//        binding = FragmentBluetoothSettingsBinding.inflate(inflater, container, false);
        View rootView = inflater.inflate(R.layout.fragment_bluetooth_settings, container, false);

        TabLayout tabLayout = rootView.findViewById(R.id.tab_layout);
        ViewPager2 viewPager = rootView.findViewById(R.id.viewpager);

        viewPager.setAdapter(new ViewPager_bluetoothSettingAdaptor(getActivity()));

        MaterialButton backBtn = rootView.findViewById(R.id.backBtn);
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                getParentFragmentManager().popBackStack();
            }
        });

        new TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> tab.setText("Item " + (position + 1))
        ).attach();

        return rootView;
    }

//    @Override
//    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
//        super.onViewCreated(view, savedInstanceState);
//
//        binding.backBtn.setOnClickListener(new View.OnClickListener() {
//            @Override
//            public void onClick(View v) {
//                mListener.goBackToDevicesFragment();
//            }
//        });
//    }

//    BluetoothSettingListener mListener;
//
//    @Override
//    public void onAttach(@NonNull Context context) {
//        super.onAttach(context);
//        mListener = (BluetoothSettingListener) context;
//    }
//
//    public interface BluetoothSettingListener {
//        void goBackToDevicesFragment();
//    }
}