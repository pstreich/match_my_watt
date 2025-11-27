package com.wthack.wthack.controller;

import com.wthack.wthack.model.User;
import com.wthack.wthack.repository.UserRepository;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
// no additional imports needed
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
	private final DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

	public Controller(UserRepository userRepository) {
		this.userRepository = userRepository;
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

	private Map<String, Object> toDto(User u) {
		List<Map<String, Object>> cons = new ArrayList<>();
		if (u.getConsumptionEntries() != null) {
			cons = u.getConsumptionEntries().stream().map(e -> {
				Map<String, Object> m = new HashMap<>();
				m.put("value", e.getValue());
				m.put("startedAt", e.getStartedAt() == null ? null : e.getStartedAt().format(fmt));
				return m;
			}).collect(Collectors.toList());
		}

		List<Map<String, Object>> prod = new ArrayList<>();
		if (u.getProductionEntries() != null) {
			prod = u.getProductionEntries().stream().map(e -> {
				Map<String, Object> m = new HashMap<>();
				m.put("value", e.getValue());
				m.put("startedAt", e.getStartedAt() == null ? null : e.getStartedAt().format(fmt));
				return m;
			}).collect(Collectors.toList());
		}

		// Build chart data in Chart.js format (labels + datasets)
		// Build labels as full month names (January, February, ...)
		Map<String, Object> consumptionChart = new HashMap<>();
		Map<String, Object> productionChart = new HashMap<>();

		List<String> consLabels = new ArrayList<>();
		List<Number> consData = new ArrayList<>();
		if (u.getConsumptionEntries() != null) {
			for (var e : u.getConsumptionEntries()) {
				if (e.getStartedAt() != null) {
					consLabels.add(e.getStartedAt().getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH));
				} else {
					consLabels.add("");
				}
				consData.add(e.getValue());
			}
		}

		List<String> prodLabels = new ArrayList<>();
		List<Number> prodData = new ArrayList<>();
		if (u.getProductionEntries() != null) {
			for (var e : u.getProductionEntries()) {
				if (e.getStartedAt() != null) {
					prodLabels.add(e.getStartedAt().getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH));
				} else {
					prodLabels.add("");
				}
				prodData.add(e.getValue());
			}
		}

		consumptionChart.put("labels", consLabels);
		Map<String, Object> consDataset = new HashMap<>();
		consDataset.put("label", "Consumption 2025");
		consDataset.put("data", consData);
		consDataset.put("backgroundColor", "#f87979");
		consumptionChart.put("datasets", List.of(consDataset));

		productionChart.put("labels", prodLabels);
		Map<String, Object> prodDataset = new HashMap<>();
		prodDataset.put("label", "Production 2025");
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
		dto.put("pricePerKwh", u.getPricePerKwh());
		dto.put("consumptionLoadCurve", u.getConsumptionLoadCurve());
		dto.put("productionLoadCurve", u.getProductionLoadCurve());
		dto.put("consumptionEntries", cons);
		dto.put("productionEntries", prod);
		dto.put("consumptionChart", consumptionChart);
		dto.put("productionChart", productionChart);
		return dto;
	}
}
