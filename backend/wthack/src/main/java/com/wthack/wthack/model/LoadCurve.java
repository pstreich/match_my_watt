package com.wthack.wthack.model;

import jakarta.persistence.Embeddable;

@Embeddable
public class LoadCurve {

    private String meteringPointCode;
    private String obisCode;
    private String unit = "kW";

    public LoadCurve() {}

    public LoadCurve(String meteringPointCode, String obisCode, String unit) {
        this.meteringPointCode = meteringPointCode;
        this.obisCode = obisCode;
        if (unit != null) this.unit = unit;
    }

    public String getMeteringPointCode() { return meteringPointCode; }
    public void setMeteringPointCode(String meteringPointCode) { this.meteringPointCode = meteringPointCode; }

    public String getObisCode() { return obisCode; }
    public void setObisCode(String obisCode) { this.obisCode = obisCode; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { if (unit != null) this.unit = unit; }
}
