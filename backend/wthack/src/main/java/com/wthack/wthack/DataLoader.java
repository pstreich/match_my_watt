package com.wthack.wthack;

import com.wthack.wthack.model.User;
import com.wthack.wthack.model.LoadCurve;
import com.wthack.wthack.model.LoadCurveEntry;
import com.wthack.wthack.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.ArrayList;
import java.time.LocalDateTime;
// (no unused temporal imports)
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

        users.add(new User("Claire", 32, 420, "Luxembourg-City", "https://picsum.photos/seed/claire/400/600", 0.278));
        users.add(new User("Marc", 28, 250, "Esch-sur-Alzette", "https://picsum.photos/seed/marc/400/600", 0.24));
        users.add(new User("Sophie", 40, 600, "Differdange", "https://picsum.photos/seed/sophie/400/600", 0.305));
        users.add(new User("Luc", 35, 300, "Dudelange", "https://picsum.photos/seed/luc/400/600", 0.225));

        // generate monthly mock load curves for each user for the year 2025
        // yearly totals: consumption ~12000, production ~17000 (per user)
        for (User u : users) {
            // consumption load curve metadata
            LoadCurve cons = new LoadCurve("MP-" + u.getName().toUpperCase(), "1-0:1.8.0", "kW");
            u.setConsumptionLoadCurve(cons);

            // production load curve metadata
            LoadCurve prod = new LoadCurve("MP-PROD-" + u.getName().toUpperCase(), "1-0:2.8.0", "kW");
            u.setProductionLoadCurve(prod);

            // Create deterministic Random seeded by user name so data is repeatable
            long seed = u.getName().chars().reduce(0, (a,b) -> a*31 + b);
            Random rnd = new Random(seed);

            double targetConsTotal = 12000.0;
            double targetProdTotal = 17000.0;
            int months = 12;

            // generate noisy monthly values and then scale to target totals
            double[] consVals = new double[months];
            double[] prodVals = new double[months];
            double consSum = 0.0;
            double prodSum = 0.0;
            for (int m = 0; m < months; m++) {
                // base monthly value (rough), with some seasonal variation and noise
                double seasonFactorCons = 0.9 + 0.2 * Math.sin((m / (double)months) * Math.PI * 2 + (rnd.nextDouble()-0.5));
                double seasonFactorProd = 0.8 + 0.4 * Math.cos((m / (double)months) * Math.PI * 2 + (rnd.nextDouble()-0.5));
                double vCons = (targetConsTotal / months) * seasonFactorCons * (0.85 + rnd.nextDouble() * 0.3);
                double vProd = (targetProdTotal / months) * seasonFactorProd * (0.85 + rnd.nextDouble() * 0.3);
                consVals[m] = Math.max(0.0, vCons);
                prodVals[m] = Math.max(0.0, vProd);
                consSum += consVals[m];
                prodSum += prodVals[m];
            }

            // scale to exact targets so yearly totals approx target
            double consScale = targetConsTotal / consSum;
            double prodScale = targetProdTotal / prodSum;

            List<LoadCurveEntry> consEntries = new ArrayList<>();
            List<LoadCurveEntry> prodEntries = new ArrayList<>();

            for (int m = 0; m < months; m++) {
                double c = Math.round(consVals[m] * consScale * 1000.0) / 1000.0;
                double p = Math.round(prodVals[m] * prodScale * 1000.0) / 1000.0;
                // set startedAt to first day of month in 2025
                LocalDateTime ts = LocalDateTime.of(2025, m+1, 1, 0, 0);
                consEntries.add(new LoadCurveEntry(c, ts));
                prodEntries.add(new LoadCurveEntry(p, ts));
            }

            u.setConsumptionEntries(consEntries);
            u.setProductionEntries(prodEntries);
        }

        userRepository.saveAll(users);
    }
}
