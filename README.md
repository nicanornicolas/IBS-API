# Internet Billing System (IBS) API

[![Java Version](https://img.shields.io/badge/Java-17-blue.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.11-green.svg)](https://spring.io/projects/spring-boot)
[![Version](https://img.shields.io/badge/Version-0.0.1--SNAPSHOT-orange.svg)](https://github.com/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A comprehensive ISP (Internet Service Provider) billing and core orchestration platform built with Spring Boot.

## Table of Contents

- [Description](#description)
- [Features](#features)
- [Technology Stack](#technology-stack)
- [Quick Start](#quick-start)
- [Installation](#installation)
- [Configuration](#configuration)
- [API Documentation](#api-documentation)
- [Project Structure](#project-structure)
- [Contributing](#contributing)
- [License](#license)
- [Contact](#contact)

## Description

The Internet Billing System (IBS) API is a full-featured ISP management platform that provides:

- **Customer Management**: Registration, authentication, and profile management
- **PPPoE/DSL Management**: Account creation, subscription management, and package provisioning
- **RADIUS Authentication**: Integration with FreeRADIUS for PPPoE authentication
- **Mikrotik Router Management**: Centralized management via API and WireGuard VPN
- **Hotspot Management**: Session creation, authentication, and bandwidth enforcement
- **Payment Integration**: M-Pesa (Safaricom Daraja API) for STK Push payments
- **Notification Services**: SMS (Africa's Talking) and Email (SMTP) notifications
- **Ticket System**: Customer support ticket management with SLA escalation
- **Network Discovery**: Automated discovery of network routers
- **System Administration**: RBAC, audit logging, system parameter configuration

## Features

### Core Features
- ✅ JWT-based authentication with role-based access control (RBAC)
- ✅ Customer registration and management
- ✅ PPPoE account management with subscription handling
- ✅ RADIUS authentication integration (FreeRADIUS)
- ✅ Mikrotik router management via WireGuard VPN
- ✅ Hotspot management with session tracking
- ✅ M-Pesa payment integration (STK Push)
- ✅ SMS and Email notifications
- ✅ Support ticket system with SLA escalation
- ✅ Automated network device discovery
- ✅ Comprehensive audit logging

### Planned Features (Empty Packages)
- 🔜 Finance module
- 🔜 User portal
- 🔜 Session management

## Technology Stack

### Backend
- **Java 17**
- **Spring Boot 3.5.11**
  - Spring Web (REST API)
  - Spring Security (Authentication & Authorization)
  - Spring Data JPA (ORM)
  - Spring Validation
  - Spring Mail (Email)
  - Spring Cache
  - Spring Actuator (Monitoring)

### Database & Migration
- **PostgreSQL 16**
- **Flyway 10.21.0** (Database migrations)

### Security & Authentication
- **JWT** (JJWT 0.11.5)
- **BCrypt** password hashing
- **AES Encryption** for device credentials

### Network & Integration
- **WireGuard** (VPN tunnel to Mikrotik routers)
- **FreeRADIUS** (RADIUS authentication)
- **M-Pesa Daraja API** (Payment gateway)
- **Africa's Talking** (SMS provider)

### Documentation
- **SpringDoc OpenAPI 2.8.9** (Swagger UI)

### Containerization
- **Docker & Docker Compose 3.8**

## Quick Start

### Prerequisites

- Java 17+
- Maven 3.9+ (or use included `mvnw`)
- PostgreSQL 16+ (or use Docker)
- Docker & Docker Compose (for full stack)

### Running with Docker (Recommended)

```bash
# Clone the repository
git clone <repository-url>
cd ibs-api

# Start all services (API, PostgreSQL, WireGuard, FreeRADIUS, Nginx)
docker-compose up -d

# Verify services are running
docker-compose ps

# View logs
docker-compose logs -f ibs-api

# Access the API
# API: http://localhost:8381
# Swagger UI: http://localhost:8381/swagger-ui.html
# Via Nginx: http://localhost:30
```

### Running Locally (Development)

```bash
# 1. Start PostgreSQL (using Docker)
docker run -d \
  --name ibs-postgres \
  -e POSTGRES_DB=ibsv1 \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=pass@word1 \
  -p 5432:5432 \
  postgres:16-alpine

# 2. Set environment variables
export SPRING_PROFILES_ACTIVE=dev
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ibsv1
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=pass@word1
export WIREGUARD_MOCK=true

# 3. Build and run
mvn clean package -DskipTests
java -jar target/ibs-api-0.0.1-SNAPSHOT.jar

# 4. Access the API
# API: http://localhost:8381
# Swagger UI: http://localhost:8381/swagger-ui.html
```

## Installation

### Build from Source

```bash
# Clone the repository
git clone <repository-url>
cd ibs-api

# Build with Maven (skip tests)
mvn clean package -DskipTests

# The JAR file will be in target/ibs-api-0.0.1-SNAPSHOT.jar
```

### Docker Build

```bash
# Build Docker image
docker build -t ibs-api .

# Run with Docker
docker run -d \
  --name ibs-api \
  -p 8381:8381 \
  -e SPRING_PROFILES_ACTIVE=prod \
  ibs-api
```

## Configuration

### Environment Variables

#### Core Application
| Variable | Default | Description |
|----------|---------|-------------|
| `SPRING_PROFILES_ACTIVE` | `dev` | Active profile (dev/prod/uat) |
| `SERVER_PORT` | `8381` | HTTP server port |

#### Database (PostgreSQL)
| Variable | Default (dev) | Default (prod) |
|----------|---------------|----------------|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/ibsv1` | `jdbc:postgresql://ibs-postgres:5432/ibsdb` |
| `SPRING_DATASOURCE_USERNAME` | `postgres` | `ibsuser` |
| `SPRING_DATASOURCE_PASSWORD` | `pass@word1` | `ibspass` |

#### JWT Security
| Variable | Default | Description |
|----------|---------|-------------|
| `JWT_SECRET` | (configured in properties) | JWT signing secret |
| `JWT_EXPIRATION_MS` | `60000` | Token expiration (60 seconds) |

⚠️ **Security Note**: The default JWT expiration is 60 seconds (too short for production). Increase to 30-60 minutes for better UX.

#### M-Pesa Integration
| Variable | Description |
|----------|-------------|
| `MPESA_CONSUMER_KEY` | API consumer key |
| `MPESA_CONSUMER_SECRET` | API consumer secret |
| `MPESA_SHORTCODE` | Paybill/Till shortcode |
| `MPESA_PASSKEY` | Online passkey |
| `MPESA_CALLBACK_URL` | Payment callback URL |

#### WireGuard VPN
| Variable | Default (dev) | Default (prod) |
|----------|---------------|----------------|
| `WIREGUARD_MOCK` | `true` | `false` |
| `WIREGUARD_CONFIG_PATH` | `C:/dev/mock/wg0.conf` | `/etc/wireguard/wg0.conf` |
| `WIREGUARD_TUNNEL_BASE_IP` | `10.20.20` | `192.168.216` |

### Configuration Files

- **`application.properties`** — Base configuration (secrets, JWT, encryption)
- **`application.yml`** — Sets default profile to `dev`
- **`application-dev.yml`** — Development profile
- **`application-prod.yml`** — Production profile
- **`application-uat.yml`** — UAT profile

## API Documentation

### Swagger UI
Access the interactive API documentation at:
- **Local**: http://localhost:8381/swagger-ui.html
- **Via Nginx**: http://localhost:30/swagger-ui.html

### OpenAPI Specification
- **JSON**: http://localhost:8381/v3/api-docs
- **YAML**: http://localhost:8381/v3/api-docs.yaml

### Key Endpoints

#### Public Endpoints (No Authentication)
- `POST /api/auth/login` — User login
- `POST /api/auth/register` — User registration
- `POST /api/auth/forgot-password` — Password reset request
- `POST /api/payments/mpesa/callback` — M-Pesa callback
- `GET /api/v1/system/packages/active` — List active packages

#### Protected Endpoints (JWT Required)
- `GET /api/v1/customers` — Customer management
- `GET /api/v1/pppoe/accounts` — PPPoE account management
- `GET /api/v1/network-devices` — Network device management
- `POST /api/v1/hotspot/connect` — Hotspot authentication
- `POST /api/v1/payments/mpesa/stk-push` — Initiate M-Pesa payment
- `GET /api/v1/tickets` — Support ticket management
- `GET /api/v1/system/users` — System administration

## Project Structure

```
ibs-api/
├── src/main/java/com/ikonex/ibs_api/
│   ├── authentication/       # Auth & authorization
│   ├── customer/            # Customer & PPPoE management
│   ├── networkdevice/       # Network device management
│   ├── networkdiscovery/    # Router discovery
│   ├── notification/        # SMS & Email notifications
│   ├── paymentintegration/  # M-Pesa integration
│   ├── systemsetup/         # System administration
│   ├── tickets/             # Support tickets
│   ├── config/              # Application configuration
│   └── common/              # Shared utilities
├── src/main/resources/
│   ├── application.properties
│   ├── application.yml
│   ├── application-dev.yml
│   ├── application-prod.yml
│   └── db/migration/        # Flyway migrations
├── src/test/java/           # Test source
├── docker-compose.yml       # Docker services
├── Dockerfile               # Multi-stage Docker build
└── pom.xml                  # Maven build file
```

### Package Details

| Package | Status | Description |
|---------|--------|-------------|
| `authentication` | ✅ Active | JWT authentication, OTP |
| `customer` | ✅ Active | Customer & PPPoE management |
| `networkdevice` | ✅ Active | Mikrotik & WireGuard |
| `networkdiscovery` | ✅ Active | Router discovery |
| `notification` | ✅ Active | SMS & Email |
| `paymentintegration` | ✅ Active | M-Pesa integration |
| `systemsetup` | ✅ Active | Admin & RBAC |
| `tickets` | ✅ Active | Support tickets |
| `finance` | 🔜 Empty | Planned feature |
| `session` | 🔜 Empty | Planned feature |
| `userportal` | 🔜 Empty | Planned feature |

## Contributing

### Development Setup

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

### Code Style

- Follow Java naming conventions
- Use Lombok to reduce boilerplate
- Add proper JavaDoc comments
- Write unit tests for new features

### Pull Request Process

1. Update documentation if needed
2. Ensure the build passes (`mvn clean compile`)
3. Add tests for new functionality
4. Update CHANGELOG.md if applicable

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Contact

- **Project Maintainer**: [Your Name]
- **Email**: [your.email@example.com]
- **Issues**: [GitHub Issues](https://github.com/yourusername/ibs-api/issues)

## Additional Resources

- [Project Regression Analysis](PROJECT_REGRESSION_ANALYSIS.md) - Comprehensive technical documentation
- [Build Status](BUILD_STATUS.md) - Current build and test status
- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [M-Pesa Daraja API](https://developer.safaricom.co.ke/)

---

**Last Updated**: 2026-07-02
