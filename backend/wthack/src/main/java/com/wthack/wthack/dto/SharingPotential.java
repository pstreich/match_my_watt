package com.wthack.wthack.dto;

import com.wthack.wthack.model.LoadCurve;
import java.util.List;

/**
 * DTO representing the sharing potential between two users.
 */
public class SharingPotential {
    private double totalShareableKwh;
    private List<LoadCurve> sharedLoadCurves;

    public SharingPotential() {}

    public SharingPotential(double totalShareableKwh, List<LoadCurve> sharedLoadCurves) {
        this.totalShareableKwh = totalShareableKwh;
        this.sharedLoadCurves = sharedLoadCurves;
    }

    public double getTotalShareableKwh() {
        return totalShareableKwh;
    }

    public void setTotalShareableKwh(double totalShareableKwh) {
        this.totalShareableKwh = totalShareableKwh;
    }

    public List<LoadCurve> getSharedLoadCurves() {
        return sharedLoadCurves;
    }

    public void setSharedLoadCurves(List<LoadCurve> sharedLoadCurves) {
        this.sharedLoadCurves = sharedLoadCurves;
    }
}
