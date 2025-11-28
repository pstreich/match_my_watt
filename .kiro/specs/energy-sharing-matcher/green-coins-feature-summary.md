# Green Coins Feature Summary

## Overview
This document summarizes the new Green Coins incentive system that distinguishes between private individuals and companies, allowing companies to offer token rewards to private users for energy sharing.

## Key Concepts

### User Types
- **PRIVATE**: Individual persons participating in energy sharing
- **COMPANY**: Businesses or organizations participating in energy sharing

### Green Coins
- A reward token offered by companies to incentivize private individuals to share energy
- Companies set their own Green Coin rate (coins per kWh shared)
- Companies provide promotional text describing what can be redeemed with Green Coins
- Green Coins are awarded IN ADDITION to monetary savings

## Business Logic

### When Green Coins Apply
- **Only** when a PRIVATE user shares energy with a COMPANY user
- NOT for private-to-private sharing
- NOT for company-to-company sharing
- NOT when company shares with private (only private→company direction)

### Calculation
```
Green Coins Earned = Shareable Energy (kWh) × Company's Green Coin Rate
```

Example:
- Private user shares 1,000 kWh/year with a company
- Company offers 5 Green Coins per kWh
- Private user earns: 1,000 × 5 = 5,000 Green Coins

## Requirements Added

### Requirement 12: User Type Distinction
- System classifies users as PRIVATE or COMPANY
- User type is displayed in UI
- Different user types can have different features

### Requirement 13: Company Green Coin Offerings
- Companies can set Green Coin reward rate per kWh
- Companies can provide promotional text (max 500 characters)
- System validates positive numeric rates
- Promotional text describes redemption options

### Requirement 14: Private User Green Coin Benefits
- Private users see Green Coin rates when viewing company partners
- Private users see promotional text about redemptions
- System calculates total Green Coins earned
- Green Coin information is prominently displayed
- Calculation: shared_energy_kWh × company_green_coin_rate

## Data Model Changes

### User Entity
```java
@Enumerated(EnumType.STRING)
private UserType userType; // PRIVATE or COMPANY

// Company-specific fields (null for private users)
private Double greenCoinRatePerKwh;
private String greenCoinPromotionalText; // max 500 chars
```

### PartnerMatch DTO
```java
// Green Coin fields (only populated for private→company matches)
private Double greenCoinsEarned;
private Double greenCoinRate;
private String greenCoinPromotionalText;
```

## Implementation Tasks

### Task 10.1: Data Model Updates
- Create UserType enum
- Add fields to User entity
- Update DataLoader with mixed user types

### Task 10.2: Calculation Logic
- Detect private-to-company matches
- Calculate Green Coins in MatchingService
- Populate PartnerMatch DTO with Green Coin data

### Task 10.3: UI Updates
- Display user type badges
- Show Green Coin rate and promotional text
- Highlight Green Coin incentives
- Add visual elements (icons, colors)

### Task 10.4: Profile Editing
- Add Green Coin rate input (companies only)
- Add promotional text textarea (companies only)
- Validate inputs
- Save to profile

### Task 10.5: Testing
- Unit tests for calculations
- Test different user type combinations
- Validate Green Coin logic

## UI/UX Considerations

### Partner Cards
- Company badge/icon to identify companies
- Green Coin rate prominently displayed
- Promotional text visible
- "Earn X Green Coins" messaging

### Savings Breakdown
```
Your Potential Savings: €123.45/year
Partner Saves: €98.76/year
🪙 Green Coins Earned: 5,000 coins
   "Redeem for discounts on our products!"
```

### Visual Design
- Use coin icon (🪙) for Green Coins
- Green/gold color scheme for Green Coin elements
- Make company partners visually distinct
- Highlight additional value of sharing with companies

## Example Promotional Texts

Companies might write:
- "Redeem Green Coins for discounts on our sustainable products!"
- "Use coins for free charging sessions at our EV stations"
- "Exchange for vouchers at partner restaurants and shops"
- "Contribute to local environmental projects with your coins"

## Benefits

### For Private Users
- Additional incentive beyond monetary savings
- Tangible rewards from companies
- Promotes sustainable energy sharing
- Access to company perks and discounts

### For Companies
- Attract more sharing partners
- Build community goodwill
- Promote sustainability initiatives
- Differentiate from private partners
- Marketing opportunity through promotional text

### For the Platform
- Increases engagement
- Creates network effects
- Encourages company participation
- Adds gamification element
- Promotes platform growth
