package com.wthack.wthack.dto;

import com.wthack.wthack.model.LoadCurve;
import com.wthack.wthack.model.User;
import java.util.List;

/**
 * DTO representing a potential partner match with sharing details.
 */
public class PartnerMatch {
    private User partner;
    private double shareableEnergyKwh;
    private double requesterSavings;
    private double partnerSavings;
    private List<LoadCurve> requesterPotentialCurve;
    private List<LoadCurve> partnerPotentialCurve;
    private boolean hasPendingRequest; // True if this partner has already sent a request to the requester

    public PartnerMatch() {}

    public PartnerMatch(User partner, double shareableEnergyKwh, double requesterSavings, 
                       double partnerSavings, List<LoadCurve> requesterPotentialCurve, 
                       List<LoadCurve> partnerPotentialCurve) {
        this.partner = partner;
        this.shareableEnergyKwh = shareableEnergyKwh;
        this.requesterSavings = requesterSavings;
        this.partnerSavings = partnerSavings;
        this.requesterPotentialCurve = requesterPotentialCurve;
        this.partnerPotentialCurve = partnerPotentialCurve;
    }

    public User getPartner() {
        return partner;
    }

    public void setPartner(User partner) {
        this.partner = partner;
    }

    public double getShareableEnergyKwh() {
        return shareableEnergyKwh;
    }

    public void setShareableEnergyKwh(double shareableEnergyKwh) {
        this.shareableEnergyKwh = shareableEnergyKwh;
    }

    public double getRequesterSavings() {
        return requesterSavings;
    }

    public void setRequesterSavings(double requesterSavings) {
        this.requesterSavings = requesterSavings;
    }

    public double getPartnerSavings() {
        return partnerSavings;
    }

    public void setPartnerSavings(double partnerSavings) {
        this.partnerSavings = partnerSavings;
    }

    public List<LoadCurve> getRequesterPotentialCurve() {
        return requesterPotentialCurve;
    }

    public void setRequesterPotentialCurve(List<LoadCurve> requesterPotentialCurve) {
        this.requesterPotentialCurve = requesterPotentialCurve;
    }

    public List<LoadCurve> getPartnerPotentialCurve() {
        return partnerPotentialCurve;
    }

    public void setPartnerPotentialCurve(List<LoadCurve> partnerPotentialCurve) {
        this.partnerPotentialCurve = partnerPotentialCurve;
    }

    public boolean isHasPendingRequest() {
        return hasPendingRequest;
    }

    public void setHasPendingRequest(boolean hasPendingRequest) {
        this.hasPendingRequest = hasPendingRequest;
    }
}
