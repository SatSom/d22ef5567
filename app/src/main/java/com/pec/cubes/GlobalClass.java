package com.pec.cubes;

import android.app.Application;

public class GlobalClass extends Application {
    private int numberEnvironment = 0;
    public int getNumberEnvironment() {
        return this.numberEnvironment;
    }
    public void setNumberEnvironment(int numberEnvironment) {this.numberEnvironment = numberEnvironment; }
    public void setNumberEnvironmentEC(int numberEnvironmentEC) {this.numberEnvironmentEC = numberEnvironmentEC; }

    private int numberEnvironmentEC = 0;
    public int getNumberEnvironmentEC() {
        return this.numberEnvironmentEC;
    }
    private int leftVolume = 10;
    public int getLeftVolume() {
        return leftVolume;
    }
    public void setLeftVolume(int leftVolume) { this.leftVolume = leftVolume; }
    private int rightVolume = 10;
    public int getRightVolume() {
        return rightVolume;
    }
    public void setRightVolume(int rightVolume) { this.rightVolume = rightVolume; }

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
