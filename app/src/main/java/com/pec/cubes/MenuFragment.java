package com.pec.cubes;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.graphics.Color;
import android.os.Bundle;

import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.*;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.slider.Slider;
import com.pec.cubes.devices.BluetoothSettingsFragment;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link MenuFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class MenuFragment extends Fragment {

    ImageView staticImage, dynamicImage, disabledImage, staticRB, disabledRB, dynamicRB;
    TextView disabledTextView, staticTextView,
            dynamicTextView,
            volumeTextView;
    MaterialCardView disabledCardView, staticCardView, dynamicCardView, mainCardView;
    MaterialButton tinnitusBtn;
    LinearLayout tinnitusLinearLayout;
    Slider volumeSlider;

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    public MenuFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment MenuFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static MenuFragment newInstance(String param1, String param2) {
        MenuFragment fragment = new MenuFragment();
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

    @SuppressLint({"CutPasteId", "MissingInflatedId"})
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View rootView = inflater.inflate(R.layout.fragment_menu, container, false);
        disabledCardView = rootView.findViewById(R.id.disabledCardView);
        staticCardView = rootView.findViewById(R.id.staticCardView);
        dynamicCardView = rootView.findViewById(R.id.dynamicCardView);
        disabledImage = rootView.findViewById(R.id.disabledImage);
        staticImage = rootView.findViewById(R.id.staticImage);
        dynamicImage = rootView.findViewById(R.id.dynamicImage);
        disabledRB = rootView.findViewById(R.id.disabledRB);
        staticRB = rootView.findViewById(R.id.staticRB);
        dynamicRB = rootView.findViewById(R.id.dynamicRB);
        disabledTextView = rootView.findViewById(R.id.disabledTextView);
        staticTextView = rootView.findViewById(R.id.staticTextView);
        dynamicTextView = rootView.findViewById(R.id.dynamicTextView);
        tinnitusLinearLayout = rootView.findViewById(R.id.tinnitusLinearlayout);

        MaterialButton aboutBtn = rootView.findViewById(R.id.aboutBtn);

        aboutBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FragmentTransaction transaction = getChildFragmentManager().beginTransaction();
                transaction.setCustomAnimations(R.anim.enter_from_right, R.anim.exit_to_left, R.anim.enter_from_left, R.anim.exit_to_right);
                transaction.replace(R.id.fragmentMenu, new AboutFragment(), "About");
                transaction.addToBackStack("About");
                transaction.commit();
            }
        });

        volumeTextView = rootView.findViewById(R.id.volume_textview);
        volumeSlider = rootView.findViewById(R.id.volume_sliderTinnitus);

        mainCardView = rootView.findViewById(R.id.mainCardView);
        tinnitusBtn = rootView.findViewById(R.id.tinnitusBtn);

        int smallHeight = getResources().getDimensionPixelSize(R.dimen.mainCardView210);
        int bigHeight = getResources().getDimensionPixelSize(R.dimen.mainCardView90);
        ValueAnimator anim = ValueAnimator.ofInt(bigHeight, smallHeight);
        anim.setDuration(300); // Animation duration in milliseconds
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator valueAnimator) {
                int val = (Integer) valueAnimator.getAnimatedValue();
                ViewGroup.LayoutParams layoutParams = mainCardView.getLayoutParams();
                layoutParams.height = val;
                mainCardView.setLayoutParams(layoutParams);
            }
        });
        tinnitusBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mainCardView.getHeight() <= bigHeight)
                    anim.start();
                else anim.reverse();
            }
        });


        tinnitus(dynamicTextView.getText().toString());

        disabledCardView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tinnitus(disabledTextView.getText().toString());
            }
        });
        staticCardView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tinnitus(staticTextView.getText().toString());
            }
        });
        dynamicCardView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tinnitus(dynamicTextView.getText().toString());
            }
        });


        return rootView;
    }









    @SuppressLint("ResourceAsColor")
    void tinnitus(String targetText)
    {
        disabledCardView.getBackground().setTint(Color.parseColor("#27292f"));
        dynamicCardView.getBackground().setTint(Color.parseColor("#27292f"));
        staticCardView.getBackground().setTint(Color.parseColor("#27292f"));
        int grey1 = ContextCompat.getColor(getContext(), R.color.grey1);
        disabledCardView.setStrokeColor(grey1);
        dynamicCardView.setStrokeColor(grey1);
        staticCardView.setStrokeColor(grey1);
        disabledImage.setColorFilter(Color.parseColor("#9CA5BE"));
        staticImage.setColorFilter(Color.parseColor("#9CA5BE"));
        dynamicImage.setColorFilter(Color.parseColor("#9CA5BE"));
        disabledTextView.setTextColor(Color.parseColor("#797A7B"));
        staticTextView.setTextColor(Color.parseColor("#797A7B"));
        dynamicTextView.setTextColor(Color.parseColor("#797A7B"));
        disabledRB.setImageResource(R.drawable.circle_outline);
        staticRB.setImageResource(R.drawable.circle_outline);
        dynamicRB.setImageResource(R.drawable.circle_outline);

        if (targetText.equals(disabledTextView.getText().toString()))
        {
            disabledCardView.getBackground().setTint(Color.parseColor("#222429"));
            disabledCardView.setStrokeColor(Color.parseColor("#7F8080"));
            disabledImage.setColorFilter(Color.parseColor("#5194EB"));
            disabledTextView.setTextColor(Color.WHITE);
            disabledRB.setImageResource(R.drawable.checked_radiobutton);
            changeButtonTextSmoothly(tinnitusBtn, disabledTextView.getText().toString());
            volumeSlider.setEnabled(false);
            volumeTextView.animate().alpha(0.3f).setDuration(300);
            volumeSlider.animate().alpha(0.3f).setDuration(300);
        }
        else if (targetText.equals(staticTextView.getText().toString()))
        {
            staticCardView.getBackground().setTint(Color.parseColor("#222429"));
            staticCardView.setStrokeColor(Color.parseColor("#7F8080"));
            staticImage.setColorFilter(Color.parseColor("#5194EB"));
            staticTextView.setTextColor(Color.WHITE);
            staticRB.setImageResource(R.drawable.checked_radiobutton);
            changeButtonTextSmoothly(tinnitusBtn, staticTextView.getText().toString());
            volumeSlider.setEnabled(true);
            volumeTextView.animate().alpha(1f).setDuration(300);
            volumeSlider.animate().alpha(1f).setDuration(300);
        }
        else if (targetText.equals(dynamicTextView.getText().toString()))
        {
            dynamicCardView.getBackground().setTint(Color.parseColor("#222429"));
            dynamicCardView.setStrokeColor(Color.parseColor("#7F8080"));
            dynamicImage.setColorFilter(Color.parseColor("#5194EB"));
            dynamicTextView.setTextColor(Color.WHITE);
            dynamicRB.setImageResource(R.drawable.checked_radiobutton);

            changeButtonTextSmoothly(tinnitusBtn, dynamicTextView.getText().toString());
            volumeSlider.setEnabled(true);
            volumeTextView.animate().alpha(1f).setDuration(300);
            volumeSlider.animate().alpha(1f).setDuration(300);
        }
    }



    private void changeButtonTextSmoothly(MaterialButton button, String newText) {
        ObjectAnimator fadeOut = ObjectAnimator.ofFloat(button, "alpha", 1f, 0f);
        fadeOut.setDuration(300); // Duration for fade out
        fadeOut.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                button.setText(newText); // Set the new text after fade out
                ObjectAnimator fadeIn = ObjectAnimator.ofFloat(button, "alpha", 0f, 1f);
                fadeIn.setDuration(300); // Duration for fade in
                fadeIn.start();
            }
        });
        fadeOut.start();
    }
}