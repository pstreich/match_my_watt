package com.wthack.wthack.model;

import jakarta.persistence.Embeddable;
import java.time.LocalDateTime;

@Embeddable
public class LoadCurveEntry {

    private double value;
    private LocalDateTime startedAt;

    public LoadCurveEntry() {}

    public LoadCurveEntry(double value, LocalDateTime startedAt) {
        this.value = value;
        this.startedAt = startedAt;
    }

    public double getValue() { return value; }
    public void setValue(double value) { this.value = value; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
}
