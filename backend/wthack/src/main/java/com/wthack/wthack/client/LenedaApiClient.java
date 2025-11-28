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
    private static final DateTimeFormatter RESPONSE_DATE_FORMATTER = DateTimeFormatter.ISO_DATE_TIME;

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
            @SuppressWarnings("rawtypes")
            ResponseEntity<Map> response = restTemplate.exchange(
                url, 
                HttpMethod.GET, 
                entity, 
                Map.class
            );
            
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                Object body = response.getBody();
                logger.info("Received response from Leneda API. Response type: {}", body.getClass().getName());
                
                // Check if response is a List (array) directly
                if (body instanceof List) {
                    logger.info("Response is a direct list/array");
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> dataList = (List<Map<String, Object>>) body;
                    return parseDataList(dataList, meteringPointCode, isProduction);
                }
                // Otherwise treat as Map
                else if (body instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> responseMap = (Map<String, Object>) body;
                    return parseApiResponseMap(responseMap, meteringPointCode, isProduction);
                } else {
                    logger.error("Unexpected response type: {}", body.getClass().getName());
                    throw new RuntimeException("Unexpected response format from Leneda API");
                }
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
     * Parse the API response Map into LoadCurve objects
     */
    @SuppressWarnings("unchecked")
    private List<LoadCurve> parseApiResponseMap(Map<String, Object> responseMap, String meteringPointCode, boolean isProduction) {
        if (responseMap == null) {
            logger.warn("Null response from Leneda API");
            return Collections.emptyList();
        }
        
        logger.info("Response keys: {}", responseMap.keySet());
        
        // Try different possible response structures
        Object dataObj = null;
        
        // Option 1: Response has an "items" field (Leneda API format)
        if (responseMap.containsKey("items")) {
            dataObj = responseMap.get("items");
        }
        // Option 2: Response has a "data" field
        else if (responseMap.containsKey("data")) {
            dataObj = responseMap.get("data");
        }
        // Option 3: Response has a "timeSeries" field
        else if (responseMap.containsKey("timeSeries")) {
            dataObj = responseMap.get("timeSeries");
        }
        // Option 4: Response has a "values" field
        else if (responseMap.containsKey("values")) {
            dataObj = responseMap.get("values");
        }
        // Option 5: Response has a "results" field
        else if (responseMap.containsKey("results")) {
            dataObj = responseMap.get("results");
        }
        // Option 6: The response itself might be the array (check if it has numeric keys)
        else {
            logger.warn("Unknown response structure. Available keys: {}", responseMap.keySet());
            logger.warn("Full response: {}", responseMap);
            return Collections.emptyList();
        }
        
        if (dataObj == null) {
            logger.warn("Data object is null");
            return Collections.emptyList();
        }
        
        if (!(dataObj instanceof List)) {
            logger.warn("Data field is not a list, it's a: {}", dataObj.getClass().getName());
            return Collections.emptyList();
        }
        
        List<Map<String, Object>> dataList = (List<Map<String, Object>>) dataObj;
        if (dataList.isEmpty()) {
            logger.warn("No data points returned from Leneda API");
            return Collections.emptyList();
        }
        
        logger.info("Found {} data points in response", dataList.size());
        
        return parseDataList(dataList, meteringPointCode, isProduction);
    }

    /**
     * Parse a list of data points into LoadCurve objects
     */
    private List<LoadCurve> parseDataList(List<Map<String, Object>> dataList, String meteringPointCode, boolean isProduction) {
        List<LoadCurve> loadCurves = new ArrayList<>();
        
        for (Map<String, Object> dataPoint : dataList) {
            try {
                // Try different field names for timestamp
                String timestampStr = null;
                if (dataPoint.containsKey("startedAt")) {
                    timestampStr = (String) dataPoint.get("startedAt");
                } else if (dataPoint.containsKey("timestamp")) {
                    timestampStr = (String) dataPoint.get("timestamp");
                } else if (dataPoint.containsKey("time")) {
                    timestampStr = (String) dataPoint.get("time");
                } else if (dataPoint.containsKey("dateTime")) {
                    timestampStr = (String) dataPoint.get("dateTime");
                }
                
                // Try different field names for value
                Object valueObj = null;
                if (dataPoint.containsKey("value")) {
                    valueObj = dataPoint.get("value");
                } else if (dataPoint.containsKey("energy")) {
                    valueObj = dataPoint.get("energy");
                } else if (dataPoint.containsKey("quantity")) {
                    valueObj = dataPoint.get("quantity");
                }
                
                if (timestampStr == null || valueObj == null) {
                    logger.warn("Missing timestamp or value in data point. Available keys: {}", dataPoint.keySet());
                    continue;
                }
                
                // Parse timestamp - handle various formats
                LocalDateTime timestamp;
                try {
                    // Remove 'Z' suffix and parse as local datetime
                    String cleanTimestamp = timestampStr.replace("Z", "");
                    timestamp = LocalDateTime.parse(cleanTimestamp);
                } catch (Exception e1) {
                    try {
                        timestamp = LocalDateTime.parse(timestampStr, RESPONSE_DATE_FORMATTER);
                    } catch (Exception e2) {
                        timestamp = LocalDateTime.parse(timestampStr, DATE_FORMATTER);
                    }
                }
                
                // Parse value - handle both Integer and Double
                double value;
                if (valueObj instanceof Number) {
                    value = ((Number) valueObj).doubleValue();
                } else {
                    value = Double.parseDouble(valueObj.toString());
                }
                
                // Production values should be negative
                if (isProduction && value > 0) {
                    value = -value;
                }
                
                loadCurves.add(new LoadCurve(meteringPointCode, value, timestamp));
            } catch (Exception e) {
                logger.warn("Failed to parse data point: {} - {}", dataPoint, e.getMessage());
            }
        }
        
        logger.info("Successfully parsed {} data points from Leneda API", loadCurves.size());
        return loadCurves;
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
                // Try multiple date formats to handle different API response formats
                LocalDateTime timestamp;
                try {
                    timestamp = LocalDateTime.parse(dataPoint.getTimestamp(), RESPONSE_DATE_FORMATTER);
                } catch (Exception e1) {
                    try {
                        timestamp = LocalDateTime.parse(dataPoint.getTimestamp(), DATE_FORMATTER);
                    } catch (Exception e2) {
                        // Try ISO instant format and convert to LocalDateTime
                        timestamp = LocalDateTime.parse(dataPoint.getTimestamp().replace("Z", ""));
                    }
                }
                
                double value = dataPoint.getValue();
                
                // Production values should be negative
                if (isProduction && value > 0) {
                    value = -value;
                }
                
                loadCurves.add(new LoadCurve(meteringPointCode, value, timestamp));
            } catch (Exception e) {
                logger.warn("Failed to parse data point: {} - {}", dataPoint, e.getMessage());
            }
        }
        
        logger.info("Successfully parsed {} data points", loadCurves.size());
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
