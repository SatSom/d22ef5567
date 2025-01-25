package com.pec.cubes;

import static com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions.withCrossFade;

import android.graphics.PointF;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.*;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Space;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.transition.DrawableCrossFadeFactory;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.pec.cubes.devices.BluetoothSettingsFragment;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link DevicesFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class DevicesFragment extends Fragment {

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    public DevicesFragment() {
        // Required empty public constructor
    }

    ShapeableImageView imageView;

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment DevicesFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static DevicesFragment newInstance(String param1, String param2) {
        DevicesFragment fragment = new DevicesFragment();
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
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);



    }

    public int getImage(String imageName) {

        int drawableResourceId = this.getResources().getIdentifier(imageName, "drawable", this.getActivity().getPackageName());

        return drawableResourceId;
    }



    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_devices, container, false);


//        SubsamplingScaleImageView imageView = (SubsamplingScaleImageView) rootView.findViewById(R.id.hearingAids);
//        imageView.setImage(ImageSource.resource(R.drawable.hearing_aid));

        imageView = rootView.findViewById(R.id.hearingAids);
        MaterialButton pairBtn = rootView.findViewById(R.id.pairDeviceBtn);

        pairBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FragmentTransaction transaction =getChildFragmentManager().beginTransaction();
                transaction.setCustomAnimations(R.anim.enter_from_right, R.anim.exit_to_left, R.anim.enter_from_left, R.anim.exit_to_right);
                transaction.replace(R.id.fragment, new BluetoothSettingsFragment(), "Bluetooth Setting");
                transaction.addToBackStack("Bluetooth Setting");
                transaction.commit();
                /*
                        getChildFragmentManager()
                        .beginTransaction()
                        .setCustomAnimations(R.anim.enter_from_right, R.anim.exit_to_left, R.anim.enter_from_left, R.anim.exit_to_right);
                        .replace(R.id.fragment, new BluetoothSettingsFragment(), "Bluetooth Setting")
                        .addToBackStack("Bluetooth Setting")
                        .commit();
                        */
            }
        });
//        ImageLoader imageLoader = ImageLoader.getInstance(); // Get singleton instance
//        imageLoader.displayImage("drawable://hearing_aid.png" , imageView);

        DrawableCrossFadeFactory factory =
                new DrawableCrossFadeFactory.Builder().setCrossFadeEnabled(true).build();

        Glide.with(this)
                .load(getImage("hearing_aid"))
                .transition(withCrossFade(factory))
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .skipMemoryCache( false )
                .placeholder(R.color.backgroundColor)
                .into(imageView);





//        Space space0 = rootView.findViewById(R.id.space0);
//        Space space1 = rootView.findViewById(R.id.space1);
//        Space space2 = rootView.findViewById(R.id.space2);
//        Space space3 = rootView.findViewById(R.id.space3);
//
//        rootView.post(new Runnable() {
//            @Override
//            public void run() {
//                int space = rootView.getHeight() * 1 / 18;
//                setDimensions(space0, 100, space);
//                setDimensions(space1, 100, space);
//                setDimensions(space2, 100, space);
//                setDimensions(space3, 100, space);
//            }
//        });

        return rootView;
    }







    private void setDimensions(Space view, int width, int height){
        android.view.ViewGroup.LayoutParams params = view.getLayoutParams();
        params.width = width;
        params.height = height;
        view.setLayoutParams(params);
    }


}