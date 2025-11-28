package com.wthack.wthack.controller;

import com.wthack.wthack.model.User;
import com.wthack.wthack.model.LoadCurve;
import com.wthack.wthack.model.PricingConstants;
import com.wthack.wthack.model.SharingGroup;
import com.wthack.wthack.model.ChatMessage;
import com.wthack.wthack.repository.UserRepository;
import com.wthack.wthack.service.LoadCurveService;
import com.wthack.wthack.service.MatchingService;
import com.wthack.wthack.service.SharingGroupService;
import com.wthack.wthack.service.ChatService;
import com.wthack.wthack.dto.PartnerMatch;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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
	private final MatchingService matchingService;
	private final SharingGroupService sharingGroupService;
	private final ChatService chatService;
	private final DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

	public Controller(UserRepository userRepository, LoadCurveService loadCurveService, 
					  MatchingService matchingService, SharingGroupService sharingGroupService,
					  ChatService chatService) {
		this.userRepository = userRepository;
		this.loadCurveService = loadCurveService;
		this.matchingService = matchingService;
		this.sharingGroupService = sharingGroupService;
		this.chatService = chatService;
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
	 * Get potential sharing partners for a user
	 * GET /api/users/{userId}/potential-partners
	 * 
	 * Supports pagination with page and size query parameters
	 */
	@GetMapping("/users/{userId}/potential-partners")
	public ResponseEntity<Map<String, Object>> getPotentialPartners(
			@PathVariable Long userId,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		try {
			// Validate user exists
			if (!userRepository.existsById(userId)) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body(createErrorResponse("Not Found", "User not found", List.of("User with ID " + userId + " does not exist")));
			}

			// Get all potential partners
			List<PartnerMatch> allMatches = matchingService.findPotentialPartners(userId);

			// Check if user has no load curve data
			User user = userRepository.findById(userId).orElseThrow();
			if (user.getNetLoadCurves() == null || user.getNetLoadCurves().isEmpty()) {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("No Data", "User has no load curve data", 
								List.of("Please upload load curve data before searching for partners")));
			}

			// Check if no partners found
			if (allMatches.isEmpty()) {
				Map<String, Object> response = new HashMap<>();
				response.put("userId", userId);
				response.put("matches", List.of());
				response.put("totalMatches", 0);
				response.put("page", page);
				response.put("size", size);
				response.put("totalPages", 0);
				response.put("message", "No potential partners found in your district");
				return ResponseEntity.ok(response);
			}

			// Apply pagination
			int totalMatches = allMatches.size();
			int totalPages = (int) Math.ceil((double) totalMatches / size);
			int startIndex = page * size;
			int endIndex = Math.min(startIndex + size, totalMatches);

			List<PartnerMatch> paginatedMatches = allMatches.subList(startIndex, endIndex);

			// Convert to DTOs
			List<Map<String, Object>> matchDtos = paginatedMatches.stream()
					.map(this::partnerMatchToDto)
					.collect(Collectors.toList());

			Map<String, Object> response = new HashMap<>();
			response.put("userId", userId);
			response.put("matches", matchDtos);
			response.put("totalMatches", totalMatches);
			response.put("page", page);
			response.put("size", size);
			response.put("totalPages", totalPages);

			return ResponseEntity.ok(response);

		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest()
					.body(createErrorResponse("Validation Error", e.getMessage(), List.of(e.getMessage())));
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(createErrorResponse("Error", "Failed to find potential partners", List.of(e.getMessage())));
		}
	}

	/**
	 * Propose a sharing group between two users
	 * POST /api/sharing-groups/propose
	 * 
	 * Requirements: 5.1, 5.2
	 */
	@PostMapping("/sharing-groups/propose")
	public ResponseEntity<Map<String, Object>> proposeGroup(@RequestBody Map<String, Long> request) {
		try {
			Long requesterId = request.get("requesterId");
			Long partnerId = request.get("partnerId");

			// Validate required fields
			if (requesterId == null) {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", "Requester ID is required", 
								List.of("requesterId cannot be null")));
			}
			if (partnerId == null) {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", "Partner ID is required", 
								List.of("partnerId cannot be null")));
			}

			// Authorization check: ensure the requester exists
			if (!userRepository.existsById(requesterId)) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN)
						.body(createErrorResponse("Authorization Error", "Requester not found", 
								List.of("User with ID " + requesterId + " does not exist")));
			}

			SharingGroup sharingGroup = sharingGroupService.proposeGroup(requesterId, partnerId);

			Map<String, Object> response = new HashMap<>();
			response.put("success", true);
			response.put("message", "Sharing group proposal created successfully");
			response.put("sharingGroup", sharingGroupToDto(sharingGroup));

			return ResponseEntity.status(HttpStatus.CREATED).body(response);

		} catch (IllegalArgumentException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT)
					.body(createErrorResponse("Validation Error", e.getMessage(), List.of(e.getMessage())));
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(createErrorResponse("Error", "Failed to create sharing group proposal", 
							List.of(e.getMessage())));
		}
	}

	/**
	 * Accept a sharing group proposal
	 * POST /api/sharing-groups/{groupId}/accept
	 * 
	 * Requirements: 6.1, 6.2
	 */
	@PostMapping("/sharing-groups/{groupId}/accept")
	public ResponseEntity<Map<String, Object>> acceptProposal(
			@PathVariable Long groupId,
			@RequestBody Map<String, Long> request) {
		try {
			Long userId = request.get("userId");

			// Validate required fields
			if (userId == null) {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", "User ID is required", 
								List.of("userId cannot be null")));
			}

			// Authorization check: ensure the user exists
			if (!userRepository.existsById(userId)) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN)
						.body(createErrorResponse("Authorization Error", "User not found", 
								List.of("User with ID " + userId + " does not exist")));
			}

			SharingGroup sharingGroup = sharingGroupService.acceptProposal(groupId, userId);

			Map<String, Object> response = new HashMap<>();
			response.put("success", true);
			response.put("message", "Sharing group proposal accepted successfully");
			response.put("sharingGroup", sharingGroupToDto(sharingGroup));

			return ResponseEntity.ok(response);

		} catch (IllegalArgumentException e) {
			// Check if it's a not found error or authorization error
			if (e.getMessage().contains("not found")) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body(createErrorResponse("Not Found", e.getMessage(), List.of(e.getMessage())));
			} else if (e.getMessage().contains("not part of")) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN)
						.body(createErrorResponse("Authorization Error", e.getMessage(), List.of(e.getMessage())));
			} else {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", e.getMessage(), List.of(e.getMessage())));
			}
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(createErrorResponse("Error", "Failed to accept sharing group proposal", 
							List.of(e.getMessage())));
		}
	}

	/**
	 * Reject a sharing group proposal
	 * POST /api/sharing-groups/{groupId}/reject
	 * 
	 * Requirements: 6.4, 6.5
	 */
	@PostMapping("/sharing-groups/{groupId}/reject")
	public ResponseEntity<Map<String, Object>> rejectProposal(
			@PathVariable Long groupId,
			@RequestBody Map<String, Long> request) {
		try {
			Long userId = request.get("userId");

			// Validate required fields
			if (userId == null) {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", "User ID is required", 
								List.of("userId cannot be null")));
			}

			// Authorization check: ensure the user exists
			if (!userRepository.existsById(userId)) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN)
						.body(createErrorResponse("Authorization Error", "User not found", 
								List.of("User with ID " + userId + " does not exist")));
			}

			sharingGroupService.rejectProposal(groupId, userId);

			Map<String, Object> response = new HashMap<>();
			response.put("success", true);
			response.put("message", "Sharing group proposal rejected successfully");

			return ResponseEntity.ok(response);

		} catch (IllegalArgumentException e) {
			// Check if it's a not found error or authorization error
			if (e.getMessage().contains("not found")) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body(createErrorResponse("Not Found", e.getMessage(), List.of(e.getMessage())));
			} else if (e.getMessage().contains("not part of")) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN)
						.body(createErrorResponse("Authorization Error", e.getMessage(), List.of(e.getMessage())));
			} else {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", e.getMessage(), List.of(e.getMessage())));
			}
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(createErrorResponse("Error", "Failed to reject sharing group proposal", 
							List.of(e.getMessage())));
		}
	}

	/**
	 * Get matched connections for a user
	 * GET /api/users/{userId}/matched-connections
	 * 
	 * Requirements: 7.1
	 */
	@GetMapping("/users/{userId}/matched-connections")
	public ResponseEntity<Map<String, Object>> getMatchedConnections(@PathVariable Long userId) {
		try {
			// Authorization check: ensure the user exists
			if (!userRepository.existsById(userId)) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body(createErrorResponse("Not Found", "User not found", 
								List.of("User with ID " + userId + " does not exist")));
			}

			List<SharingGroup> matchedGroups = sharingGroupService.getMatchedConnections(userId);

			// Convert to DTOs
			List<Map<String, Object>> groupDtos = matchedGroups.stream()
					.map(this::sharingGroupToDto)
					.collect(Collectors.toList());

			Map<String, Object> response = new HashMap<>();
			response.put("userId", userId);
			response.put("matchedConnections", groupDtos);
			response.put("count", groupDtos.size());

			return ResponseEntity.ok(response);

		} catch (IllegalArgumentException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(createErrorResponse("Not Found", e.getMessage(), List.of(e.getMessage())));
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(createErrorResponse("Error", "Failed to retrieve matched connections", 
							List.of(e.getMessage())));
		}
	}

	/**
	 * Get pending requests for a user
	 * GET /api/users/{userId}/pending-requests
	 * 
	 * Requirements: 5.1, 5.2
	 */
	@GetMapping("/users/{userId}/pending-requests")
	public ResponseEntity<Map<String, Object>> getPendingRequests(@PathVariable Long userId) {
		try {
			// Authorization check: ensure the user exists
			if (!userRepository.existsById(userId)) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body(createErrorResponse("Not Found", "User not found", 
								List.of("User with ID " + userId + " does not exist")));
			}

			List<SharingGroup> pendingGroups = sharingGroupService.getPendingRequests(userId);

			// Convert to DTOs
			List<Map<String, Object>> groupDtos = pendingGroups.stream()
					.map(this::sharingGroupToDto)
					.collect(Collectors.toList());

			Map<String, Object> response = new HashMap<>();
			response.put("userId", userId);
			response.put("pendingRequests", groupDtos);
			response.put("count", groupDtos.size());

			return ResponseEntity.ok(response);

		} catch (IllegalArgumentException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(createErrorResponse("Not Found", e.getMessage(), List.of(e.getMessage())));
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(createErrorResponse("Error", "Failed to retrieve pending requests", 
							List.of(e.getMessage())));
		}
	}

	/**
	 * Send a chat message to a sharing group
	 * POST /api/sharing-groups/{groupId}/chat
	 * 
	 * Requirements: 10.1, 10.2, 10.3
	 */
	@PostMapping("/sharing-groups/{groupId}/chat")
	public ResponseEntity<Map<String, Object>> sendChatMessage(
			@PathVariable Long groupId,
			@RequestBody Map<String, Object> request) {
		try {
			Long senderId = request.get("senderId") != null ? 
					((Number) request.get("senderId")).longValue() : null;
			String messageText = (String) request.get("messageText");

			// Validate required fields
			if (senderId == null) {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", "Sender ID is required", 
								List.of("senderId cannot be null")));
			}
			if (messageText == null || messageText.trim().isEmpty()) {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", "Message text is required", 
								List.of("messageText cannot be empty")));
			}

			// Authorization check: ensure the sender exists
			if (!userRepository.existsById(senderId)) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN)
						.body(createErrorResponse("Authorization Error", "Sender not found", 
								List.of("User with ID " + senderId + " does not exist")));
			}

			ChatMessage chatMessage = chatService.sendMessage(groupId, senderId, messageText);

			Map<String, Object> response = new HashMap<>();
			response.put("success", true);
			response.put("message", "Chat message sent successfully");
			response.put("chatMessage", chatMessageToDto(chatMessage));

			return ResponseEntity.status(HttpStatus.CREATED).body(response);

		} catch (IllegalArgumentException e) {
			// Check if it's a not found error or authorization error
			if (e.getMessage().contains("not found")) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body(createErrorResponse("Not Found", e.getMessage(), List.of(e.getMessage())));
			} else if (e.getMessage().contains("not part of") || e.getMessage().contains("only enabled")) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN)
						.body(createErrorResponse("Authorization Error", e.getMessage(), List.of(e.getMessage())));
			} else {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", e.getMessage(), List.of(e.getMessage())));
			}
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(createErrorResponse("Error", "Failed to send chat message", 
							List.of(e.getMessage())));
		}
	}

	/**
	 * Get chat messages for a sharing group
	 * GET /api/sharing-groups/{groupId}/chat
	 * 
	 * Requirements: 10.1, 10.2, 10.3
	 */
	@GetMapping("/sharing-groups/{groupId}/chat")
	public ResponseEntity<Map<String, Object>> getChatMessages(
			@PathVariable Long groupId,
			@RequestParam Long requesterId) {
		try {
			// Validate required fields
			if (requesterId == null) {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", "Requester ID is required", 
								List.of("requesterId query parameter is required")));
			}

			// Authorization check: ensure the requester exists
			if (!userRepository.existsById(requesterId)) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN)
						.body(createErrorResponse("Authorization Error", "Requester not found", 
								List.of("User with ID " + requesterId + " does not exist")));
			}

			List<ChatMessage> messages = chatService.getMessages(groupId, requesterId);

			// Convert to DTOs
			List<Map<String, Object>> messageDtos = messages.stream()
					.map(this::chatMessageToDto)
					.collect(Collectors.toList());

			Map<String, Object> response = new HashMap<>();
			response.put("groupId", groupId);
			response.put("messages", messageDtos);
			response.put("count", messageDtos.size());

			return ResponseEntity.ok(response);

		} catch (IllegalArgumentException e) {
			// Check if it's a not found error or authorization error
			if (e.getMessage().contains("not found")) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body(createErrorResponse("Not Found", e.getMessage(), List.of(e.getMessage())));
			} else if (e.getMessage().contains("not part of")) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN)
						.body(createErrorResponse("Authorization Error", e.getMessage(), List.of(e.getMessage())));
			} else {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", e.getMessage(), List.of(e.getMessage())));
			}
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(createErrorResponse("Error", "Failed to retrieve chat messages", 
							List.of(e.getMessage())));
		}
	}

	/**
	 * Reject a sharing group proposal from the chat interface
	 * POST /api/sharing-groups/{groupId}/reject-from-chat
	 * 
	 * Requirements: 11.1, 11.2
	 */
	@PostMapping("/sharing-groups/{groupId}/reject-from-chat")
	public ResponseEntity<Map<String, Object>> rejectFromChat(
			@PathVariable Long groupId,
			@RequestBody Map<String, Long> request) {
		try {
			Long userId = request.get("userId");

			// Validate required fields
			if (userId == null) {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", "User ID is required", 
								List.of("userId cannot be null")));
			}

			// Authorization check: ensure the user exists
			if (!userRepository.existsById(userId)) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN)
						.body(createErrorResponse("Authorization Error", "User not found", 
								List.of("User with ID " + userId + " does not exist")));
			}

			chatService.rejectFromChat(groupId, userId);

			Map<String, Object> response = new HashMap<>();
			response.put("success", true);
			response.put("message", "Sharing group proposal rejected from chat successfully");

			return ResponseEntity.ok(response);

		} catch (IllegalArgumentException e) {
			// Check if it's a not found error or authorization error
			if (e.getMessage().contains("not found")) {
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
						.body(createErrorResponse("Not Found", e.getMessage(), List.of(e.getMessage())));
			} else if (e.getMessage().contains("not part of")) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN)
						.body(createErrorResponse("Authorization Error", e.getMessage(), List.of(e.getMessage())));
			} else {
				return ResponseEntity.badRequest()
						.body(createErrorResponse("Validation Error", e.getMessage(), List.of(e.getMessage())));
			}
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(createErrorResponse("Error", "Failed to reject sharing group from chat", 
							List.of(e.getMessage())));
		}
	}

	/**
	 * Update user profile (Green Coin settings for companies)
	 * PUT /api/users/{userId}/profile
	 * 
	 * Requirements: 13.1, 13.2, 13.3, 13.4
	 */
	@PostMapping("/users/{userId}/profile")
	public ResponseEntity<Map<String, Object>> updateUserProfile(
			@PathVariable Long userId,
			@RequestBody Map<String, Object> request) {
		try {
			// Validate user exists
			User user = userRepository.findById(userId)
					.orElseThrow(() -> new IllegalArgumentException("User with ID " + userId + " not found"));

			// Update Green Coin settings if provided (only for companies)
			if (request.containsKey("greenCoinRatePerKwh")) {
				Object rateObj = request.get("greenCoinRatePerKwh");
				
				// Handle null value (clearing the rate)
				if (rateObj == null) {
					user.setGreenCoinRatePerKwh(null);
				} else {
					Double rate = null;
					if (rateObj instanceof Number) {
						rate = ((Number) rateObj).doubleValue();
					} else if (rateObj instanceof String) {
						try {
							rate = Double.parseDouble((String) rateObj);
						} catch (NumberFormatException e) {
							return ResponseEntity.badRequest()
									.body(createErrorResponse("Validation Error", 
											"Green Coin rate must be a valid number", 
											List.of("Invalid number format for greenCoinRatePerKwh")));
						}
					}
					
					// Validate rate is positive
					if (rate != null && rate <= 0) {
						return ResponseEntity.badRequest()
								.body(createErrorResponse("Validation Error", 
										"Green Coin rate must be a positive number", 
										List.of("greenCoinRatePerKwh must be greater than 0")));
					}
					
					user.setGreenCoinRatePerKwh(rate);
				}
			}

			if (request.containsKey("greenCoinPromotionalText")) {
				String promoText = (String) request.get("greenCoinPromotionalText");
				
				// Validate max length of 500 characters
				if (promoText != null && promoText.length() > 500) {
					return ResponseEntity.badRequest()
							.body(createErrorResponse("Validation Error", 
									"Promotional text exceeds maximum length", 
									List.of("greenCoinPromotionalText must be 500 characters or less")));
				}
				
				user.setGreenCoinPromotionalText(promoText);
			}

			// Update pricing configuration
			if (request.containsKey("buyingPricePerKwh")) {
				Object priceObj = request.get("buyingPricePerKwh");
				if (priceObj != null) {
					Double price = priceObj instanceof Number ? ((Number) priceObj).doubleValue() : null;
					if (price != null && price <= 0) {
						return ResponseEntity.badRequest()
								.body(createErrorResponse("Validation Error", 
										"Buying price must be positive", 
										List.of("buyingPricePerKwh must be greater than 0")));
					}
					user.setBuyingPricePerKwh(price);
				} else {
					user.setBuyingPricePerKwh(null);
				}
			}

			if (request.containsKey("sellingPricePerKwh")) {
				Object priceObj = request.get("sellingPricePerKwh");
				if (priceObj != null) {
					Double price = priceObj instanceof Number ? ((Number) priceObj).doubleValue() : null;
					if (price != null && price < 0) {
						return ResponseEntity.badRequest()
								.body(createErrorResponse("Validation Error", 
										"Selling price cannot be negative", 
										List.of("sellingPricePerKwh must be 0 or greater")));
					}
					user.setSellingPricePerKwh(price);
				} else {
					user.setSellingPricePerKwh(null);
				}
			}

			if (request.containsKey("sharingPricePerKwh")) {
				Object priceObj = request.get("sharingPricePerKwh");
				if (priceObj != null) {
					Double price = priceObj instanceof Number ? ((Number) priceObj).doubleValue() : null;
					if (price != null && price < 0) {
						return ResponseEntity.badRequest()
								.body(createErrorResponse("Validation Error", 
										"Sharing price cannot be negative", 
										List.of("sharingPricePerKwh must be 0 or greater")));
					}
					user.setSharingPricePerKwh(price);
				} else {
					user.setSharingPricePerKwh(null);
				}
			}

			// Save updated user
			User savedUser = userRepository.save(user);

			Map<String, Object> response = new HashMap<>();
			response.put("success", true);
			response.put("message", "User profile updated successfully");
			response.put("user", toDto(savedUser));

			return ResponseEntity.ok(response);

		} catch (IllegalArgumentException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(createErrorResponse("Not Found", e.getMessage(), List.of(e.getMessage())));
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(createErrorResponse("Error", "Failed to update user profile", 
							List.of(e.getMessage())));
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

	/**
	 * Convert SharingGroup to DTO for JSON response
	 */
	private Map<String, Object> sharingGroupToDto(SharingGroup group) {
		Map<String, Object> dto = new HashMap<>();
		
		dto.put("id", group.getId());
		dto.put("status", group.getStatus().toString());
		dto.put("createdAt", group.getCreatedAt() == null ? null : group.getCreatedAt().format(fmt));
		dto.put("matchedAt", group.getMatchedAt() == null ? null : group.getMatchedAt().format(fmt));
		
		// User information
		Map<String, Object> user1Dto = new HashMap<>();
		user1Dto.put("id", group.getUser1().getId());
		user1Dto.put("name", group.getUser1().getName());
		user1Dto.put("district", group.getUser1().getDistrict());
		user1Dto.put("photoUrl", group.getUser1().getPhotoUrl());
		user1Dto.put("userType", group.getUser1().getUserType() != null ? group.getUser1().getUserType().toString() : "PRIVATE");
		
		Map<String, Object> user2Dto = new HashMap<>();
		user2Dto.put("id", group.getUser2().getId());
		user2Dto.put("name", group.getUser2().getName());
		user2Dto.put("district", group.getUser2().getDistrict());
		user2Dto.put("photoUrl", group.getUser2().getPhotoUrl());
		user2Dto.put("userType", group.getUser2().getUserType() != null ? group.getUser2().getUserType().toString() : "PRIVATE");
		
		dto.put("user1", user1Dto);
		dto.put("user2", user2Dto);
		
		// Projected benefits
		dto.put("projectedShareableKwh", group.getProjectedShareableKwh());
		dto.put("projectedSavingsUser1", group.getProjectedSavingsUser1());
		dto.put("projectedSavingsUser2", group.getProjectedSavingsUser2());
		
		// Shared load curves
		dto.put("sharedLoadCurves", loadCurvesToDto(group.getSharedLoadCurves()));
		
		return dto;
	}

	/**
	 * Convert PartnerMatch to DTO for JSON response
	 */
	private Map<String, Object> partnerMatchToDto(PartnerMatch match) {
		Map<String, Object> dto = new HashMap<>();
		
		// Partner basic info
		User partner = match.getPartner();
		Map<String, Object> partnerDto = new HashMap<>();
		partnerDto.put("id", partner.getId());
		partnerDto.put("name", partner.getName());
		partnerDto.put("age", partner.getAge());
		partnerDto.put("district", partner.getDistrict());
		partnerDto.put("photoUrl", partner.getPhotoUrl());
		partnerDto.put("meteringPointCode", partner.getMeteringPointCode());
		partnerDto.put("userType", partner.getUserType() != null ? partner.getUserType().toString() : "PRIVATE");
		
		dto.put("partner", partnerDto);
		dto.put("shareableEnergyKwh", match.getShareableEnergyKwh());
		dto.put("requesterSavings", match.getRequesterSavings());
		dto.put("partnerSavings", match.getPartnerSavings());
		dto.put("hasPendingRequest", match.isHasPendingRequest());
		
		// Green Coin information (if applicable)
		dto.put("greenCoinsEarned", match.getGreenCoinsEarned());
		dto.put("greenCoinRate", match.getGreenCoinRate());
		dto.put("greenCoinPromotionalText", match.getGreenCoinPromotionalText());
		
		// Directional energy flow
		dto.put("energyReceivedFromPartner", match.getEnergyReceivedFromPartner());
		dto.put("energySoldToPartner", match.getEnergySoldToPartner());
		
		// Convert load curves to simple format
		dto.put("requesterPotentialCurve", loadCurvesToDto(match.getRequesterPotentialCurve()));
		dto.put("partnerPotentialCurve", loadCurvesToDto(match.getPartnerPotentialCurve()));
		
		return dto;
	}

	/**
	 * Convert load curves to DTO format
	 */
	private List<Map<String, Object>> loadCurvesToDto(List<LoadCurve> curves) {
		if (curves == null) {
			return List.of();
		}
		
		return curves.stream().map(lc -> {
			Map<String, Object> curveDto = new HashMap<>();
			curveDto.put("meteringPointCode", lc.getMeteringPointCode());
			curveDto.put("value", lc.getValue());
			curveDto.put("startedAt", lc.getStartedAt() == null ? null : lc.getStartedAt().format(fmt));
			return curveDto;
		}).collect(Collectors.toList());
	}

	/**
	 * Convert ChatMessage to DTO for JSON response
	 */
	private Map<String, Object> chatMessageToDto(ChatMessage message) {
		Map<String, Object> dto = new HashMap<>();
		
		dto.put("id", message.getId());
		dto.put("messageText", message.getMessageText());
		dto.put("sentAt", message.getSentAt() == null ? null : message.getSentAt().format(fmt));
		dto.put("read", message.isRead());
		
		// Sender information
		Map<String, Object> senderDto = new HashMap<>();
		senderDto.put("id", message.getSender().getId());
		senderDto.put("name", message.getSender().getName());
		senderDto.put("photoUrl", message.getSender().getPhotoUrl());
		
		dto.put("sender", senderDto);
		dto.put("sharingGroupId", message.getSharingGroup().getId());
		
		return dto;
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
		dto.put("userType", u.getUserType() != null ? u.getUserType().toString() : "PRIVATE");
		dto.put("greenCoinRatePerKwh", u.getGreenCoinRatePerKwh());
		dto.put("greenCoinPromotionalText", u.getGreenCoinPromotionalText());
		dto.put("buyingPricePerKwh", u.getBuyingPricePerKwh());
		dto.put("sellingPricePerKwh", u.getSellingPricePerKwh());
		dto.put("sharingPricePerKwh", u.getSharingPricePerKwh());
		dto.put("netLoadCurves", u.getNetLoadCurves());
		dto.put("consumptionEntries", cons);
		dto.put("productionEntries", prod);
		dto.put("consumptionChart", consumptionChart);
		dto.put("productionChart", productionChart);
		return dto;
	}
}
