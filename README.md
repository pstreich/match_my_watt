# AWS instance running under

http://44.247.89.185:8080/

# Match my Watt - Smart Grid Matching

An energy-focused social matching application that connects energy consumers and producers for peer-to-peer energy trading and community energy sharing in Luxembourg.

## Overview

**Match y Watt** is essentially a "Tinder for energy sharing" - a platform that allows users to browse profiles of other energy consumers/producers and match with them based on their energy consumption and production patterns. The application facilitates peer-to-peer energy trading and community energy sharing by connecting users with complementary energy profiles.

### Core Features

- **Profile Browsing**: View detailed user profiles with energy consumption/production data
- **Load Curve Visualization**: Interactive charts showing energy usage patterns over time
- **Swipe Interface**: Tinder-style matching UI for finding energy trading partners
- **Smart Matching**: Match with users based on complementary energy profiles
- **Match Management**: Track and manage your energy trading connections
- **Energy Metrics**: View consumption, production, pricing, and district information

## Technology Stack

### Backend
- **Framework**: Spring Boot 4.0.0
- **Language**: Java 21
- **Build Tool**: Maven
- **Database**: H2 (in-memory database)
- **ORM**: Spring Data JPA with Hibernate
- **Key Libraries**:
  - Lombok (code generation)
  - Spring Boot DevTools (hot reload)
  - Thymeleaf (templating)
  - Spring Web MVC (REST API)

### Frontend
- **Framework**: Vue.js 3.5.22
- **UI Framework**: Quasar 2.16.0 (Material Design)
- **Build Tool**: Vite
- **State Management**: Pinia 3.0.1
- **Routing**: Vue Router 4.0
- **HTTP Client**: Axios 1.2.1
- **Charting**: Chart.js 4.3.0 + Vue-ChartJS 5.0.1
- **Internationalization**: Vue I18n 11.0
- **Code Quality**: ESLint 9.14 + Prettier 3.3.3

### Architecture
- Full-stack separation with REST API
- JPA entities with embedded load curve data
- Responsive Material Design UI

## Installation

### Prerequisites
- Java 21 or higher
- Node.js (v20, v22, v24, v26, or v28)
- Maven 3.x
- npm or yarn

### Backend Setup

```bash
cd backend/wthack

# Install dependencies and run
./mvnw spring-boot:run

# Or on Windows
mvnw.cmd spring-boot:run
```

The backend will start on `http://localhost:8080`

### Frontend Setup

```bash
cd ui/wthack

# Install dependencies
npm install
# or
yarn

# Start development server
npm run dev
# or
quasar dev
```

The frontend will start on `http://localhost:9000` (or similar)

## Usage

1. Start both the backend and frontend servers
2. Navigate to the frontend URL in your browser
3. Browse user profiles with their energy data
4. Swipe right to "like" profiles with complementary energy patterns
5. Swipe left to pass, or click "Maybe" to skip for later
6. View your matches and explore potential energy trading partnerships
7. Check detailed load curves to understand energy consumption/production patterns

## API Endpoints

- `GET /api/profiles` - Retrieve all user profiles
- `GET /api/profiles/{id}` - Get a specific user profile by ID

## Data Model

### User Profile
- Basic info: name, age, district, photo
- Energy metrics: monthly consumption (kWh), price per kWh
- Single load curve with time-series entries
- Metering point codes and OBIS codes for smart meter integration

### Load Curve
- Metering point code
- OBIS code (standard energy meter identifier)
- Unit (kW)
- Time-series entries with values and timestamps

## Development

### Frontend Commands

```bash
# Lint code
npm run lint

# Format code
npm run format

# Build for production
npm run build
```

### Backend Commands

```bash
# Run tests
./mvnw test

# Build JAR
./mvnw clean package

# Run with specific profile
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

## Project Structure

```
.
├── backend/wthack/          # Spring Boot backend
│   ├── src/main/java/       # Java source code
│   │   └── com/wthack/
│   │       ├── model/       # JPA entities
│   │       ├── repository/  # Data access layer
│   │       └── controller/  # REST controllers
│   └── pom.xml              # Maven configuration
│
└── ui/wthack/               # Vue.js frontend
    ├── src/
    │   ├── components/      # Reusable Vue components
    │   ├── pages/           # Page components
    │   ├── router/          # Vue Router config
    │   ├── stores/          # Pinia stores
    │   └── boot/            # Quasar boot files
    └── package.json         # npm configuration
```

## Contributing

This is a hackathon project focused on innovative energy community solutions in Luxembourg's smart grid ecosystem. Contributions are welcome!

## License

[Add your license here]

## Project Status

Active development - hackathon prototype
