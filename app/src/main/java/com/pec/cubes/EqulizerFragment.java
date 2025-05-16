package com.pec.cubes;

import static androidx.core.content.ContextCompat.getSystemService;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.round;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.SeekBar;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IFillFormatter;
import com.github.mikephil.charting.interfaces.dataprovider.LineDataProvider;
import com.github.mikephil.charting.interfaces.datasets.IDataSet;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textview.MaterialTextView;
import com.pec.cubes.Utils.EqualizerGraph;
import com.pec.cubes.Utils.OnEndTouchListener;
import com.pec.cubes.Utils.OnYChangeListener;

import android.widget.SeekBar.OnSeekBarChangeListener;

import java.util.ArrayList;
import java.util.List;


public class EqulizerFragment extends Fragment {
    //get witdh screen
    public static int getWidth(Context context) {
        return context.getResources().getDisplayMetrics().widthPixels;
    }

    MaterialTextView firstText;
    MaterialTextView thirdText;

    public void triggerVibrate() {
        Vibrator vibrator = getContext().getSystemService(Vibrator.class);
        vibrator.vibrate(75);
    }

    boolean changeLowValue(int value) {
        int lowEqualizer = ((GlobalClass) this.getActivity().getApplication()).getLowEqualizer();
        if(value == lowEqualizer) return false;
        else {
            ((GlobalClass) this.getActivity().getApplication()).setLowEqualizer(value);
            return true;
        }
    }
    boolean changeMidValue(int value) {
        int midEqualizer = ((GlobalClass) this.getActivity().getApplication()).getMidEqualizer();

        if(value == midEqualizer) return false;
        else {
            ((GlobalClass) this.getActivity().getApplication()).setMidEqualizer(value);
            return true;
        }
    }
    boolean changeHighValue(int value) {
        int highEqualizer = ((GlobalClass) this.getActivity().getApplication()).getHighEqualizer();

        if(value == highEqualizer) return false;
        else {
            ((GlobalClass) this.getActivity().getApplication()).setHighEqualizer(value);
            return true;
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int width = getWidth(this.getContext());
    }

    @Override
    public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        int width = getWidth(this.getContext());
        firstText = view.findViewById(R.id.firstEqText);
        thirdText = view.findViewById(R.id.thirdEqText);

        ShapeableImageView firstImage = view.findViewById(R.id.firstEqImage);
        ShapeableImageView thirdImage = view.findViewById(R.id.thirdEqImage);
//

//        firstImage.setX(left - firstImage.getWidth()/2);

//        final View myView = profileContainer.findViewById(R.id.sub_page_padding);
        ViewTreeObserver vto = this.getView().getViewTreeObserver();
        vto.addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                float left = width/8f;
                float right = width*7f/8f;
                firstText.setX(left - firstText.getWidth()/2f - 8 );
                thirdText.setX(right - thirdText.getWidth() + 8 );

                firstImage.setX(left - firstImage.getWidth()/2f - 8 );
                thirdImage.setX(right - thirdImage.getWidth() + 0 );
            }
        });
//
//        int right = width/8*7;
//        thirdImage.setX(right - thirdImage.getWidth()/2);
//        thirdText.setX(right - thirdText.getWidth()/2);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View rootView = inflater.inflate(R.layout.fragment_equlizer, container, false);
        EqualizerGraph graph = rootView.findViewById(R.id.graph);
        MaterialTextView firstText1 = rootView.findViewById(R.id.firstEqText);
        MaterialTextView secondText = rootView.findViewById(R.id.secondEqText);
        MaterialTextView thirdText1 = rootView.findViewById(R.id.thirdEqText);
        final MediaPlayer mediaPlayer = MediaPlayer.create(getContext(), R.raw.poke1);
        final MediaPlayer mediaPlayer2 = MediaPlayer.create(getContext(), R.raw.snap);


        int lowEqualizer = ((GlobalClass) this.getActivity().getApplication()).getLowEqualizer();
        int midEqualizer = ((GlobalClass) this.getActivity().getApplication()).getMidEqualizer();
        int highEqualizer = ((GlobalClass) this.getActivity().getApplication()).getHighEqualizer();

        firstText1.setText(lowEqualizer + "");
        secondText.setText(midEqualizer + "");
        thirdText1.setText(highEqualizer + "");

        graph.lowValue = lowEqualizer;
        graph.midValue = midEqualizer;
        graph.highValue = highEqualizer;




//        rootView.post(new Runnable() {
//            @Override
//            public void run() {
//                int left = rootView.getWidth()/8;
//                firstImage.setX(left - firstImage.getWidth()/2);
//                firstText.setX(left - firstText.getWidth()/2);
//
//                int right = rootView.getWidth()/8*7;
//                thirdImage.setX(right - thirdImage.getWidth()/2);
//                thirdText.setX(right - thirdText.getWidth()/2);
//            }
//        });

        graph.setOnEndTouchListener(new OnEndTouchListener() {
            @Override
            public void onEndTouchListener() {
                Vibrator vibrator = getContext().getSystemService(Vibrator.class);
                vibrator.vibrate(75);
            }
        });


        graph.setOnYChangeListener(new OnYChangeListener() {
            @Override
            public void onYChanged(int axis, int value) {
                value = value +5;
//                Vibrator vibrator = getContext().getSystemService(Vibrator.class);
                boolean changedValue = false;

                switch (axis) {
                    case 0:
                        changedValue = changeLowValue(value);
                        if(changedValue){
                            firstText.setText(value + "");
                        }
                        break;
                    case 1:
                        changedValue = changeMidValue(value);
                        if(changedValue){
                            secondText.setText(value + "");
//                            mediaPlayer2.start();
                        }
                        break;
                    case 2:
                        changedValue = changeHighValue(value);
                        if(changedValue){
//                            rootView.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
                            thirdText.setText(value + "");
                        }
                        break;
                }

//                vibrator.vibrate(75);

            }
        });

        return rootView;
    }

}