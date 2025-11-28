# Implementation Plan

- [x] 1. Update data model with sharing group status and chat support





  - Add SharingGroupStatus enum (PROPOSED, MATCHED, REJECTED)
  - Add status, createdAt, matchedAt fields to SharingGroup entity
  - Add projectedShareableKwh, projectedSavingsUser1, projectedSavingsUser2 fields to SharingGroup
  - Create ChatMessage entity with sharingGroup, sender, messageText, sentAt, read fields
  - Remove pricePerKwh field from User entity (if it exists)
  - Create PricingConstants class with fixed pricing values
  - _Requirements: 5.1, 6.1, 6.4, 10.2_

- [x] 2. Implement load curve import and validation




- [x] 2.1 Create LenedaApiClient for external data fetching





  - Implement fetchProductionData to call Leneda API endpoint `https://api.leneda.eu/api/metering-points/{meteringPointCode}/time-series` with OBIS code 1-1:2.29.0
  - Implement fetchConsumptionData to call Leneda API endpoint with OBIS code 1-1:1.29.0
  - Add X-API-KEY and X-ENERGY-ID headers to requests
  - Implement combineToNetLoadCurve to merge production (negative values) and consumption (positive values) into net load curve
  - Handle API errors and timeouts gracefully
  - _Requirements: 1.2, 1.3, 1.4, 1.5_

- [x] 2.2 Create LoadCurveService with import and validation methods




  - Implement importFromCsv to parse CSV content string following format in `.kiro/specs/sample loadcurve/LU_ENO_DELPHI_LU_virtual_ind_00003.csv`
  - Implement extractLastYear helper method to filter data to most recent 365 days when file contains more than one year
  - Implement logic to replace existing load curve data when user uploads new data
  - Implement importFromLeneda to fetch production and consumption data using LenedaApiClient, then combine into net load curve
  - Implement validateLoadCurve method to check for timestamps and numeric values
  - Implement getLoadCurve method to retrieve user's load curves
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 1.6, 1.7, 1.8, 1.9, 1.10, 1.11, 2.1_

- [ ]* 2.3 Write property test for load curve import round-trip
  - **Property 1: Load curve upload round-trip**
  - **Validates: Requirements 1.1, 1.2, 1.5, 2.1**

- [ ]* 2.4 Write property test for validation rejection
  - **Property 2: Load curve validation rejects invalid data**
  - **Validates: Requirements 1.3, 1.4**

- [ ]* 2.5 Write property test for energy direction sign
  - **Property 3: Load curve sign indicates energy direction**
  - **Validates: Requirements 2.3**

- [x] 2.6 Create REST controller for load curve import

  - Implement POST /api/users/{userId}/load-curves/csv endpoint to receive CSV content and metering point number from frontend
  - Implement POST /api/users/{userId}/load-curves/leneda endpoint to receive energy ID, API key, production metering point code, and consumption metering point code from frontend
  - Implement GET /api/users/{userId}/load-curves endpoint for retrieval
  - Add error handling for validation failures and API errors
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 1.8, 2.1_

- [ ]* 2.7 Write unit tests for edge cases
  - Test empty load curve data handling
  - Test retrieval when no data exists
  - Test Leneda API failure scenarios
  - _Requirements: 2.4, 9.1_

- [ ] 3. Implement energy sharing calculation logic
- [x] 3.1 Create CalculationService with core calculation methods





  - Implement calculateSharedEnergy to compute shared energy between two users
  - Implement calculatePotentialLoadCurve to compute post-sharing load curves
  - Implement calculateCostSavings using fixed pricing constants
  - Handle timestamp alignment and interpolation
  - _Requirements: 9.1, 9.2, 9.3, 9.4, 9.5, 10.3_

- [ ]* 3.2 Write property test for shared energy calculation
  - **Property 19: Shared energy calculation correctness**
  - **Validates: Requirements 8.2, 8.3, 8.4**

- [ ]* 3.3 Write property test for timestamp alignment
  - **Property 20: Load curve timestamp alignment**
  - **Validates: Requirements 8.1**

- [ ]* 3.4 Write property test for potential load curve transformation
  - **Property 21: Potential load curve transformation**
  - **Validates: Requirements 8.5**

- [ ]* 3.5 Write property test for timestamp interpolation
  - **Property 20: Timestamp interpolation handles misalignment**
  - **Validates: Requirements 9.3**

- [ ]* 3.6 Write property test for cost savings calculation
  - **Property 9: Cost savings calculation accuracy**
  - **Validates: Requirements 4.3, 4.4**

- [-] 4. Implement partner matching service




- [x] 4.1 Create MatchingService with partner search logic




  - Implement findPotentialPartners to search users in same district
  - Implement calculateSharingPotential to compute compatibility
  - Implement rankPartners to sort by shareable energy
  - Filter out requesting user and users without complementary patterns
  - _Requirements: 3.1, 3.2, 3.3, 3.4, 3.5_

- [ ]* 4.2 Write property test for district filtering
  - **Property 4: Partner search district filtering**
  - **Validates: Requirements 3.1**

- [ ]* 4.3 Write property test for requester exclusion
  - **Property 5: Partner search excludes requester**
  - **Validates: Requirements 3.2**

- [ ]* 4.4 Write property test for complementary patterns
  - **Property 6: Partner matches have complementary patterns**
  - **Validates: Requirements 3.3, 3.4**

- [ ]* 4.5 Write property test for partner ranking
  - **Property 7: Partners ranked by sharing potential**
  - **Validates: Requirements 3.5**

- [ ]* 4.6 Write property test for match information completeness
  - **Property 8: Partner match contains complete information**
  - **Validates: Requirements 4.1, 4.2, 4.5**

- [x] 4.2 Create REST controller for partner search



  - Implement GET /api/users/{userId}/potential-partners endpoint
  - Return PartnerMatch DTOs with all required information
  - Add pagination support for large result sets
  - _Requirements: 3.1, 3.2, 3.3, 3.4, 3.5, 4.1, 4.2, 4.3, 4.4, 4.5_

- [ ]* 4.8 Write unit tests for edge cases
  - Test no partners found scenario
  - Test user with no load curve data
  - _Requirements: 9.1, 9.2_

- [ ] 5. Checkpoint - Ensure all tests pass
  - Ensure all tests pass, ask the user if questions arise.

- [ ] 6. Implement sharing group proposal and matching
- [x] 6.1 Create SharingGroupService with proposal methods




  - Implement proposeGroup to create PROPOSED sharing group
  - Store projected benefits (shareable kWh, savings for both users) at proposal time
  - Validate no duplicate proposals exist with same partner
  - Link both users to the sharing group
  - _Requirements: 5.1, 5.2, 5.5_

- [ ]* 6.2 Write property test for proposal creation
  - **Property 10: Proposal creates group with correct state**
  - **Validates: Requirements 5.1, 5.2**

- [ ]* 6.3 Write property test for duplicate prevention
  - **Property 11: User with pending proposal cannot propose to same partner**
  - **Validates: Requirements 5.5**

- [x] 6.4 Implement acceptance and rejection methods




  - Implement acceptProposal to change status to MATCHED and set matchedAt timestamp
  - Implement rejectProposal to mark as REJECTED and remove record
  - _Requirements: 6.1, 6.2, 6.4, 6.5_

- [ ]* 6.5 Write property test for acceptance
  - **Property 13: Acceptance matches users**
  - **Validates: Requirements 6.1, 6.2**

- [ ]* 6.6 Write property test for rejection
  - **Property 14: Rejection removes group**
  - **Validates: Requirements 6.4, 6.5**

- [x] 6.7 Implement matched connections retrieval




  - Implement getMatchedConnections to retrieve all MATCHED groups for a user
  - Return partner information and projected benefits
  - _Requirements: 7.1, 7.2, 7.3_

- [ ]* 6.8 Write property test for matched connections retrieval
  - **Property 15: Matched connections retrieval**
  - **Validates: Requirements 7.1, 7.2, 7.3**

- [x] 6.9 Create REST controllers for sharing group operations




  - Implement POST /api/sharing-groups/propose endpoint
  - Implement POST /api/sharing-groups/{groupId}/accept endpoint
  - Implement POST /api/sharing-groups/{groupId}/reject endpoint
  - Implement GET /api/users/{userId}/matched-connections endpoint
  - Add authorization checks to ensure users can only modify their own groups
  - _Requirements: 5.1, 5.2, 6.1, 6.2, 6.4, 6.5, 7.1_

- [ ]* 6.10 Write unit tests for edge cases
  - Test self-proposal rejection
  - Test no matched connections scenario
  - _Requirements: 9.4_

- [-] 7. Implement chat functionality


- [x] 7.1 Create ChatService with messaging methods


  - Implement sendMessage to create and store chat messages
  - Implement getMessages to retrieve messages for a sharing group
  - Implement rejectFromChat to reject proposal and disable chat
  - Validate that chat is only enabled for PROPOSED groups
  - _Requirements: 10.1, 10.2, 10.3, 11.2, 11.4_

- [ ]* 7.2 Write property test for message storage
  - **Property 22: Chat messages stored with metadata**
  - **Validates: Requirements 10.2**

- [ ]* 7.3 Write property test for message ordering
  - **Property 23: Chat messages ordered chronologically**
  - **Validates: Requirements 10.3**

- [ ]* 7.4 Write property test for chat enablement
  - **Property 16: Chat enabled only for proposed groups**
  - **Validates: Requirements 10.1**

- [ ]* 7.5 Write property test for chat rejection
  - **Property 17: Chat rejection updates group status**
  - **Validates: Requirements 11.2, 11.4**

- [ ]* 7.6 Write property test for chat history preservation
  - **Property 18: Chat history preserved after status change**
  - **Validates: Requirements 10.5, 11.5**

- [x] 7.7 Create REST controllers for chat operations



  - Implement POST /api/sharing-groups/{groupId}/chat endpoint for sending messages
  - Implement GET /api/sharing-groups/{groupId}/chat endpoint for retrieving messages
  - Implement POST /api/sharing-groups/{groupId}/reject-from-chat endpoint
  - Add authorization to ensure only group members can access chat
  - _Requirements: 10.1, 10.2, 10.3, 11.1, 11.2_

- [ ] 8. Create repositories and database setup
  - Create UserRepository with findByDistrict method
  - Create SharingGroupRepository with findByUser and findByStatus methods
  - Create ChatMessageRepository with findBySharingGroup method
  - Add database indexes on district, status, and timestamps
  - _Requirements: All_

- [ ] 9. Final checkpoint - Ensure all tests pass
  - Ensure all tests pass, ask the user if questions arise.

- [ ] 10. Implement user type distinction and Green Coin incentive system
- [x] 10.1 Add UserType enum and update User model





  - Create UserType enum with PRIVATE and COMPANY values
  - Add userType field to User entity
  - Add greenCoinRatePerKwh field (nullable, for companies only)
  - Add greenCoinPromotionalText field (nullable, max 500 chars, for companies only)
  - Update DataLoader to create mix of private users and company users
  - _Requirements: 12.1, 12.2, 13.1, 13.2, 13.3, 13.4_

- [x] 10.2 Update MatchingService to calculate Green Coin rewards





  - Modify findPotentialPartners to detect private-to-company matches
  - Calculate Green Coins earned: shareableEnergyKwh × company.greenCoinRatePerKwh
  - Populate greenCoinsEarned, greenCoinRate, and greenCoinPromotionalText in PartnerMatch DTO
  - Only calculate Green Coins when requester is PRIVATE and partner is COMPANY
  - _Requirements: 14.3, 14.5_

- [x] 10.3 Update UI to display user types and Green Coin information






  - Add user type badge/indicator on partner cards (company icon for companies)
  - Display Green Coin rate and promotional text for company partners
  - Show total Green Coins earned in savings breakdown
  - Highlight Green Coin incentives prominently for company matches
  - Add Green Coin icon/visual element to make it stand out
  - _Requirements: 12.3, 12.4, 14.1, 14.2, 14.4_

- [x] 10.4 Add profile editing for companies to set Green Coin incentives




  - Add form fields for Green Coin rate (companies only)
  - Add textarea for promotional text (companies only, max 500 chars)
  - Validate Green Coin rate is positive number
  - Save Green Coin settings to user profile
  - _Requirements: 13.1, 13.2, 13.3, 13.4_

- [ ]* 10.5 Write unit tests for Green Coin calculations
  - Test Green Coin calculation for private-to-company matches
  - Test that Green Coins are not calculated for private-to-private matches
  - Test that Green Coins are not calculated for company-to-company matches
  - Test validation of Green Coin rate
  - _Requirements: 14.5_
