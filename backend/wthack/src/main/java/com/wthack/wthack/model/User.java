package com.wthack.wthack.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.FetchType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    private String name;
    private int age;
    private int energy; // kWh per month
    private String district;
    private String photoUrl;
    private String meteringPointCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserType userType = UserType.PRIVATE; // Default to PRIVATE

    // Company-specific fields (null for private users)
    @Column(nullable = true)
    private Double greenCoinRatePerKwh; // Green Coins offered per kWh shared

    @Column(nullable = true, length = 500)
    private String greenCoinPromotionalText; // Description of what can be redeemed (max 500 chars)

    // Pricing configuration (nullable - uses defaults from PricingConstants if not set)
    @Column(nullable = true)
    private Double buyingPricePerKwh; // Price user pays for consumption (default: 0.25)
    
    @Column(nullable = true)
    private Double sellingPricePerKwh; // Price user receives for production fed to grid (default: 0.04)
    
    @Column(nullable = true)
    private Double sharingPricePerKwh; // Price for shared energy (default: 0.15)

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "net_load_curves", joinColumns = @JoinColumn(name = "user_id"))
    @AttributeOverrides({
        @AttributeOverride(name = "meteringPointCode", column = @Column(name = "metering_point_code")),
        @AttributeOverride(name = "value", column = @Column(name = "energy_value")),
        @AttributeOverride(name = "startedAt", column = @Column(name = "started_at"))
    })
    private List<LoadCurve> netLoadCurves = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "potential_load_curves", joinColumns = @JoinColumn(name = "user_id"))
    @AttributeOverrides({
        @AttributeOverride(name = "meteringPointCode", column = @Column(name = "metering_point_code")),
        @AttributeOverride(name = "value", column = @Column(name = "energy_value")),
        @AttributeOverride(name = "startedAt", column = @Column(name = "started_at"))
    })
    private List<LoadCurve> potentialLoadCurves = new ArrayList<>();

    public User() {}

    public User(String name, int age, int energy, String district, String photoUrl) {
        this.name = name;
        this.age = age;
        this.energy = energy;
        this.district = district;
        this.photoUrl = photoUrl;
        this.userType = UserType.PRIVATE; // Default to PRIVATE
    }

    public User(String name, int age, int energy, String district, String photoUrl, UserType userType) {
        this.name = name;
        this.age = age;
        this.energy = energy;
        this.district = district;
        this.photoUrl = photoUrl;
        this.userType = userType;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }

    public int getEnergy() { return energy; }
    public void setEnergy(int energy) { this.energy = energy; }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }

    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }

    public String getMeteringPointCode() { return meteringPointCode; }
    public void setMeteringPointCode(String meteringPointCode) { this.meteringPointCode = meteringPointCode; }

    public List<LoadCurve> getNetLoadCurves() { return netLoadCurves; }
    public void setNetLoadCurves(List<LoadCurve> netLoadCurves) { this.netLoadCurves = netLoadCurves; }

    public List<LoadCurve> getPotentialLoadCurves() { return potentialLoadCurves; }
    public void setPotentialLoadCurves(List<LoadCurve> potentialLoadCurves) { this.potentialLoadCurves = potentialLoadCurves; }

    public UserType getUserType() { return userType; }
    public void setUserType(UserType userType) { this.userType = userType; }

    public Double getGreenCoinRatePerKwh() { return greenCoinRatePerKwh; }
    public void setGreenCoinRatePerKwh(Double greenCoinRatePerKwh) { this.greenCoinRatePerKwh = greenCoinRatePerKwh; }

    public String getGreenCoinPromotionalText() { return greenCoinPromotionalText; }
    public void setGreenCoinPromotionalText(String greenCoinPromotionalText) { this.greenCoinPromotionalText = greenCoinPromotionalText; }

    public Double getBuyingPricePerKwh() { return buyingPricePerKwh; }
    public void setBuyingPricePerKwh(Double buyingPricePerKwh) { this.buyingPricePerKwh = buyingPricePerKwh; }

    public Double getSellingPricePerKwh() { return sellingPricePerKwh; }
    public void setSellingPricePerKwh(Double sellingPricePerKwh) { this.sellingPricePerKwh = sellingPricePerKwh; }

    public Double getSharingPricePerKwh() { return sharingPricePerKwh; }
    public void setSharingPricePerKwh(Double sharingPricePerKwh) { this.sharingPricePerKwh = sharingPricePerKwh; }
}
