package com.wthack.wthack.service;

import com.wthack.wthack.client.LenedaApiClient;
import com.wthack.wthack.dto.ValidationResult;
import com.wthack.wthack.model.LoadCurve;
import com.wthack.wthack.model.User;
import com.wthack.wthack.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.StringReader;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class LoadCurveService {

    private static final DateTimeFormatter CSV_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int DAYS_IN_YEAR = 365;

    private final UserRepository userRepository;
    private final LenedaApiClient lenedaApiClient;

    public LoadCurveService(UserRepository userRepository, LenedaApiClient lenedaApiClient) {
        this.userRepository = userRepository;
        this.lenedaApiClient = lenedaApiClient;
    }

    /**
     * Import load curve data from CSV content string
     * @param userId The user ID to associate the data with
     * @param csvContent The CSV content as a string
     * @param meteringPointNumber The metering point number
     */
    @Transactional
    public void importFromCsv(Long userId, String csvContent, String meteringPointNumber) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        List<LoadCurve> loadCurves = parseCsvContent(csvContent, meteringPointNumber);
        
        ValidationResult validationResult = validateLoadCurve(loadCurves);
        if (!validationResult.isValid()) {
            throw new IllegalArgumentException("Invalid load curve data: " + String.join(", ", validationResult.getErrors()));
        }

        // Extract last year if data contains more than one year
        List<LoadCurve> finalLoadCurves = extractLastYear(loadCurves);

        // Replace existing load curve data
        user.setNetLoadCurves(finalLoadCurves);
        user.setMeteringPointCode(meteringPointNumber);
        userRepository.save(user);
    }

    /**
     * Import load curve data from Leneda API
     * @param userId The user ID to associate the data with
     * @param energyId The energy ID for Leneda API
     * @param apiKey The API key for authentication
     * @param productionMeteringPoint The metering point code for production data
     * @param consumptionMeteringPoint The metering point code for consumption data
     */
    @Transactional
    public void importFromLeneda(Long userId, String energyId, String apiKey, 
                                  String productionMeteringPoint, String consumptionMeteringPoint) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        // Fetch data for the last year, ending 2 days ago
        LocalDateTime endDate = LocalDateTime.now().minusDays(2);
        LocalDateTime startDate = endDate.minusDays(DAYS_IN_YEAR);

        // Fetch production and consumption data
        List<LoadCurve> productionData = lenedaApiClient.fetchProductionData(
            productionMeteringPoint, energyId, apiKey, startDate, endDate);
        List<LoadCurve> consumptionData = lenedaApiClient.fetchConsumptionData(
            consumptionMeteringPoint, energyId, apiKey, startDate, endDate);

        // Combine into net load curve
        List<LoadCurve> loadCurves = lenedaApiClient.combineToNetLoadCurve(productionData, consumptionData);
        
        ValidationResult validationResult = validateLoadCurve(loadCurves);
        if (!validationResult.isValid()) {
            throw new IllegalArgumentException("Invalid load curve data from Leneda: " + String.join(", ", validationResult.getErrors()));
        }

        // Extract last year if data contains more than one year
        List<LoadCurve> finalLoadCurves = extractLastYear(loadCurves);

        // Replace existing load curve data
        user.setNetLoadCurves(finalLoadCurves);
        user.setMeteringPointCode(productionMeteringPoint + "," + consumptionMeteringPoint);
        userRepository.save(user);
    }

    /**
     * Validate load curve data
     * @param loadCurves The list of load curves to validate
     * @return ValidationResult indicating if data is valid
     */
    public ValidationResult validateLoadCurve(List<LoadCurve> loadCurves) {
        ValidationResult result = new ValidationResult();

        if (loadCurves == null || loadCurves.isEmpty()) {
            result.addError("Load curve data is empty");
            return result;
        }

        for (int i = 0; i < loadCurves.size(); i++) {
            LoadCurve curve = loadCurves.get(i);
            
            // Check for null timestamp
            if (curve.getStartedAt() == null) {
                result.addError("Missing timestamp at row " + (i + 1));
            }
            
            // Check for numeric value (NaN or Infinity)
            if (Double.isNaN(curve.getValue()) || Double.isInfinite(curve.getValue())) {
                result.addError("Invalid numeric value at row " + (i + 1));
            }
        }

        return result;
    }

    /**
     * Get load curve data for a user
     * @param userId The user ID
     * @return List of load curves
     */
    public List<LoadCurve> getLoadCurve(Long userId) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return new ArrayList<>();
        }
        
        User user = userOpt.get();
        return user.getNetLoadCurves() != null ? user.getNetLoadCurves() : new ArrayList<>();
    }

    /**
     * Extract the most recent year of data (365 days)
     * @param loadCurves The list of load curves
     * @return List containing only the most recent 365 days
     */
    public List<LoadCurve> extractLastYear(List<LoadCurve> loadCurves) {
        if (loadCurves == null || loadCurves.isEmpty()) {
            return loadCurves;
        }

        // Sort by timestamp to find the most recent date
        List<LoadCurve> sortedCurves = new ArrayList<>(loadCurves);
        sortedCurves.sort(Comparator.comparing(LoadCurve::getStartedAt));

        LocalDateTime mostRecentDate = sortedCurves.get(sortedCurves.size() - 1).getStartedAt();
        LocalDateTime oneYearAgo = mostRecentDate.minusDays(DAYS_IN_YEAR);

        // Filter to keep only data from the last year
        List<LoadCurve> lastYearData = new ArrayList<>();
        for (LoadCurve curve : sortedCurves) {
            if (curve.getStartedAt().isAfter(oneYearAgo) || curve.getStartedAt().isEqual(oneYearAgo)) {
                lastYearData.add(curve);
            }
        }

        return lastYearData;
    }

    /**
     * Parse CSV content string into LoadCurve objects
     * @param csvContent The CSV content as a string
     * @param meteringPointNumber The metering point number
     * @return List of LoadCurve objects
     */
    private List<LoadCurve> parseCsvContent(String csvContent, String meteringPointNumber) {
        List<LoadCurve> loadCurves = new ArrayList<>();
        
        try (BufferedReader reader = new BufferedReader(new StringReader(csvContent))) {
            String line;
            boolean isFirstLine = true;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                
                // Skip header row
                if (isFirstLine) {
                    isFirstLine = false;
                    continue;
                }

                // Skip empty lines
                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] parts = line.split(",");
                if (parts.length != 2) {
                    throw new IllegalArgumentException("Invalid CSV format at line " + lineNumber + ": expected 2 columns, found " + parts.length);
                }

                try {
                    String timestampStr = parts[0].trim();
                    String valueStr = parts[1].trim();

                    LocalDateTime timestamp = LocalDateTime.parse(timestampStr, CSV_DATE_FORMAT);
                    double value = Double.parseDouble(valueStr);

                    LoadCurve loadCurve = new LoadCurve(meteringPointNumber, value, timestamp);
                    loadCurves.add(loadCurve);
                } catch (DateTimeParseException e) {
                    throw new IllegalArgumentException("Invalid timestamp format at line " + lineNumber + ": " + parts[0], e);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Invalid numeric value at line " + lineNumber + ": " + parts[1], e);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Error parsing CSV content: " + e.getMessage(), e);
        }

        return loadCurves;
    }
}
