# Design Document

## Overview

The Energy Sharing Matcher is a system that enables users to upload energy load curves and discover optimal sharing partners within their district. The system analyzes temporal energy patterns to identify complementary production/consumption profiles, calculates mutual benefits, and facilitates the creation and management of two-person sharing groups.

The core algorithm matches users whose energy surplus periods align with other users' deficit periods, maximizing the potential for energy sharing. The system provides transparent benefit calculations, showing projected cost savings and modified load curves for both parties.

## Architecture

The system follows a layered architecture:

```
┌─────────────────────────────────────┐
│         REST API Layer              │
│  (Controllers for upload, search,   │
│   proposal, acceptance)             │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│       Service Layer                 │
│  - LoadCurveService                 │
│  - MatchingService                  │
│  - SharingGroupService              │
│  - CalculationService               │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│      Repository Layer               │
│  - UserRepository                   │
│  - SharingGroupRepository           │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│         Database (JPA)              │
│  - Users, LoadCurves,               │
│    SharingGroups                    │
└─────────────────────────────────────┘
```

## Components and Interfaces

### 1. LoadCurveService

Handles import, validation, and retrieval of load curve data from multiple sources. The service processes data submitted through the frontend UI.

**CSV Format:**
- Sample file reference: `.kiro/specs/sample loadcurve/LU_ENO_DELPHI_LU_virtual_ind_00003.csv`
- Format: CSV with header row containing "timestamp,value"
- Timestamp format: `yyyy-MM-dd HH:mm:ss`
- Value: numeric energy value (positive for consumption, negative for production)

**Data Processing Rules:**
- When importing data with more than one year, extract only the most recent 365 days
- When a user uploads a new load curve, replace all existing load curve data for that user
- Validate that timestamps are sequential and values are numeric

**Methods:**
- `importFromCsv(userId: Long, csvContent: String, meteringPointNumber: String): void` - Processes CSV content from frontend
- `importFromLeneda(userId: Long, energyId: String, apiKey: String, productionMeteringPoint: String, consumptionMeteringPoint: String): void` - Fetches production and consumption data, combines them into net load curve
- `validateLoadCurve(loadCurves: List<LoadCurve>): ValidationResult`
- `getLoadCurve(userId: Long): List<LoadCurve>`
- `extractLastYear(loadCurves: List<LoadCurve>): List<LoadCurve>` - Helper to extract most recent year

### 1a. LenedaApiClient

Handles communication with the external Leneda data platform using credentials provided by the user through the UI.

**API Details:**
- Base URL: `https://api.leneda.eu/api/metering-points/{meteringPointCode}/time-series`
- Headers: `X-API-KEY` and `X-ENERGY-ID`
- Query Parameters: `startTimeDate`, `endTimeDate`, `obisCode`
- OBIS Codes:
  - Production: `1-1:2.29.0`
  - Consumption: `1-1:1.29.0`

**Methods:**
- `fetchProductionData(meteringPointCode: String, energyId: String, apiKey: String, startDate: LocalDateTime, endDate: LocalDateTime): List<LoadCurve>` - Fetches production time-series data
- `fetchConsumptionData(meteringPointCode: String, energyId: String, apiKey: String, startDate: LocalDateTime, endDate: LocalDateTime): List<LoadCurve>` - Fetches consumption time-series data
- `combineToNetLoadCurve(production: List<LoadCurve>, consumption: List<LoadCurve>): List<LoadCurve>` - Combines production (negative) and consumption (positive) to create net load curve

### 2. MatchingService

Identifies potential sharing partners and ranks them by compatibility.

**Methods:**
- `findPotentialPartners(userId: Long): List<PartnerMatch>`
- `calculateSharingPotential(user1: User, user2: User): SharingPotential`
- `rankPartners(matches: List<PartnerMatch>): List<PartnerMatch>`

### 3. SharingGroupService

Manages sharing group matchmaking (propose, accept, reject).

**Methods:**
- `proposeGroup(requesterId: Long, partnerId: Long): SharingGroup`
- `acceptProposal(groupId: Long, userId: Long): SharingGroup`
- `rejectProposal(groupId: Long, userId: Long): void`
- `getMatchedConnections(userId: Long): List<SharingGroup>`

### 4. CalculationService

Performs energy sharing calculations and benefit projections.

**Methods:**
- `calculateSharedEnergy(user1LoadCurves: List<LoadCurve>, user2LoadCurves: List<LoadCurve>): List<LoadCurve>`
- `calculatePotentialLoadCurve(netLoadCurves: List<LoadCurve>, sharedEnergy: List<LoadCurve>, isSurplusUser: boolean): List<LoadCurve>`
- `calculateCostSavings(originalCurves: List<LoadCurve>, potentialCurves: List<LoadCurve>): double`

**Pricing Logic:**
- Consumption (positive energy): User pays 25 cents/kWh
- Production fed to grid (negative energy): User receives 4 cents/kWh
- Shared energy: Consumer pays ~15 cents/kWh (split benefit between 4 and 25 cents)
- Savings for consumer: (25 - 15) = 10 cents per shared kWh
- Savings for producer: (15 - 4) = 11 cents per shared kWh

**Green Coin Logic:**
- Only applicable when a PRIVATE user shares energy with a COMPANY user
- Green Coins earned = shareableEnergyKwh × company.greenCoinRatePerKwh
- Green Coins are in addition to monetary savings
- Companies set their own Green Coin rate to incentivize sharing
- Private users see both monetary savings AND Green Coin rewards when viewing company partners

### 5. ChatService

Manages chat functionality for proposed sharing groups.

**Methods:**
- `sendMessage(groupId: Long, senderId: Long, messageText: String): ChatMessage`
- `getMessages(groupId: Long): List<ChatMessage>`
- `rejectFromChat(groupId: Long, userId: Long): void`

## Data Models

### User (existing, with additions)

```java
@Entity
public class User {
    private Long id;
    private String name;
    private String district;
    private String meteringPointCode;
    
    @Enumerated(EnumType.STRING)
    private UserType userType; // PRIVATE or COMPANY
    
    // Company-specific fields (null for private users)
    private Double greenCoinRatePerKwh; // Green Coins offered per kWh shared
    private String greenCoinPromotionalText; // Description of what can be redeemed (max 500 chars)
    
    @ElementCollection
    private List<LoadCurve> netLoadCurves;
    
    @ElementCollection
    private List<LoadCurve> potentialLoadCurves;
    
    // Note: pricePerKwh removed - using fixed pricing model
}
```

### UserType (new enum)

```java
public enum UserType {
    PRIVATE,   // Individual person
    COMPANY    // Business or organization
}
```

### PricingConstants (new)

```java
public class PricingConstants {
    public static final double CONSUMPTION_PRICE_PER_KWH = 0.25; // 25 cents
    public static final double FEED_IN_TARIFF_PER_KWH = 0.04;    // 4 cents
    public static final double SHARING_PRICE_PER_KWH = 0.15;     // Average for shared energy
}
```

### SharingGroup (existing, with additions)

```java
@Entity
public class SharingGroup {
    private Long id;
    
    @ManyToOne
    private User user1;
    
    @ManyToOne
    private User user2;
    
    @Enumerated(EnumType.STRING)
    private SharingGroupStatus status;
    
    private LocalDateTime createdAt;
    private LocalDateTime matchedAt; // When both users accepted
    
    // Calculated at proposal time for reference
    private double projectedShareableKwh;
    private double projectedSavingsUser1;
    private double projectedSavingsUser2;
}
```

### SharingGroupStatus (new enum)

```java
public enum SharingGroupStatus {
    PROPOSED,   // One user proposed, waiting for acceptance
    MATCHED,    // Both users accepted, connection established
    REJECTED    // Partner rejected the proposal
}
```

### ChatMessage (new entity)

```java
@Entity
public class ChatMessage {
    private Long id;
    
    @ManyToOne
    private SharingGroup sharingGroup;
    
    @ManyToOne
    private User sender;
    
    private String messageText;
    private LocalDateTime sentAt;
    private boolean read;
}
```

### LoadCurve (existing)

```java
@Embeddable
public class LoadCurve {
    private String meteringPointCode;
    private double value;  // kWh (positive = consumption, negative = production)
    private LocalDateTime startedAt;
}
```

### PartnerMatch (new DTO)

```java
public class PartnerMatch {
    private User partner;
    private double shareableEnergyKwh;
    private double requesterSavings;
    private double partnerSavings;
    private List<LoadCurve> requesterPotentialCurve;
    private List<LoadCurve> partnerPotentialCurve;
    private boolean hasPendingRequest;
    
    // Green Coin fields (only populated when partner is a company and requester is private)
    private Double greenCoinsEarned; // Total Green Coins for the sharing period
    private Double greenCoinRate; // Rate per kWh
    private String greenCoinPromotionalText; // Company's promotional message
}
```

### ValidationResult (new DTO)

```java
public class ValidationResult {
    private boolean valid;
    private List<String> errors;
}
```

### SharingPotential (new DTO)

```java
public class SharingPotential {
    private double totalShareableKwh;
    private List<LoadCurve> sharedLoadCurves;
}
```


## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system—essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*

### Property Reflection

Before defining properties, I've analyzed the acceptance criteria to eliminate redundancy:

- Properties 1.1 and 1.2 (file upload vs API upload) can be combined since both test the same parsing and storage logic
- Properties 4.3 and 4.4 (cost savings for requester vs partner) use the same calculation logic and can be combined
- Properties 6.4 and 6.5 (reject status update and removal) are sequential operations that should be tested together
- Properties 7.2 and 7.3 (display shared curve and cumulative energy) both validate the same shared energy data
- Properties 9.2, 9.3, and 9.4 all test the core sharing calculation and can be combined into one comprehensive property

### Upload and Validation Properties

Property 1: Load curve upload round-trip
*For any* user and valid load curve data, uploading the data and then retrieving it should return equivalent data with the same timestamps and values
**Validates: Requirements 1.1, 1.2, 1.5, 2.1**

Property 2: Load curve validation rejects invalid data
*For any* load curve data with missing timestamps or non-numeric values, the validation should reject the data and return specific error messages
**Validates: Requirements 1.3, 1.4**

Property 3: Load curve sign indicates energy direction
*For any* load curve data point, a positive value should represent consumption and a negative value should represent production
**Validates: Requirements 2.3**

### Partner Matching Properties

Property 4: Partner search district filtering
*For any* user requesting partners, all returned partner matches should be in the same district as the requesting user
**Validates: Requirements 3.1**

Property 5: Partner search excludes requester
*For any* user requesting partners, the requesting user should never appear in the results
**Validates: Requirements 3.2**

Property 6: Partner matches have complementary patterns
*For any* returned partner match, there should exist at least one time period where one user has surplus (negative energy) and the other has deficit (positive energy)
**Validates: Requirements 3.3, 3.4**

Property 7: Partners ranked by sharing potential
*For any* list of partner matches, they should be ordered by total shareable energy in descending order
**Validates: Requirements 3.5**

Property 8: Partner match contains complete information
*For any* partner match, the response should include partner name, district, shareable energy, cost savings for both users, and potential load curves
**Validates: Requirements 4.1, 4.2, 4.5**

Property 9: Cost savings calculation accuracy
*For any* user and partner match, the cost savings should be calculated as:
- For consumer (deficit user): shared_energy × (CONSUMPTION_PRICE - SHARING_PRICE) = shared_energy × 0.10
- For producer (surplus user): shared_energy × (SHARING_PRICE - FEED_IN_TARIFF) = shared_energy × 0.11
**Validates: Requirements 4.3, 4.4**

### Sharing Group Lifecycle Properties

Property 10: Proposal creates group with correct state
*For any* valid proposal between two users, the created sharing group should have status PROPOSED and link both users
**Validates: Requirements 5.1, 5.2**

Property 11: User with pending proposal cannot propose to same partner
*For any* user with a PROPOSED sharing group with a specific partner, attempting to propose again to the same partner should be rejected
**Validates: Requirements 5.5**

Property 12: Duplicate proposals prevented
*For any* existing PROPOSED sharing group between two users, attempting to create another proposal with the same users should be rejected
**Validates: Requirements 5.5**

Property 13: Acceptance matches users
*For any* PROPOSED sharing group, when accepted, the status should become MATCHED and the matchedAt timestamp should be set
**Validates: Requirements 6.1, 6.2**

Property 14: Rejection removes group
*For any* PROPOSED sharing group, when rejected, the status should become REJECTED and the group record should be removed
**Validates: Requirements 6.4, 6.5**

Property 15: Matched connections retrieval
*For any* user with MATCHED sharing groups, retrieving connections should return all matched partners with their projected benefits
**Validates: Requirements 7.1, 7.2, 7.3**

### Chat Properties

Property 22: Chat messages stored with metadata
*For any* chat message sent to a PROPOSED sharing group, the message should be stored with sender information, timestamp, and associated with the correct sharing group
**Validates: Requirements 10.2**

Property 23: Chat messages ordered chronologically
*For any* sharing group with chat messages, retrieving messages should return them ordered by timestamp in ascending order
**Validates: Requirements 10.3**

Property 16: Chat enabled only for proposed groups
*For any* sharing group, chat functionality should be enabled if and only if the status is PROPOSED
**Validates: Requirements 10.1**

Property 17: Chat rejection updates group status
*For any* PROPOSED sharing group, rejecting from the chat interface should update the status to REJECTED and disable further messaging
**Validates: Requirements 11.2, 11.4**

Property 18: Chat history preserved after status change
*For any* sharing group that is rejected or matched, all chat messages should remain accessible for record-keeping
**Validates: Requirements 10.5, 11.5**

### Energy Calculation Properties

Property 19: Shared energy calculation correctness
*For any* two users' load curves at a given timestamp, the shared energy should be:
- Zero if both have surplus or both have deficit
- min(|surplus|, |deficit|) if one has surplus and the other has deficit
**Validates: Requirements 8.2, 8.3, 8.4**

Property 20: Load curve timestamp alignment
*For any* two users' load curves, the shared energy calculation should align data points by timestamp
**Validates: Requirements 8.1**

Property 21: Potential load curve transformation
*For any* user with net load curve and shared energy, the potential load curve should equal:
- net energy - shared energy (for deficit user)
- net energy + shared energy (for surplus user)
**Validates: Requirements 8.5**

Property 20: Timestamp interpolation handles misalignment
*For any* two users' load curves with non-aligned timestamps, the system should interpolate or align to the nearest time interval without data loss
**Validates: Requirements 10.3**

## Error Handling

The system handles errors at multiple levels:

1. **Validation Errors**: Invalid load curve data (missing timestamps, non-numeric values) returns HTTP 400 with specific error messages
2. **Business Rule Violations**: Attempts to violate constraints (duplicate proposals, proposing with active group) return HTTP 409 with descriptive messages
3. **Not Found Errors**: Requests for non-existent resources return HTTP 404
4. **Authorization Errors**: Users attempting to modify groups they're not part of return HTTP 403
5. **Concurrent Modification**: Database-level transaction isolation prevents race conditions

Error responses follow a consistent format:
```json
{
  "error": "Error type",
  "message": "Human-readable description",
  "details": ["Specific validation errors"]
}
```

## Testing Strategy

The system employs a dual testing approach combining unit tests and property-based tests:

### Unit Testing

Unit tests verify specific examples and edge cases:
- Empty load curve data handling (Requirement 2.4, 10.1)
- No partners found scenario (Requirement 10.2)
- Self-proposal rejection (Requirement 10.4)
- No active group scenario (Requirement 7.5)
- Integration between services (e.g., MatchingService calling CalculationService)

### Property-Based Testing

Property-based tests verify universal properties across all inputs using **QuickCheck for Java (JQwik)**. Each property-based test will:
- Run a minimum of 100 iterations with randomly generated inputs
- Be tagged with a comment referencing the correctness property from this design document
- Use the format: `**Feature: energy-sharing-matcher, Property {number}: {property_text}**`

Key property tests include:
- Upload/retrieval round-trip (Property 1)
- Validation rejection (Property 2)
- District filtering (Property 4)
- Sharing calculation correctness (Property 17)
- State transition integrity (Properties 10, 13, 14, 16)

### Test Data Generation

For property-based tests, generators will create:
- **Users**: Random names, districts, prices, with valid load curves
- **Load Curves**: Random timestamps (aligned to hourly intervals), energy values between -10 and +10 kWh
- **Complementary Patterns**: Generators that ensure some temporal overlap between surplus and deficit
- **Edge Cases**: Empty lists, single data points, perfectly aligned timestamps, misaligned timestamps

## Performance Considerations

1. **Partner Matching**: For districts with many users, implement pagination and limit results to top N matches
2. **Load Curve Storage**: Index by userId and startedAt for efficient time-range queries
3. **Calculation Caching**: Cache sharing potential calculations for frequently accessed user pairs
4. **Batch Processing**: When accepting a proposal, calculate shared curves asynchronously if datasets are large

## Security Considerations

1. **Authorization**: Users can only view/modify their own data and groups they're part of
2. **Input Validation**: Sanitize all uploaded data to prevent injection attacks
3. **Rate Limiting**: Limit upload frequency to prevent abuse
4. **Data Privacy**: Partner search results should not expose sensitive user information beyond name and district
