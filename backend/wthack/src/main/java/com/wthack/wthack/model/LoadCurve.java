package com.wthack.wthack.model;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Column;
import java.time.LocalDateTime;

@Embeddable
public class LoadCurve {

    private String meteringPointCode;
    
    @Column(name = "energy_value")
    private double value;
    
    private LocalDateTime startedAt;

    public LoadCurve() {}

    public LoadCurve(String meteringPointCode, double value, LocalDateTime startedAt) {
        this.meteringPointCode = meteringPointCode;
        this.value = value;
        this.startedAt = startedAt;
    }

    public String getMeteringPointCode() { return meteringPointCode; }
    public void setMeteringPointCode(String meteringPointCode) { this.meteringPointCode = meteringPointCode; }

    public double getValue() { return value; }
    public void setValue(double value) { this.value = value; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
}
