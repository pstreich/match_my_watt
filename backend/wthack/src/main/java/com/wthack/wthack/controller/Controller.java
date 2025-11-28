package com.wthack.wthack.controller;

import com.wthack.wthack.model.User;
import com.wthack.wthack.model.LoadCurve;
import com.wthack.wthack.model.PricingConstants;
import com.wthack.wthack.repository.UserRepository;
import com.wthack.wthack.service.LoadCurveService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class Controller {

	private final UserRepository userRepository;
	private final LoadCurveService loadCurveService;
	private final DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

	public Controller(UserRepository userRepository, LoadCurveService loadCurveService) {
		this.userRepository = userRepository;
		this.loadCurveService = loadCurveService;
	}

	// Return simple DTOs so frontend reliably receives loadcurve arrays
	@GetMapping("/profiles")
	public List<Map<String, Object>> profiles() {
		return userRepository.findAll().stream().map(this::toDto).collect(Collectors.toList());
	}

	@GetMapping("/profiles/{id}")
	public Map<String, Object> profile(@PathVariable Long id) {
		return userRepository.findById(id).map(this::toDto).orElse(Map.of());
	}

	/**
	 * Upload load curve data from CSV
	 * POST /api/users/{userId}/load-curves/csv
	 */
	@PostMapping("/users/{userId}/load-curves/csv")
	public ResponseEntity<Map<String, Object>> uploadCsvLoadCurve(
			@PathVariable Long userId,
			@RequestBody Map<String, String> request) {
		try {
			String csvContent = request.get("csvContent");
			String meteringPointNumber = request.get("meteringPointNumber");

			if (csvContent == null || csvContent.trim().isEmpty()) {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Error", "CSV content is required", List.of("csvContent cannot be empty")));
			}

			if (meteringPointNumber == null || meteringPointNumber.trim().isEmpty()) {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Error", "Metering point number is required", List.of("meteringPointNumber cannot be empty")));
			}

			loadCurveService.importFromCsv(userId, csvContent, meteringPointNumber);

			Map<String, Object> response = new HashMap<>();
			response.put("success", true);
			response.put("message", "Load curve data imported successfully");
			return ResponseEntity.ok(response);

		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest()
					.body(createErrorResponse("Validation Error", e.getMessage(), List.of(e.getMessage())));
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(createErrorResponse("Error", "Failed to import load curve data", List.of(e.getMessage())));
		}
	}

	/**
	 * Upload load curve data from Leneda API
	 * POST /api/users/{userId}/load-curves/leneda
	 */
	@PostMapping("/users/{userId}/load-curves/leneda")
	public ResponseEntity<Map<String, Object>> uploadLenedaLoadCurve(
			@PathVariable Long userId,
			@RequestBody Map<String, String> request) {
		try {
			String energyId = request.get("energyId");
			String apiKey = request.get("apiKey");
			String productionMeteringPoint = request.get("productionMeteringPoint");
			String consumptionMeteringPoint = request.get("consumptionMeteringPoint");

			// Validate required fields
			List<String> errors = new ArrayList<>();
			if (energyId == null || energyId.trim().isEmpty()) {
				errors.add("energyId is required");
			}
			if (apiKey == null || apiKey.trim().isEmpty()) {
				errors.add("apiKey is required");
			}
			if (productionMeteringPoint == null || productionMeteringPoint.trim().isEmpty()) {
				errors.add("productionMeteringPoint is required");
			}
			if (consumptionMeteringPoint == null || consumptionMeteringPoint.trim().isEmpty()) {
				errors.add("consumptionMeteringPoint is required");
			}

			if (!errors.isEmpty()) {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", "Missing required fields", errors));
			}

			loadCurveService.importFromLeneda(userId, energyId, apiKey, 
					productionMeteringPoint, consumptionMeteringPoint);

			Map<String, Object> response = new HashMap<>();
			response.put("success", true);
			response.put("message", "Load curve data imported from Leneda successfully");
			return ResponseEntity.ok(response);

		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest()
					.body(createErrorResponse("Validation Error", e.getMessage(), List.of(e.getMessage())));
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(createErrorResponse("API Error", "Failed to fetch data from Leneda", List.of(e.getMessage())));
		}
	}

	/**
	 * Get load curve data for a user
	 * GET /api/users/{userId}/load-curves
	 */
	@GetMapping("/users/{userId}/load-curves")
	public ResponseEntity<Map<String, Object>> getLoadCurves(@PathVariable Long userId) {
		try {
			List<LoadCurve> loadCurves = loadCurveService.getLoadCurve(userId);

			Map<String, Object> response = new HashMap<>();
			response.put("userId", userId);
			response.put("loadCurves", loadCurves);
			response.put("count", loadCurves.size());

			return ResponseEntity.ok(response);

		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(createErrorResponse("Error", "Failed to retrieve load curve data", List.of(e.getMessage())));
		}
	}

	/**
	 * Helper method to create error response
	 */
	private Map<String, Object> createErrorResponse(String error, String message, List<String> details) {
		Map<String, Object> response = new HashMap<>();
		response.put("error", error);
		response.put("message", message);
		response.put("details", details);
		return response;
	}

	private Map<String, Object> toDto(User u) {
		// Convert net load curves to separate consumption and production for backward compatibility
		List<Map<String, Object>> cons = new ArrayList<>();
		List<Map<String, Object>> prod = new ArrayList<>();
		
		if (u.getNetLoadCurves() != null) {
			for (LoadCurve lc : u.getNetLoadCurves()) {
				Map<String, Object> m = new HashMap<>();
				m.put("value", Math.abs(lc.getValue()));
				m.put("startedAt", lc.getStartedAt() == null ? null : lc.getStartedAt().format(fmt));
				
				// Positive net energy = consumption, Negative net energy = production
				if (lc.getValue() >= 0) {
					cons.add(m);
				} else {
					prod.add(m);
				}
			}
		}

		// Build chart data in Chart.js format (labels + datasets)
		Map<String, Object> consumptionChart = new HashMap<>();
		Map<String, Object> productionChart = new HashMap<>();

		List<String> consLabels = new ArrayList<>();
		List<Number> consData = new ArrayList<>();
		List<String> prodLabels = new ArrayList<>();
		List<Number> prodData = new ArrayList<>();
		
		if (u.getNetLoadCurves() != null) {
			for (LoadCurve lc : u.getNetLoadCurves()) {
				if (lc.getStartedAt() != null) {
					String monthName = lc.getStartedAt().getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
					
					// Positive = consumption, Negative = production
					if (lc.getValue() >= 0) {
						consLabels.add(monthName);
						consData.add(lc.getValue());
					} else {
						prodLabels.add(monthName);
						prodData.add(Math.abs(lc.getValue()));
					}
				}
			}
		}

		consumptionChart.put("labels", consLabels);
		Map<String, Object> consDataset = new HashMap<>();
		consDataset.put("label", "Net Consumption 2025");
		consDataset.put("data", consData);
		consDataset.put("backgroundColor", "#f87979");
		consumptionChart.put("datasets", List.of(consDataset));

		productionChart.put("labels", prodLabels);
		Map<String, Object> prodDataset = new HashMap<>();
		prodDataset.put("label", "Net Production 2025");
		prodDataset.put("data", prodData);
		prodDataset.put("backgroundColor", "#10b981");
		productionChart.put("datasets", List.of(prodDataset));

		Map<String, Object> dto = new HashMap<>();
		dto.put("id", u.getId());
		dto.put("name", u.getName());
		dto.put("age", u.getAge());
		dto.put("energy", u.getEnergy());
		dto.put("district", u.getDistrict());
		dto.put("photoUrl", u.getPhotoUrl());
		dto.put("pricePerKwh", PricingConstants.CONSUMPTION_PRICE_PER_KWH);
		dto.put("meteringPointCode", u.getMeteringPointCode());
		dto.put("netLoadCurves", u.getNetLoadCurves());
		dto.put("consumptionEntries", cons);
		dto.put("productionEntries", prod);
		dto.put("consumptionChart", consumptionChart);
		dto.put("productionChart", productionChart);
		return dto;
	}
}
