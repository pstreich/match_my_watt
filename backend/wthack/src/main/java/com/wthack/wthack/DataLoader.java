package com.wthack.wthack;

import com.wthack.wthack.model.User;
import com.wthack.wthack.model.UserType;
import com.wthack.wthack.model.LoadCurve;
import com.wthack.wthack.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.ArrayList;
import java.time.LocalDateTime;
import java.util.Random;

@Component
public class DataLoader implements CommandLineRunner {

    private final UserRepository userRepository;

    public DataLoader(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        if (userRepository.count() > 0) return;

        List<User> users = new ArrayList<>();

        // Create private users
        users.add(new User("Thomas", 32, 420, "Esch", "https://picsum.photos/seed/thomas/400/600", UserType.PRIVATE));
        users.add(new User("Pierre", 28, 250, "Esch", "https://picsum.photos/seed/pierre/400/600", UserType.PRIVATE));
        users.add(new User("Lara", 29, 380, "Esch", "https://picsum.photos/seed/lara/400/600", UserType.PRIVATE));
        users.add(new User("Charel", 40, 600, "Esch", "https://picsum.photos/seed/charel/400/600", UserType.PRIVATE));
        users.add(new User("Shaka", 35, 300, "Esch", "https://picsum.photos/seed/shaka/400/600", UserType.PRIVATE));

        // Create company user with Green Coin incentives
        User salonMJ = new User("Salon MJ Coiffure", 45, 450, "Esch", "https://picsum.photos/seed/salonmj/400/600", UserType.COMPANY);
        salonMJ.setGreenCoinRatePerKwh(1.0);
        salonMJ.setGreenCoinPromotionalText("Get 10% off your haircut for every 10 Green Coins! Collect coins by sharing energy and enjoy beautiful hair with a sustainable twist.");
        users.add(salonMJ);

        // Generate monthly mock load curves for each user for the year 2025
        // Net load curves represent the net energy (consumption - production)
        // Positive values = consumption, Negative values = production
        for (User u : users) {
            String meteringPoint = "MP-" + u.getName().toUpperCase();
            u.setMeteringPointCode(meteringPoint);

            // Create deterministic Random seeded by user name so data is repeatable
            long seed = u.getName().chars().reduce(0, (a, b) -> a * 31 + b);
            Random rnd = new Random(seed);

            double targetConsTotal = 12000.0;  // kWh per year
            double targetProdTotal = 17000.0;  // kWh per year
            int months = 12;

            // Generate noisy monthly values and then scale to target totals
            double[] consVals = new double[months];
            double[] prodVals = new double[months];
            double consSum = 0.0;
            double prodSum = 0.0;
            
            for (int m = 0; m < months; m++) {
                // Base monthly value with seasonal variation and noise
                double seasonFactorCons = 0.9 + 0.2 * Math.sin((m / (double) months) * Math.PI * 2 + (rnd.nextDouble() - 0.5));
                double seasonFactorProd = 0.8 + 0.4 * Math.cos((m / (double) months) * Math.PI * 2 + (rnd.nextDouble() - 0.5));
                double vCons = (targetConsTotal / months) * seasonFactorCons * (0.85 + rnd.nextDouble() * 0.3);
                double vProd = (targetProdTotal / months) * seasonFactorProd * (0.85 + rnd.nextDouble() * 0.3);
                consVals[m] = Math.max(0.0, vCons);
                prodVals[m] = Math.max(0.0, vProd);
                consSum += consVals[m];
                prodSum += prodVals[m];
            }

            // Scale to exact targets so yearly totals approximate target
            double consScale = targetConsTotal / consSum;
            double prodScale = targetProdTotal / prodSum;

            List<LoadCurve> netLoadCurves = new ArrayList<>();

            for (int m = 0; m < months; m++) {
                double consumption = Math.round(consVals[m] * consScale * 1000.0) / 1000.0;
                double production = Math.round(prodVals[m] * prodScale * 1000.0) / 1000.0;
                
                // Net energy = consumption - production
                // Positive = net consumption, Negative = net production
                double netEnergy = consumption - production;
                
                // Set startedAt to first day of month in 2025
                LocalDateTime ts = LocalDateTime.of(2025, m + 1, 1, 0, 0);
                
                netLoadCurves.add(new LoadCurve(meteringPoint, netEnergy, ts));
            }

            u.setNetLoadCurves(netLoadCurves);
        }

        try {
            userRepository.saveAll(users);
            System.out.println("Successfully loaded " + users.size() + " users with load curve data");
        } catch (Exception e) {
            System.err.println("Error saving users: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }
}
