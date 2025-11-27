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
import java.time.temporal.ChronoUnit;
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

        // generate mock load curves for each user
        Random rnd = new Random(42);
        LocalDateTime start = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        // align to nearest 15 minutes
        int minute = start.getMinute();
        int mod = minute % 15;
        if (mod != 0) start = start.minusMinutes(mod);

        for (User u : users) {
            // consumption load curve metadata
            LoadCurve cons = new LoadCurve("MP-" + u.getName().toUpperCase(), "1-0:1.8.0", "kW");
            u.setConsumptionLoadCurve(cons);

            // production load curve metadata
            LoadCurve prod = new LoadCurve("MP-PROD-" + u.getName().toUpperCase(), "1-0:2.8.0", "kW");
            u.setProductionLoadCurve(prod);

            // create 96 entries (24h * 4) at 15-minute intervals
            List<LoadCurveEntry> consEntries = new ArrayList<>();
            List<LoadCurveEntry> prodEntries = new ArrayList<>();
            double avgKw = Math.max(0.1, u.getEnergy() / 720.0); // rough avg kW (month -> ~30days*24=720h)
            for (int i = 0; i < 96; i++) {
                LocalDateTime t = start.minusHours(24).plusMinutes(15L * i);
                // mock consumption fluctuates around avgKw
                double consVal = Math.max(0.0, avgKw * (0.5 + rnd.nextDouble() * 1.5));
                // mock production smaller and occasionally zero
                double prodVal = Math.max(0.0, (avgKw * 0.3) * Math.max(0.0, (rnd.nextGaussian() + 1.5)));

                consEntries.add(new LoadCurveEntry(Math.round(consVal * 1000.0) / 1000.0, t));
                prodEntries.add(new LoadCurveEntry(Math.round(prodVal * 1000.0) / 1000.0, t));
            }

            u.setConsumptionEntries(consEntries);
            u.setProductionEntries(prodEntries);
        }

        userRepository.saveAll(users);
    }
}
