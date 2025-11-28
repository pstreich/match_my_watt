# Requirements Document

## Introduction

This document specifies the requirements for an Energy Sharing Matcher system that enables users to upload their energy load curves and discover potential sharing partners in their district. The system analyzes complementary energy patterns (production vs. consumption) to identify mutually beneficial sharing opportunities and calculates projected savings for both parties.

## Glossary

- **System**: The Energy Sharing Matcher application
- **User**: An individual or company with an energy load curve seeking sharing opportunities
- **Private User**: An individual person participating in energy sharing
- **Company User**: A business or organization participating in energy sharing
- **Load Curve**: A time-series dataset representing energy production (negative values) and consumption (positive values) over time
- **Net Load Curve**: The combined result of production and consumption data, calculated as consumption minus production
- **District**: A geographic region used to group users for regulatory compliance
- **Sharing Group**: A pairing of two users who share energy
- **Net Energy**: The algebraic sum of energy production and consumption at a given time
- **Complementary Pattern**: When one user's energy surplus (production) aligns temporally with another user's energy deficit (consumption)
- **Sharing Potential**: A quantitative measure of how much energy could be shared between two users
- **Potential Load Curve**: The projected energy profile for a user after participating in energy sharing
- **Metering Point Code**: A unique identifier for an energy meter
- **OBIS Code**: Object Identification System code used to identify specific energy measurements (e.g., production vs consumption)
- **Leneda**: External energy data platform providing metering point time-series data
- **Green Coins**: A reward token offered by companies to private individuals for each kWh of energy shared
- **Green Coin Rate**: The number of Green Coins awarded per kWh of energy shared with a company
- **Promotional Text**: Company-provided description of what private individuals can redeem with earned Green Coins

## Requirements

### Requirement 1

**User Story:** As a user, I want to import my energy load curve data from Leneda or upload a CSV file through the UI, so that the system can analyze my energy patterns and find sharing opportunities.

#### Acceptance Criteria

1. WHEN a user uploads a CSV file through the UI with metering point number, THE System SHALL parse the CSV file and store the time-series data
2. WHEN a user provides energy ID, API key, production metering point code, and consumption metering point code through the UI for Leneda API, THE System SHALL fetch both production and consumption time-series data from Leneda
3. WHEN fetching data from Leneda, THE System SHALL call the endpoint `https://api.leneda.eu/api/metering-points/{meteringPointCode}/time-series` with OBIS code 1-1:2.29.0 for production and 1-1:1.29.0 for consumption
4. WHEN fetching data from Leneda, THE System SHALL provide X-API-KEY and X-ENERGY-ID in the request headers
5. WHEN production and consumption data are fetched from Leneda, THE System SHALL combine them to calculate the net load curve
6. WHEN load curve data is imported, THE System SHALL validate that each data point contains a timestamp and a numeric energy value
7. WHEN load curve data contains invalid entries, THE System SHALL reject the import and provide specific error messages
8. WHEN load curve data is successfully imported, THE System SHALL associate the data with the user's account and confirm successful storage
9. WHEN parsing CSV files, THE System SHALL follow the format specified in the sample file located at `.kiro/specs/sample loadcurve/LU_ENO_DELPHI_LU_virtual_ind_00003.csv`
10. WHEN load curve data contains more than one year of data, THE System SHALL extract and store only the most recent year of data
11. WHEN a user uploads a new load curve, THE System SHALL replace the user's existing load curve data with the new data

### Requirement 2

**User Story:** As a user, I want to view my uploaded load curve, so that I can verify my energy consumption and production patterns.

#### Acceptance Criteria

1. WHEN a user requests their load curve data, THE System SHALL retrieve and display the complete time-series dataset
2. WHEN displaying load curve data, THE System SHALL present timestamps in the user's local timezone
3. WHEN displaying load curve data, THE System SHALL distinguish between consumption periods (positive values) and production periods (negative values)
4. WHEN no load curve data exists for a user, THE System SHALL display a message indicating no data is available

### Requirement 3

**User Story:** As a user, I want the system to find potential sharing partners in my district, so that I can identify mutually beneficial energy sharing opportunities.

#### Acceptance Criteria

1. WHEN a user requests potential partners, THE System SHALL search only within the user's district
2. WHEN searching for partners, THE System SHALL exclude the requesting user from results
3. WHEN searching for partners, THE System SHALL identify users with complementary energy patterns
4. WHEN calculating sharing potential, THE System SHALL compute the temporal overlap between one user's surplus and another user's deficit
5. WHEN multiple potential partners exist, THE System SHALL rank them by sharing potential in descending order

### Requirement 4

**User Story:** As a user, I want to see detailed information about potential sharing partners, so that I can evaluate the benefits of forming a sharing group.

#### Acceptance Criteria

1. WHEN displaying a potential partner, THE System SHALL show the partner's name and district
2. WHEN displaying a potential partner, THE System SHALL calculate and display the total shareable energy in kWh
3. WHEN displaying a potential partner, THE System SHALL calculate and display the projected cost savings for the requesting user
4. WHEN displaying a potential partner, THE System SHALL calculate and display the projected cost savings for the partner
5. WHEN displaying a potential partner, THE System SHALL generate and display the potential load curve for the requesting user after sharing

### Requirement 5

**User Story:** As a user, I want to propose a sharing group with a potential partner, so that we can begin sharing energy if they accept.

#### Acceptance Criteria

1. WHEN a user proposes a sharing group, THE System SHALL create a sharing group record with status PROPOSED
2. WHEN a sharing group is proposed, THE System SHALL link both users to the sharing group
3. WHEN a sharing group is proposed, THE System SHALL notify the partner user of the proposal
4. WHEN a user already has an active sharing group, THE System SHALL prevent proposing additional sharing groups
5. WHEN a user already has a pending proposal with the same partner, THE System SHALL prevent duplicate proposals

### Requirement 6

**User Story:** As a user, I want to accept or reject sharing group proposals, so that I can control which partnerships I participate in.

#### Acceptance Criteria

1. WHEN a user accepts a proposal, THE System SHALL update the sharing group status to MATCHED
2. WHEN a user accepts a proposal, THE System SHALL calculate and store the shared load curves for the group
3. WHEN a user accepts a proposal, THE System SHALL update both users' potential load curves
4. WHEN a user rejects a proposal, THE System SHALL update the sharing group status to REJECTED
5. WHEN a user rejects a proposal, THE System SHALL remove the sharing group record

### Requirement 7

**User Story:** As a user, I want to chat to my matching sharing groups.

#### Acceptance Criteria

1. WHEN a user has a matching sharing group, THE System SHALL give the possibility to chat to each other


### Requirement 8

**User Story:** As a system administrator, I want the system to calculate shared energy accurately, so that users receive correct benefit projections.

#### Acceptance Criteria

1. WHEN calculating shared energy, THE System SHALL align load curves by timestamp
2. WHEN calculating shared energy at a given time, THE System SHALL identify the user with surplus (negative net energy) and the user with deficit (positive net energy)
3. WHEN both users have surplus or both have deficit at a given time, THE System SHALL record zero shared energy for that time
4. WHEN one user has surplus and the other has deficit, THE System SHALL calculate shared energy as the minimum of the absolute values
5. WHEN calculating potential load curves, THE System SHALL subtract shared energy from the deficit user's net energy and add it to the surplus user's net energy

### Requirement 9

**User Story:** As a system administrator, I want the system to handle edge cases gracefully, so that the application remains stable and reliable.

#### Acceptance Criteria

1. WHEN a user has no load curve data, THE System SHALL prevent searching for partners and display an appropriate message
2. WHEN no potential partners exist in a user's district, THE System SHALL display a message indicating no matches were found
3. WHEN load curve timestamps do not align perfectly between users, THE System SHALL interpolate or align to the nearest time interval
4. WHEN a user attempts to propose a sharing group with themselves, THE System SHALL reject the request
5. WHEN concurrent requests attempt to create duplicate sharing groups, THE System SHALL prevent duplicate creation through transaction isolation


### Requirement 10

**User Story:** As a user, I want to chat with a potential sharing partner before accepting a proposal, so that I can discuss the arrangement and ensure it's a good fit.

#### Acceptance Criteria

1. WHEN a sharing group is in PROPOSED status, THE System SHALL enable chat functionality between the two users
2. WHEN a user sends a chat message, THE System SHALL store the message with timestamp and sender information
3. WHEN a user views a proposed sharing group, THE System SHALL display all chat messages in chronological order
4. WHEN a chat message is sent, THE System SHALL notify the recipient user
5. WHEN a sharing group is rejected or accepted, THE System SHALL preserve chat history for record-keeping

### Requirement 11

**User Story:** As a user, I want to reject a sharing group proposal directly from the chat interface, so that I can decline partnerships that don't seem suitable after discussion.

#### Acceptance Criteria

1. WHEN a user is viewing a chat for a PROPOSED sharing group, THE System SHALL provide a reject action
2. WHEN a user rejects from the chat interface, THE System SHALL update the sharing group status to REJECTED
3. WHEN a user rejects from the chat interface, THE System SHALL notify the other user of the rejection
4. WHEN a sharing group is rejected from chat, THE System SHALL disable further messaging
5. WHEN a sharing group is rejected from chat, THE System SHALL preserve the chat history

### Requirement 12

**User Story:** As a system administrator, I want to distinguish between private individuals and companies, so that the system can support different user types with different incentive mechanisms.

#### Acceptance Criteria

1. WHEN a user account is created, THE System SHALL classify the user as either PRIVATE or COMPANY
2. WHEN displaying user information, THE System SHALL indicate the user type
3. WHEN a PRIVATE user views a COMPANY partner, THE System SHALL display the company designation
4. WHEN a COMPANY user views a PRIVATE partner, THE System SHALL display the private individual designation

### Requirement 13

**User Story:** As a company, I want to offer Green Coins as incentives to private individuals who share energy with me, so that I can attract more sharing partners and promote sustainable energy practices.

#### Acceptance Criteria

1. WHEN a company creates or updates their profile, THE System SHALL allow the company to specify a Green Coin reward rate per kWh shared
2. WHEN a company creates or updates their profile, THE System SHALL allow the company to provide a promotional text describing what private individuals can redeem with Green Coins
3. WHEN a company specifies a Green Coin rate, THE System SHALL validate that the rate is a positive numeric value
4. WHEN a company provides promotional text, THE System SHALL store the text with a maximum length of 500 characters

### Requirement 14

**User Story:** As a private individual, I want to see Green Coin incentives when viewing company partners, so that I can understand the additional benefits of sharing energy with companies.

#### Acceptance Criteria

1. WHEN a private individual views potential company partners, THE System SHALL display the Green Coin reward rate per kWh
2. WHEN a private individual views potential company partners, THE System SHALL display the company's promotional text about Green Coin redemption
3. WHEN calculating sharing benefits for a private-to-company match, THE System SHALL include the total Green Coins that would be earned
4. WHEN displaying a company partner's details, THE System SHALL prominently show the Green Coin incentive information
5. WHEN a private individual shares energy with a company, THE System SHALL calculate Green Coins as: shared_energy_kWh × company_green_coin_rate
