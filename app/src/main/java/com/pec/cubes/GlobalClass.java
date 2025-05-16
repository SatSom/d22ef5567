package com.pec.cubes;

import android.app.Application;

public class GlobalClass extends Application {
    private int numberEnvironment = 0;
    public int getNumberEnvironment() {
        return this.numberEnvironment;
    }
    public void setNumberEnvironment(int numberEnvironment) {this.numberEnvironment = numberEnvironment; }


    private int lowEqualizer = 0;
    public int getLowEqualizer() {
        return lowEqualizer;
    }
    public void setLowEqualizer(int lowEqualizer) { this.lowEqualizer = lowEqualizer; }
    private int midEqualizer = 5;
    public int getMidEqualizer() {
        return midEqualizer;
    }
    public void setMidEqualizer(int midEqualizer) { this.midEqualizer = midEqualizer; }
    private int highEqualizer = 2;
    public int getHighEqualizer() {
        return highEqualizer;
    }
    public void setHighEqualizer(int highEqualizer) { this.highEqualizer = highEqualizer; }



    private int hearingAngle = 100;
    public int getHearingAngle() {
        return hearingAngle;
    }
    public void setHearingAngle(int hearingAngle) { this.hearingAngle = hearingAngle; }
}
