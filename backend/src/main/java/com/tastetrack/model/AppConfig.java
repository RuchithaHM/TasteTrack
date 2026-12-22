package com.tastetrack.model;

/**
 * Application configuration persisted locally (configurable thresholds and preferences).
 */
public class AppConfig {
    private double lowRatedMealThreshold = 3.0;
    private int minSampleSizeForMealAlert = 1;

    public AppConfig() {
    }

    public double getLowRatedMealThreshold() {
        return lowRatedMealThreshold;
    }

    public void setLowRatedMealThreshold(double lowRatedMealThreshold) {
        this.lowRatedMealThreshold = lowRatedMealThreshold;
    }

    public int getMinSampleSizeForMealAlert() {
        return minSampleSizeForMealAlert;
    }

    public void setMinSampleSizeForMealAlert(int minSampleSizeForMealAlert) {
        this.minSampleSizeForMealAlert = minSampleSizeForMealAlert;
    }
}
