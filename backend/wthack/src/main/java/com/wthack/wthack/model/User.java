package com.wthack.wthack.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Embedded;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.FetchType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.JoinColumn;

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
    private double pricePerKwh; // EUR per kWh
    
    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "meteringPointCode", column = @Column(name = "cons_metering_point_code")),
        @AttributeOverride(name = "obisCode", column = @Column(name = "cons_obis_code")),
        @AttributeOverride(name = "unit", column = @Column(name = "cons_unit"))
    })
    private LoadCurve consumptionLoadCurve;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "consumption_load_curve_entries", joinColumns = @JoinColumn(name = "user_id"))
    @AttributeOverrides({
        @AttributeOverride(name = "value", column = @Column(name = "entry_value")),
        @AttributeOverride(name = "startedAt", column = @Column(name = "started_at"))
    })
    private List<LoadCurveEntry> consumptionEntries = new ArrayList<>();

    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "meteringPointCode", column = @Column(name = "prod_metering_point_code")),
        @AttributeOverride(name = "obisCode", column = @Column(name = "prod_obis_code")),
        @AttributeOverride(name = "unit", column = @Column(name = "prod_unit"))
    })
    private LoadCurve productionLoadCurve;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "production_load_curve_entries", joinColumns = @JoinColumn(name = "user_id"))
    @AttributeOverrides({
        @AttributeOverride(name = "value", column = @Column(name = "entry_value")),
        @AttributeOverride(name = "startedAt", column = @Column(name = "started_at"))
    })
    private List<LoadCurveEntry> productionEntries = new ArrayList<>();

    public User() {}

    public User(String name, int age, int energy, String district, String photoUrl, double pricePerKwh) {
        this.name = name;
        this.age = age;
        this.energy = energy;
        this.district = district;
        this.photoUrl = photoUrl;
        this.pricePerKwh = pricePerKwh;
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

    public double getPricePerKwh() { return pricePerKwh; }
    public void setPricePerKwh(double pricePerKwh) { this.pricePerKwh = pricePerKwh; }

    public LoadCurve getConsumptionLoadCurve() { return consumptionLoadCurve; }
    public void setConsumptionLoadCurve(LoadCurve consumptionLoadCurve) { this.consumptionLoadCurve = consumptionLoadCurve; }

    public List<LoadCurveEntry> getConsumptionEntries() { return consumptionEntries; }
    public void setConsumptionEntries(List<LoadCurveEntry> consumptionEntries) { this.consumptionEntries = consumptionEntries; }

    public LoadCurve getProductionLoadCurve() { return productionLoadCurve; }
    public void setProductionLoadCurve(LoadCurve productionLoadCurve) { this.productionLoadCurve = productionLoadCurve; }

    public List<LoadCurveEntry> getProductionEntries() { return productionEntries; }
    public void setProductionEntries(List<LoadCurveEntry> productionEntries) { this.productionEntries = productionEntries; }
}
