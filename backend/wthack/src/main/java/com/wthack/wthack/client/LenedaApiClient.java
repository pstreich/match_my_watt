package com.wthack.wthack.client;

import com.wthack.wthack.model.LoadCurve;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class LenedaApiClient {

    private static final Logger logger = LoggerFactory.getLogger(LenedaApiClient.class);
    private static final String BASE_URL = "https://api.leneda.eu/api/metering-points/{meteringPointCode}/time-series";
    private static final String PRODUCTION_OBIS_CODE = "1-1:2.29.0";
    private static final String CONSUMPTION_OBIS_CODE = "1-1:1.29.0";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final DateTimeFormatter API_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    private final RestTemplate restTemplate;

    public LenedaApiClient() {
        this.restTemplate = new RestTemplate();
    }

    /**
     * Fetches production data from Leneda API
     * @param meteringPointCode The metering point code for production
     * @param energyId The energy ID for authentication
     * @param apiKey The API key for authentication
     * @param startDate Start date for data retrieval
     * @param endDate End date for data retrieval
     * @return List of LoadCurve data points with negative values for production
     */
    public List<LoadCurve> fetchProductionData(String meteringPointCode, String energyId, String apiKey, 
                                                LocalDateTime startDate, LocalDateTime endDate) {
        logger.info("Fetching production data for metering point: {}", meteringPointCode);
        return fetchTimeSeriesData(meteringPointCode, energyId, apiKey, startDate, endDate, PRODUCTION_OBIS_CODE, true);
    }

    /**
     * Fetches consumption data from Leneda API
     * @param meteringPointCode The metering point code for consumption
     * @param energyId The energy ID for authentication
     * @param apiKey The API key for authentication
     * @param startDate Start date for data retrieval
     * @param endDate End date for data retrieval
     * @return List of LoadCurve data points with positive values for consumption
     */
    public List<LoadCurve> fetchConsumptionData(String meteringPointCode, String energyId, String apiKey, 
                                                 LocalDateTime startDate, LocalDateTime endDate) {
        logger.info("Fetching consumption data for metering point: {}", meteringPointCode);
        return fetchTimeSeriesData(meteringPointCode, energyId, apiKey, startDate, endDate, CONSUMPTION_OBIS_CODE, false);
    }

    /**
     * Combines production and consumption data into a net load curve
     * Net load = consumption - production (production values are already negative)
     * @param production List of production LoadCurve data (negative values)
     * @param consumption List of consumption LoadCurve data (positive values)
     * @return List of LoadCurve representing net load
     */
    public List<LoadCurve> combineToNetLoadCurve(List<LoadCurve> production, List<LoadCurve> consumption) {
        logger.info("Combining production and consumption data into net load curve");
        
        // Create maps for efficient lookup by timestamp
        Map<LocalDateTime, Double> productionMap = production.stream()
            .collect(Collectors.toMap(LoadCurve::getStartedAt, LoadCurve::getValue, (v1, v2) -> v1));
        
        Map<LocalDateTime, Double> consumptionMap = consumption.stream()
            .collect(Collectors.toMap(LoadCurve::getStartedAt, LoadCurve::getValue, (v1, v2) -> v1));
        
        // Get all unique timestamps
        Set<LocalDateTime> allTimestamps = new HashSet<>();
        allTimestamps.addAll(productionMap.keySet());
        allTimestamps.addAll(consumptionMap.keySet());
        
        // Calculate net load for each timestamp
        List<LoadCurve> netLoadCurves = new ArrayList<>();
        String meteringPointCode = !production.isEmpty() ? production.get(0).getMeteringPointCode() : 
                                   !consumption.isEmpty() ? consumption.get(0).getMeteringPointCode() : "COMBINED";
        
        for (LocalDateTime timestamp : allTimestamps) {
            double productionValue = productionMap.getOrDefault(timestamp, 0.0);
            double consumptionValue = consumptionMap.getOrDefault(timestamp, 0.0);
            
            // Net load = consumption + production (production is already negative)
            double netValue = consumptionValue + productionValue;
            
            netLoadCurves.add(new LoadCurve(meteringPointCode, netValue, timestamp));
        }
        
        // Sort by timestamp
        netLoadCurves.sort(Comparator.comparing(LoadCurve::getStartedAt));
        
        logger.info("Combined {} production and {} consumption points into {} net load points", 
                    production.size(), consumption.size(), netLoadCurves.size());
        
        return netLoadCurves;
    }

    /**
     * Internal method to fetch time-series data from Leneda API
     */
    private List<LoadCurve> fetchTimeSeriesData(String meteringPointCode, String energyId, String apiKey,
                                                 LocalDateTime startDate, LocalDateTime endDate, 
                                                 String obisCode, boolean isProduction) {
        try {
            // Build URL with proper encoding using UriComponentsBuilder
            String baseUrl = BASE_URL.replace("{meteringPointCode}", meteringPointCode);
            
            String url = UriComponentsBuilder.fromUriString(baseUrl)
                    .queryParam("startDateTime", startDate.format(API_DATE_FORMATTER))
                    .queryParam("endDateTime", endDate.format(API_DATE_FORMATTER))
                    .queryParam("obisCode", obisCode)
                    .encode()
                    .toUriString();
            
            logger.info("Calling Leneda API: {}", url);
            logger.debug("Energy ID: {}, API Key present: {}", energyId, apiKey != null && !apiKey.isEmpty());
            
            // Set headers - use uppercase as per API documentation
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-API-KEY", apiKey);
            headers.set("X-ENERGY-ID", energyId);
            headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
            
            logger.debug("Request headers configured for authentication");
            
            HttpEntity<String> entity = new HttpEntity<>(headers);
            
            // Make API call
            ResponseEntity<LenedaApiResponse> response = restTemplate.exchange(
                url, 
                HttpMethod.GET, 
                entity, 
                LenedaApiResponse.class
            );
            
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return parseApiResponse(response.getBody(), meteringPointCode, isProduction);
            } else {
                logger.error("Unexpected response from Leneda API: {}", response.getStatusCode());
                throw new RuntimeException("Failed to fetch data from Leneda API: " + response.getStatusCode());
            }
            
        } catch (HttpClientErrorException e) {
            logger.error("Client error calling Leneda API: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            if (e.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                throw new RuntimeException("Authentication failed. Please verify your Energy ID and API Key are correct.", e);
            }
            throw new RuntimeException("Invalid request to Leneda API: " + e.getResponseBodyAsString(), e);
        } catch (HttpServerErrorException e) {
            logger.error("Server error from Leneda API: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new RuntimeException("Leneda API server error: " + e.getResponseBodyAsString(), e);
        } catch (ResourceAccessException e) {
            logger.error("Timeout or connection error calling Leneda API: {}", e.getMessage());
            throw new RuntimeException("Failed to connect to Leneda API: " + e.getMessage(), e);
        } catch (Exception e) {
            logger.error("Unexpected error calling Leneda API: {}", e.getMessage(), e);
            throw new RuntimeException("Unexpected error fetching data from Leneda API: " + e.getMessage(), e);
        }
    }

    /**
     * Parse the API response into LoadCurve objects
     */
    private List<LoadCurve> parseApiResponse(LenedaApiResponse response, String meteringPointCode, boolean isProduction) {
        if (response.getData() == null || response.getData().isEmpty()) {
            logger.warn("No data returned from Leneda API");
            return Collections.emptyList();
        }
        
        List<LoadCurve> loadCurves = new ArrayList<>();
        for (LenedaDataPoint dataPoint : response.getData()) {
            try {
                LocalDateTime timestamp = LocalDateTime.parse(dataPoint.getTimestamp(), DATE_FORMATTER);
                double value = dataPoint.getValue();
                
                // Production values should be negative
                if (isProduction && value > 0) {
                    value = -value;
                }
                
                loadCurves.add(new LoadCurve(meteringPointCode, value, timestamp));
            } catch (Exception e) {
                logger.warn("Failed to parse data point: {}", dataPoint, e);
            }
        }
        
        return loadCurves;
    }

    /**
     * DTO for Leneda API response
     */
    private static class LenedaApiResponse {
        private List<LenedaDataPoint> data;

        public List<LenedaDataPoint> getData() {
            return data;
        }

        public void setData(List<LenedaDataPoint> data) {
            this.data = data;
        }
    }

    /**
     * DTO for individual data points in Leneda API response
     */
    private static class LenedaDataPoint {
        private String timestamp;
        private double value;

        public String getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(String timestamp) {
            this.timestamp = timestamp;
        }

        public double getValue() {
            return value;
        }

        public void setValue(double value) {
            this.value = value;
        }
    }
}
