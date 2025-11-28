package com.wthack.wthack.service;

import com.wthack.wthack.model.LoadCurve;
import com.wthack.wthack.model.PricingConstants;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service for calculating energy sharing metrics between users.
 * Handles shared energy computation, potential load curves, and cost savings.
 */
@Service
public class CalculationService {

    /**
     * Calculate shared energy between two users' load curves.
     * 
     * Algorithm:
     * - Align load curves by timestamp
     * - At each timestamp, identify surplus (negative) and deficit (positive) users
     * - Shared energy = min(|surplus|, |deficit|) when one has surplus and other has deficit
     * - Shared energy = 0 when both have surplus or both have deficit
     * 
     * @param user1LoadCurves First user's net load curves
     * @param user2LoadCurves Second user's net load curves
     * @return List of LoadCurve representing shared energy at each timestamp
     */
    public List<LoadCurve> calculateSharedEnergy(List<LoadCurve> user1LoadCurves, List<LoadCurve> user2LoadCurves) {
        List<LoadCurve> sharedEnergy = new ArrayList<>();
        
        if (user1LoadCurves == null || user2LoadCurves == null || 
            user1LoadCurves.isEmpty() || user2LoadCurves.isEmpty()) {
            return sharedEnergy;
        }

        // Get aligned timestamps (with interpolation if needed)
        Map<LocalDateTime, Double> alignedUser1 = alignLoadCurves(user1LoadCurves);
        Map<LocalDateTime, Double> alignedUser2 = alignLoadCurves(user2LoadCurves);

        // Find common timestamps
        for (LocalDateTime timestamp : alignedUser1.keySet()) {
            if (alignedUser2.containsKey(timestamp)) {
                double value1 = alignedUser1.get(timestamp);
                double value2 = alignedUser2.get(timestamp);

                double shared = calculateSharedEnergyAtTimestamp(value1, value2);
                
                // Store shared energy with timestamp
                LoadCurve sharedCurve = new LoadCurve("shared", shared, timestamp);
                sharedEnergy.add(sharedCurve);
            }
        }

        return sharedEnergy;
    }

    /**
     * Calculate shared energy at a single timestamp.
     * 
     * @param value1 First user's net energy (negative = surplus, positive = deficit)
     * @param value2 Second user's net energy (negative = surplus, positive = deficit)
     * @return Shared energy amount (always non-negative)
     */
    private double calculateSharedEnergyAtTimestamp(double value1, double value2) {
        // Both have surplus or both have deficit -> no sharing possible
        if ((value1 < 0 && value2 < 0) || (value1 > 0 && value2 > 0)) {
            return 0.0;
        }
        
        // One has surplus, other has deficit -> sharing possible
        // Shared energy is minimum of absolute values
        return Math.min(Math.abs(value1), Math.abs(value2));
    }

    /**
     * Calculate potential load curve after energy sharing.
     * 
     * @param netLoadCurves Original net load curves
     * @param sharedEnergy Shared energy at each timestamp
     * @param isSurplusUser True if this user has surplus (producer), false if deficit (consumer)
     * @return Potential load curve after sharing
     */
    public List<LoadCurve> calculatePotentialLoadCurve(List<LoadCurve> netLoadCurves, 
                                                        List<LoadCurve> sharedEnergy, 
                                                        boolean isSurplusUser) {
        List<LoadCurve> potentialCurves = new ArrayList<>();
        
        if (netLoadCurves == null || sharedEnergy == null) {
            return potentialCurves;
        }

        // Create timestamp map for shared energy
        Map<LocalDateTime, Double> sharedMap = new HashMap<>();
        for (LoadCurve curve : sharedEnergy) {
            sharedMap.put(curve.getStartedAt(), curve.getValue());
        }

        // Calculate potential load curve
        for (LoadCurve netCurve : netLoadCurves) {
            LocalDateTime timestamp = netCurve.getStartedAt();
            double netValue = netCurve.getValue();
            
            Double shared = sharedMap.get(timestamp);
            if (shared == null) {
                shared = 0.0;
            }

            double potentialValue;
            if (isSurplusUser) {
                // Surplus user (producer): add shared energy (reduces surplus)
                // If net is negative (surplus), adding positive shared makes it less negative
                potentialValue = netValue + shared;
            } else {
                // Deficit user (consumer): subtract shared energy (reduces deficit)
                // If net is positive (deficit), subtracting positive shared makes it less positive
                potentialValue = netValue - shared;
            }

            LoadCurve potentialCurve = new LoadCurve(
                netCurve.getMeteringPointCode(),
                potentialValue,
                timestamp
            );
            potentialCurves.add(potentialCurve);
        }

        return potentialCurves;
    }

    /**
     * Calculate cost savings from energy sharing using user-specific pricing.
     * 
     * @param originalCurves Original net load curves
     * @param potentialCurves Potential load curves after sharing
     * @param buyingPrice Price user pays for consumption (uses default if null)
     * @param sellingPrice Price user receives for production (uses default if null)
     * @return Total cost savings in EUR
     */
    public double calculateCostSavings(List<LoadCurve> originalCurves, List<LoadCurve> potentialCurves,
                                      Double buyingPrice, Double sellingPrice) {
        if (originalCurves == null || potentialCurves == null) {
            return 0.0;
        }

        double originalCost = calculateTotalCost(originalCurves, buyingPrice, sellingPrice);
        double potentialCost = calculateTotalCost(potentialCurves, buyingPrice, sellingPrice);

        return originalCost - potentialCost;
    }

    /**
     * Calculate total cost for a set of load curves using user-specific pricing.
     * 
     * @param loadCurves Load curves to calculate cost for
     * @param buyingPrice Price user pays for consumption (uses default if null)
     * @param sellingPrice Price user receives for production (uses default if null)
     * @return Total cost in EUR
     */
    private double calculateTotalCost(List<LoadCurve> loadCurves, Double buyingPrice, Double sellingPrice) {
        double totalCost = 0.0;
        
        // Use custom prices or fall back to defaults
        double consumptionPrice = (buyingPrice != null) ? buyingPrice : PricingConstants.CONSUMPTION_PRICE_PER_KWH;
        double feedInPrice = (sellingPrice != null) ? sellingPrice : PricingConstants.FEED_IN_TARIFF_PER_KWH;

        for (LoadCurve curve : loadCurves) {
            double value = curve.getValue();
            
            if (value > 0) {
                // Consumption: user pays
                totalCost += value * consumptionPrice;
            } else if (value < 0) {
                // Production: user receives (negative cost)
                totalCost += value * feedInPrice;
            }
            // value == 0: no cost
        }

        return totalCost;
    }

    /**
     * Align load curves to common timestamps with interpolation.
     * Handles cases where timestamps don't align perfectly.
     * 
     * @param loadCurves Load curves to align
     * @return Map of timestamp to interpolated value
     */
    private Map<LocalDateTime, Double> alignLoadCurves(List<LoadCurve> loadCurves) {
        Map<LocalDateTime, Double> aligned = new HashMap<>();
        
        if (loadCurves == null || loadCurves.isEmpty()) {
            return aligned;
        }

        // For now, use exact timestamp matching
        // Future enhancement: implement interpolation for misaligned timestamps
        for (LoadCurve curve : loadCurves) {
            aligned.put(curve.getStartedAt(), curve.getValue());
        }

        return aligned;
    }

    /**
     * Calculate directional energy flow between two users.
     * Returns an array where:
     * [0] = energy received by user1 from user2 (when user1 has deficit and user2 has surplus)
     * [1] = energy sold by user1 to user2 (when user1 has surplus and user2 has deficit)
     * 
     * @param user1LoadCurves First user's net load curves
     * @param user2LoadCurves Second user's net load curves
     * @return double array [energyReceived, energySold]
     */
    public double[] calculateDirectionalEnergyFlow(List<LoadCurve> user1LoadCurves, List<LoadCurve> user2LoadCurves) {
        double energyReceived = 0.0; // Energy user1 receives from user2
        double energySold = 0.0; // Energy user1 sells to user2
        
        if (user1LoadCurves == null || user2LoadCurves == null || 
            user1LoadCurves.isEmpty() || user2LoadCurves.isEmpty()) {
            return new double[]{0.0, 0.0};
        }

        // Get aligned timestamps
        Map<LocalDateTime, Double> alignedUser1 = alignLoadCurves(user1LoadCurves);
        Map<LocalDateTime, Double> alignedUser2 = alignLoadCurves(user2LoadCurves);

        // Calculate directional flow at each timestamp
        for (LocalDateTime timestamp : alignedUser1.keySet()) {
            if (alignedUser2.containsKey(timestamp)) {
                double value1 = alignedUser1.get(timestamp);
                double value2 = alignedUser2.get(timestamp);

                // value1 > 0 means user1 has deficit (needs energy)
                // value1 < 0 means user1 has surplus (has energy to share)
                // value2 > 0 means user2 has deficit (needs energy)
                // value2 < 0 means user2 has surplus (has energy to share)

                if (value1 > 0 && value2 < 0) {
                    // User1 has deficit, User2 has surplus -> User1 receives from User2
                    double shared = Math.min(Math.abs(value1), Math.abs(value2));
                    energyReceived += shared;
                } else if (value1 < 0 && value2 > 0) {
                    // User1 has surplus, User2 has deficit -> User1 sells to User2
                    double shared = Math.min(Math.abs(value1), Math.abs(value2));
                    energySold += shared;
                }
                // If both have surplus or both have deficit, no sharing occurs
            }
        }

        return new double[]{energyReceived, energySold};
    }

    /**
     * Create a timestamp-indexed map from load curves.
     * 
     * @param loadCurves Load curves to index
     * @return Map of timestamp to LoadCurve
     */
    private Map<LocalDateTime, LoadCurve> createTimestampMap(List<LoadCurve> loadCurves) {
        Map<LocalDateTime, LoadCurve> map = new HashMap<>();
        
        if (loadCurves != null) {
            for (LoadCurve curve : loadCurves) {
                map.put(curve.getStartedAt(), curve);
            }
        }
        
        return map;
    }

    /**
     * Interpolate value at a specific timestamp between two load curve points.
     * Uses linear interpolation.
     * 
     * @param before LoadCurve before the target timestamp
     * @param after LoadCurve after the target timestamp
     * @param targetTime Target timestamp to interpolate
     * @return Interpolated value
     */
    private double interpolate(LoadCurve before, LoadCurve after, LocalDateTime targetTime) {
        LocalDateTime beforeTime = before.getStartedAt();
        LocalDateTime afterTime = after.getStartedAt();
        
        long totalMinutes = ChronoUnit.MINUTES.between(beforeTime, afterTime);
        long targetMinutes = ChronoUnit.MINUTES.between(beforeTime, targetTime);
        
        if (totalMinutes == 0) {
            return before.getValue();
        }
        
        double ratio = (double) targetMinutes / totalMinutes;
        double beforeValue = before.getValue();
        double afterValue = after.getValue();
        
        return beforeValue + (afterValue - beforeValue) * ratio;
    }
}
