package com.wthack.wthack.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.FetchType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "sharing_groups")
public class SharingGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user1_id", nullable = false)
    private User user1;

    @ManyToOne
    @JoinColumn(name = "user2_id", nullable = false)
    private User user2;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "shared_load_curves", joinColumns = @JoinColumn(name = "sharing_group_id"))
    @AttributeOverrides({
        @AttributeOverride(name = "meteringPointCode", column = @Column(name = "metering_point_code")),
        @AttributeOverride(name = "value", column = @Column(name = "value")),
        @AttributeOverride(name = "startedAt", column = @Column(name = "started_at"))
    })
    private List<LoadCurve> sharedLoadCurves = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SharingGroupStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime matchedAt;

    private double projectedShareableKwh;
    private double projectedSavingsUser1;
    private double projectedSavingsUser2;

    public SharingGroup() {}

    public SharingGroup(User user1, User user2) {
        this.user1 = user1;
        this.user2 = user2;
        this.createdAt = LocalDateTime.now();
        this.status = SharingGroupStatus.PROPOSED;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser1() { return user1; }
    public void setUser1(User user1) { this.user1 = user1; }

    public User getUser2() { return user2; }
    public void setUser2(User user2) { this.user2 = user2; }

    public List<LoadCurve> getSharedLoadCurves() { return sharedLoadCurves; }
    public void setSharedLoadCurves(List<LoadCurve> sharedLoadCurves) { this.sharedLoadCurves = sharedLoadCurves; }

    public SharingGroupStatus getStatus() { return status; }
    public void setStatus(SharingGroupStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getMatchedAt() { return matchedAt; }
    public void setMatchedAt(LocalDateTime matchedAt) { this.matchedAt = matchedAt; }

    public double getProjectedShareableKwh() { return projectedShareableKwh; }
    public void setProjectedShareableKwh(double projectedShareableKwh) { this.projectedShareableKwh = projectedShareableKwh; }

    public double getProjectedSavingsUser1() { return projectedSavingsUser1; }
    public void setProjectedSavingsUser1(double projectedSavingsUser1) { this.projectedSavingsUser1 = projectedSavingsUser1; }

    public double getProjectedSavingsUser2() { return projectedSavingsUser2; }
    public void setProjectedSavingsUser2(double projectedSavingsUser2) { this.projectedSavingsUser2 = projectedSavingsUser2; }
}
