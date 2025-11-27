package com.wthack.wthack.model;

public class PricingConstants {
    
    // Price user pays for consuming energy from the grid (EUR per kWh)
    public static final double CONSUMPTION_PRICE_PER_KWH = 0.25; // 25 cents
    
    // Price user receives for feeding energy to the grid (EUR per kWh)
    public static final double FEED_IN_TARIFF_PER_KWH = 0.04;    // 4 cents
    
    // Price for shared energy between users (EUR per kWh)
    public static final double SHARING_PRICE_PER_KWH = 0.15;     // 15 cents (average for shared energy)
    
    private PricingConstants() {
        // Prevent instantiation
    }
}
