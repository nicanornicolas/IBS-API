# IBS-API Project Regression Analysis

## Comprehensive Architecture, Configuration & Runtime Analysis

**Version**: 1.1  
**Date**: 2026-07-02  
**Project**: Internet Billing System (IBS) — ISP Billing & Core Orchestration Platform  
**Repository Base**: `/home/nyererenicolas/Downloads/IBS-API220620261031/ibs-api`  
**Verification Status**: Verified against actual codebase (2026-07-02)

---

## Table of Contents

1. [Project Overview](#1-project-overview)
2. [Technology Stack Analysis](#2-technology-stack-analysis)
3. [Project Structure Analysis](#3-project-structure-analysis)
4. [Configuration Analysis](#4-configuration-analysis)
5. [Core Dependencies](#5-core-dependencies)
6. [Database Schema Analysis](#6-database-schema-analysis)
7. [API Endpoint Structure](#7-api-endpoint-structure)
8. [Runtime Architecture](#8-runtime-architecture)
9. [Key Environment Variables & Configuration](#9-key-environment-variables--configuration)
10. [Build & Run Instructions](#10-build--run-instructions)
11. [Integration Points](#11-integration-points)
12. [Scheduled Tasks](#12-scheduled-tasks)
13. [Security Analysis](#13-security-analysis)
14. [Troubleshooting Guide](#14-troubleshooting-guide)
15. [Appendix A: Complete Entity Relationship Diagram](#appendix-a-complete-entity-relationship-diagram)
16. [Appendix B: API Flow Diagrams](#appendix-b-api-flow-diagrams)
17. [Appendix C: Mikrotik Integration Deep Dive](#appendix-c-mikrotik-integration-deep-dive)
18. [Appendix D: FreeRADIUS Configuration](#appendix-d-freeradius-configuration)
19. [Appendix E: Empty Packages Status](#appendix-e-empty-packages-status)

---

## 1. Project Overview

### 1.1 System Purpose

The Internet Billing System (IBS) API is a comprehensive ISP (Internet Service Provider) billing and core orchestration platform. It provides:

- **Customer Management**: Registration, authentication, and profile management
- **PPPoE/DSL Management**: Account creation, subscription management, package provisioning
- **RADIUS Authentication**: Integration with FreeRADIUS for PPPoE authentication
- **Mikrotik Router Management**: Centralized management of Mikrotik routers via API and WireGuard VPN
- **Hotspot Management**: Session creation, authentication, and bandwidth enforcement
- **Payment Integration**: M-Pesa (Safaricom Daraja API) for STK Push payments
- **Notification Services**: SMS (Africa's Talking) and Email (SMTP) notifications
- **Ticket System**: Customer support ticket management with SLA escalation
- **Network Discovery**: Automated discovery of network routers
- **System Administration**: RBAC, audit logging, system parameter configuration

### 1.2 High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                        CLIENTS / USERS                              │
│              (Web App, Mobile App, Mikrotik Routers)                │
└─────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────┐
│                          NGINX (Port 30)                            │
│                       Reverse Proxy / SSL                           │
└─────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────┐
│                    IBS-API (Spring Boot - Port 8381)               │
│                                                                     │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌─────────┐  │
│  │  Auth    │ │ Customer │ │ Network  │ │ Payment  │ │ Tickets │  │
│  │  Module  │ │  Module  │ │  Device  │ │ Integr.  │ │ Module  │  │
│  └──────────┘ └──────────┘ └──────────┘ └──────────┘ └─────────┘  │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌─────────┐  │
│  │ System   │ │ Notific. │ │ Network  │ │ Finance  │ │ User    │  │
│  │  Setup   │ │ Module   │ │ Discov.  │ │ (Empty)  │ │ Portal  │  │
│  └──────────┘ └──────────┘ └──────────┘ └──────────┘ └─────────┘  │
└─────────────────────────────────────────────────────────────────────┘
          │              │              │              │
          ▼              ▼              ▼              ▼
┌──────────┐    ┌─────────────┐  ┌──────────┐  ┌──────────────┐
│PostgreSQL│    │FreeRADIUS   │  │WireGuard │  │M-Pesa Daraja│
│Port 5432 │    │Ports 1812/13│  │Port 51820│  │  (External) │
└──────────┘    └─────────────┘  └──────────┘  └──────────────┘
                                    │
                                    ▼
                        ┌──────────────────────┐
                        │  Mikrotik Routers     │
                        │  (Port 8728 API)      │
                        └──────────────────────┘
```

---

## 2. Technology Stack Analysis

### 2.1 Core Technologies

| Component | Technology | Version |
|-----------|-----------|---------|
| Language | Java | 17 |
| Framework | Spring Boot | 3.5.11 |
| Build Tool | Apache Maven | 3.9.6+ |
| Database | PostgreSQL | 16 (Docker: 16-alpine) |
| Containerization | Docker & Docker Compose | 3.8 |
| VPN | WireGuard | Latest (linuxserver image) |
| RADIUS | FreeRADIUS | Latest |
| Reverse Proxy | Nginx | Alpine |
| API Documentation | SpringDoc OpenAPI | 2.8.9 |

### 2.2 Key Libraries & Frameworks

| Dependency | Purpose | Version |
|-----------|---------|---------|
| Spring Boot Starter Web | REST API framework | 3.5.11 |
| Spring Boot Starter Security | Authentication & authorization | 3.5.11 |
| Spring Boot Starter Data JPA | ORM / database access | 3.5.11 |
| Spring Boot Starter Validation | Request validation | 3.5.11 |
| Spring Boot Starter Mail | Email sending | 3.5.11 |
| Spring Boot Starter Cache | Caching | 3.5.11 |
| Spring Boot Starter Actuator | Health checks & monitoring | 3.5.11 |
| Spring Boot Starter WebFlux | Reactive HTTP client (M-Pesa) | 3.5.11 |
| PostgreSQL Driver | Database connectivity | Managed by Spring Boot |
| Flyway | Database migration | 10.21.0 |
| Flyway PostgreSQL | PostgreSQL dialect for Flyway | 10.21.0 |
| JJWT API | JWT token creation/validation | 0.11.5 |
| JJWT Implementation | JWT runtime | 0.11.5 |
| JJWT Jackson | JWT JSON serialization | 0.11.5 |
| Lombok | Boilerplate code reduction | 1.18.30 |
| SpringDoc OpenAPI | Swagger UI & API docs | 2.8.9 |
| H2 Database | In-memory database for tests | Managed by Spring Boot |

### 2.3 Spring Boot Configuration

- **JPA DDL Auto**: `validate` (does not auto-create tables; relies on Flyway)
- **Session Management**: Stateless (JWT-based)
- **Enable Scheduling**: Yes (`@EnableScheduling`)
- **Flyway**: Enabled with baseline-on-migrate and repair-on-migrate

---

## 3. Project Structure Analysis

### 3.1 Root Directory Layout

```
ibs-api/
├── pom.xml                          # Maven build file
├── Dockerfile                       # Multi-stage Docker build
├── docker-compose.yml               # Docker service orchestration
├── README.md                        # Quick start guide (minimal)
├── mvnw / mvnw.cmd                  # Maven wrapper scripts
├── HELP.md                          # Spring Boot generated help
├── .gitignore / .gitattributes      # Git configuration
├── .apt_generated/                  # Annotation processor output
├── target/                          # Build output
├── nginx/
│   └── nginx.conf                   # Nginx reverse proxy config
├── radius/
│   ├── clients.conf                 # FreeRADIUS NAS clients
│   └── mods-enabled/
│       └── sql                      # FreeRADIUS SQL module config
├── .vscode/                         # VS Code settings
└── src/
    ├── main/
    │   ├── java/com/ikonex/ibs_api/ # Java source
    │   └── resources/               # Configuration & static resources
    └── test/
        └── java/com/ikonex/ibs_api/ # Test source
```

### 3.2 Package Organization

```
com.ikonex.ibs_api/
│
├── IbsApiApplication.java                       # Main entry point
│
├── authentication/                               # Authentication & authorization
│   ├── controller/AuthController.java
│   ├── dto/ (LoginRequest, AuthResponse, RegisterRequest, etc.)
│   ├── entity/ (ApiUser, OtpToken, User)
│   ├── repository/ (ApiUserRepository, OtpTokenRepository, UserRepository)
│   └── service/ (AuthService, OtpService, SysAdminAuthService)
│
├── common/                                        # Shared utilities
│   ├── audit/AuditModules.java
│   ├── constants/AppConstants.java
│   ├── exception/ (ApiException, ErrorResponse, GlobalExceptionHandler)
│   └── response/ (ApiResponse, ResponseFactory)
│
├── config/                                        # Application configuration
│   ├── AppConfig.java
│   ├── SecurityConfig.java
│   ├── SwaggerConfig.java
│   ├── MpesaCallbackIpFilter.java
│   └── MpesaCallbackFilterConfig.java
│
├── customer/                                      # Customer & PPPoE management
│   ├── controller/ (CustomerController, PppoeController)
│   ├── dto/ (CustomerRequest, CustomerResponse, PppoeAccountRequest, etc.)
│   ├── entity/ (Customer, CustomerUser, NewUser, Subscriber, PppoeAccount, etc.)
│   ├── enums/ (PppoeAccountStatus, PppoePaymentStatus, etc.)
│   ├── repository/ (10 repositories)
│   ├── scheduler/ (DisconnectScheduler, ExpiryScheduler, SmsScheduler)
│   └── service/ (10 services: CustomerService, PppoeAccountService, etc.)
│
├── finance/                                       # EMPTY - Planned feature
│
├── networkdevice/                                 # Network device management
│   ├── client/MikrotikClient.java                 # Raw RouterOS API client
│   ├── controller/ (HotspotController, NetworkDeviceController, WireGuardController)
│   ├── dto/ (12 DTOs)
│   ├── entity/ (DeviceMacHistory, HotspotSession, NetworkDevice)
│   ├── exception/DeviceOfflineException.java
│   ├── repository/ (3 repositories)
│   ├── scheduler/ (DeviceHealthScheduler, DeviceStatusScheduler, SessionExpiryScheduler, SessionRecoveryService)
│   ├── service/ (5 services: HotspotService, NetworkDeviceService, etc.)
│   └── util/ (AesEncryptionUtil, TunnelIpAllocator)
│
├── networkdiscovery/                              # Router discovery
│   ├── controller/NetworkRouterController.java
│   ├── dto/ (6 DTOs)
│   ├── entity/ (NetworkCredential, NetworkRouter)
│   ├── enums/RouterActionType.java
│   ├── notification/RouterNotificationService.java
│   ├── repository/ (2 repositories)
│   ├── scheduler/RouterDiscoveryScheduler.java
│   └── service/ (2 services)
│
├── notification/                                  # SMS & Email notifications
│   ├── controller/NotificationProviderController.java
│   ├── dto/ (NotificationProviderRequest, NotificationProviderResponse)
│   ├── entity/NotificationProvider.java
│   ├── repository/NotificationProviderRepository.java
│   ├── service/ (AfricaTalkingSmsSenderService, EmailSenderService, etc.)
│   └── util/EncryptionUtil.java
│
├── paymentintegration/                            # M-Pesa payment integration
│   ├── config/MpesaConfig.java
│   ├── controller/TriggerPaymentController.java
│   ├── dto/ (5 DTOs)
│   ├── entity/TriggerPayment.java
│   ├── repository/TriggerPaymentRepository.java
│   └── service/ (MpesaService, TriggerPaymentService)
│
├── security/                                      # JWT security
│   ├── jwt/ (JwtAuthenticationFilter, JwtUtil)
│   └── service/ (EMPTY)
│
├── session/                                       # EMPTY - Planned feature
│
├── systemsetup/                                   # System administration
│   ├── controller/ (4 controllers: AuditLogController, NetPackageController, SystemSetupController, SystemUserController)
│   ├── dto/ (13 DTOs)
│   ├── entity/ (8 entities: AuditLog, MenuItem, NetPackage, Role, etc.)
│   ├── repository/ (8 repositories)
│   └── service/ (7 services: AuditLogService, SystemUserService, etc.)
│
├── tickets/                                       # Support ticket system
│   ├── controller/TicketController.java
│   ├── dto/ (4 DTOs)
│   ├── entity/ (Ticket, TicketComment)
│   ├── enums/ (TicketPriority, TicketStatus)
│   ├── repository/ (2 repositories)
│   ├── scheduler/SlaEscalationScheduler.java
│   └── service/TicketService.java
│
├── userportal/                                    # EMPTY - Planned feature
│
└── util/                                          # Shared utilities
```

### 3.3 Key Files Inventory

| File | Path | Purpose |
|------|------|---------|
| **pom.xml** | `./pom.xml` | Maven project configuration |
| **Dockerfile** | `./Dockerfile` | Multi-stage Docker build (Maven + Temurin 17) |
| **docker-compose.yml** | `./docker-compose.yml` | All Docker services |
| **application.yml** | `src/main/resources/application.yml` | Base YAML config |
| **application.properties** | `src/main/resources/application.properties` | Base properties (secrets, config) |
| **application-dev.yml** | `src/main/resources/application-dev.yml` | Dev profile (local PostgreSQL, mock WireGuard) |
| **application-prod.yml** | `src/main/resources/application-prod.yml` | Prod profile (Docker PostgreSQL, real WireGuard) |
| **application-uat.yml** | `src/main/resources/application-uat.yml` | UAT profile (uat-db) |
| **ppp.sql** | `src/main/resources/db/migration/ppp.sql` | Network packages table |
| **otp2.sql** | `src/main/resources/db/migration/otp2.sql` | OTP-related migration |
| **notification_alter.sql** | `src/main/resources/db/migration/notification_alter.sql` | Notification table alteration |
| **nginx.conf** | `nginx/nginx.conf` | Nginx proxy config (port 80 → 8381) |
| **sql (mods-enabled)** | `radius/mods-enabled/sql` | FreeRADIUS SQL module config |
| **clients.conf** | `radius/clients.conf` | FreeRADIUS NAS client definitions |
| **mikrotik_hotspot_guide.md** | `src/main/resources/commands-mikrotik/` | Mikrotik hotspot configuration guide |

---

## 4. Configuration Analysis

### 4.1 Application Profiles

The application uses Spring Profiles for environment-specific configuration:

| Profile | File | Database URL | WireGuard Mode | Primary Use |
|---------|------|--------------|----------------|-------------|
| `dev` | `application-dev.yml` | `jdbc:postgresql://localhost:5432/ibsv1` | Mock (`mock=true`) | Local development |
| `prod` | `application-prod.yml` | `jdbc:postgresql://ibs-postgres:5432/ibsdb` | Real (`mock=false`) | Production deployment |
| `uat` | `application-uat.yml` | `jdbc:postgresql://uat-db:5432/ibs_uat` | (inherits from base) | User acceptance testing |

### 4.2 Configuration File Loading Order

1. **application.properties** — Base properties (always loaded, highest priority)
2. **application.yml** — Sets `spring.profiles.active=dev`
3. **application-{profile}.yml** — Profile-specific overrides

### 4.3 Base Configuration (`application.properties`)

```properties
# Flyway Migration
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
spring.flyway.baseline-on-migrate=true
spring.flyway.repair-on-migrate=true
spring.flyway.out-of-order=true

# JPA / Hibernate
spring.jpa.hibernate.ddl-auto=validate

# JWT
jwt.secret=K7gNU3sdo+OL0wNhqoVWhr3g6s1xYv72ol/pe/Unols=
jwt.expiration-ms=60000

# Encryption
encryption.secret-key=iBsS3cr3tK3y1234
mikrotik.encryption.key=ikonex-mikrotik-key-32chars!!!!!

# Swagger / OpenAPI
springdoc.swagger-ui.url=/v3/api-docs
springdoc.swagger-ui.config-url=/v3/api-docs/swagger-config
springdoc.swagger-ui.disable-swagger-default-url=true

# Server
server.forward-headers-strategy=framework
server.use-forward-headers=true

# M-Pesa (Sandbox)
mpesa.consumer-key=ka60CZxbCignXUMgz6XEKk1CnkRX9YmAAKNMVfpgumOeP8jw
mpesa.consumer-secret=urW7mGq4m39Re0ci4SEgVk2pWYTNOf3nf1ynOgyrUHJZaDhUTntua4qUt9J0IJpk
mpesa.shortcode=174379
mpesa.passkey=bfb279f9aa9bdbcf158e97dd71a467cd2e0c893059b10f78e6b72ada1ed2c919
mpesa.auth-url=https://sandbox.safaricom.co.ke/oauth/v1/generate?grant_type=client_credentials
mpesa.stk-push-url=https://sandbox.safaricom.co.ke/mpesa/stkpush/v1/processrequest
mpesa.callback-url=https://yourdomain.com/api/payments/mpesa/callback

# WireGuard
wireguard.server.ip=184.168.21.114
wireguard.mock=true
wireguard.config.path=C:/dev/mock/wg0.conf
wireguard.server.public-key=MOCK_SERVER_PUBLIC_KEY
wireguard.server.endpoint=184.168.21.114:51820
wireguard.tunnel.base-ip=10.8.0.0/24

# Mikrotik
mikrotik.connection.timeout=10000
```

### 4.4 Dev Profile (`application-dev.yml`)

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/ibsv1
    username: postgres
    password: pass@word1

wireguard:
  mock: true
  config:
    path: C:/dev/mock/wg0.conf
  server:
    public-key: MOCK_SERVER_PUBLIC_KEY
    endpoint: 184.168.21.114:51820
  tunnel:
    base-ip: 10.20.20
```

### 4.5 Prod Profile (`application-prod.yml`)

```yaml
spring:
  datasource:
    url: jdbc:postgresql://ibs-postgres:5432/ibsdb
    username: ibsuser
    password: ibspass

wireguard:
  mock: false
  config:
    path: /etc/wireguard/wg0.conf
  billing:
    config:
      path: /etc/wireguard/wg-billing.conf
  tunnel:
    base-ip: 192.168.216
    start-index: 4
```

### 4.6 UAT Profile (`application-uat.yml`)

```yaml
spring:
  datasource:
    url: jdbc:postgresql://uat-db:5432/ibs_uat
    username: uatuser
    password: uatpass
```

### 4.7 Base YAML Config (`application.yml`)

```yaml
spring:
  application:
    name: ibs-api
  profiles:
    active: dev
  jpa:
    hibernate:
      ddl-auto: none
    show-sql: false
  flyway:
    enabled: true
    baseline-on-migrate: true
    locations: classpath:db/migration
```

### 4.8 Security Configuration

```java
// SecurityConfig.java
http
  .cors(cors -> cors.configurationSource(corsConfigurationSource()))
  .csrf(csrf -> csrf.disable())
  .sessionManagement(session -> session.sessionCreationPolicy(STATELESS))
  .authorizeHttpRequests(auth -> auth
    .requestMatchers(
      "/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html",
      "/api/auth/**", "/api/v1/auth/**",
      "/api/payments/mpesa/callback",
      "/hotspot/**", "/api/hotspot/**", "/api/v1/hotspot/**",
      "/api/pppoe/**", "/api/v1/pppoe/**",
      "/api/v1/system/packages/active"
    ).permitAll()
    .anyRequest().authenticated()
  )
  .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
  .formLogin(form -> form.disable());

// CORS: Allow all origins, methods, headers with credentials
// Password Encoder: BCrypt
```

---

## 5. Core Dependencies

| Group | Artifact | Version | Scope | Purpose |
|-------|----------|---------|-------|---------|
| org.springframework.boot | spring-boot-starter-web | 3.5.11 | compile | REST API |
| org.springframework.boot | spring-boot-starter-security | 3.5.11 | compile | AuthN/AuthZ |
| org.springframework.boot | spring-boot-starter-data-jpa | 3.5.11 | compile | ORM |
| org.springframework.boot | spring-boot-starter-validation | 3.5.11 | compile | Bean validation |
| org.springframework.boot | spring-boot-starter-mail | 3.5.11 | compile | Email sending |
| org.springframework.boot | spring-boot-starter-cache | 3.5.11 | compile | Caching |
| org.springframework.boot | spring-boot-starter-actuator | 3.5.11 | compile | Health/metrics |
| org.springframework.boot | spring-boot-starter-webflux | 3.5.11 | compile | Reactive HTTP client |
| org.postgresql | postgresql | — | compile | JDBC driver |
| org.flywaydb | flyway-core | 10.21.0 | compile | DB migrations |
| org.flywaydb | flyway-database-postgresql | 10.21.0 | compile | PostgreSQL dialect |
| io.jsonwebtoken | jjwt-api | 0.11.5 | compile | JWT API |
| io.jsonwebtoken | jjwt-impl | 0.11.5 | runtime | JWT implementation |
| io.jsonwebtoken | jjwt-jackson | 0.11.5 | runtime | JWT JSON |
| org.projectlombok | lombok | 1.18.30 | compile (optional) | Code generation |
| org.springdoc | springdoc-openapi-starter-webmvc-ui | 2.8.9 | compile | Swagger UI |
| com.h2database | h2 | — | test | In-memory DB for tests |
| org.springframework.boot | spring-boot-starter-test | 3.5.11 | test | Test framework |
| io.projectreactor | reactor-test | — | test | Reactive test |
| org.springframework.security | spring-security-test | — | test | Security test |

---

## 6. Database Schema Analysis

### 6.1 Flyway Migration Scripts

Located at `src/main/resources/db/migration/`:

| Migration File | Purpose |
|---------------|---------|
| `ppp.sql` | Creates `net_packages` table and sequence |
| `otp2.sql` | OTP token management tables |
| `notification_alter.sql` | Alterations to notification provider tables |

### 6.2 Known Database Entities

#### Authentication Module
- **`users`** — System users with login credentials
- **`api_users`** — API-level user accounts
- **`otp_tokens`** — One-time password tokens for password reset

#### Customer Module
- **`customers`** — ISP customer profiles
- **`customer_users`** — Additional customer user accounts
- **`new_users`** — Pending/new user registrations
- **`subscribers`** — Subscriber records
- **`pppoe_accounts`** — PPPoE login accounts
- **`pppoe_subscriptions`** — Active/expired PPPoE subscriptions
- **`pppoe_packages`** — Internet package definitions
- **`pppoe_payments`** — Payment records
- **`pppoe_radius_logs`** — RADIUS authentication logs
- **`pppoe_alert_config`** — Alert configuration for PPPoE

#### Network Device Module
- **`network_device`** — Mikrotik router records
- **`hotspot_sessions`** — Active hotspot sessions
- **`device_mac_history`** — MAC address history per device

#### Network Discovery Module
- **`network_routers`** — Discovered router records
- **`network_credentials`** — Router access credentials

#### Notification Module
- **`notification_providers`** — SMS/Email provider configurations

#### Payment Integration Module
- **`trigger_payments`** — M-Pesa payment transaction records

#### System Setup Module
- **`system_users`** — System administration users
- **`roles`** — Role definitions
- **`menu_items`** — Menu/UI navigation items
- **`role_menu_permissions`** — Role-menu permission mappings
- **`audit_logs`** — System audit trail
- **`sys_parameters`** — System configuration parameters
- **`net_packages`** — Network package definitions (from Flyway migration)

#### Tickets Module
- **`tickets`** — Support ticket records
- **`ticket_comments`** — Ticket comment history

### 6.3 Database Sequences

| Sequence Name | Used By |
|---------------|---------|
| `customers_idxno_seq` | `Customer.idxno` |
| `net_packages_idxno_seq` | `NetPackage.idxno` |

### 6.4 Key Table Structures

#### `net_packages` (from Flyway migration `ppp.sql`)

```sql
CREATE SEQUENCE IF NOT EXISTS net_packages_idxno_seq;
CREATE TABLE IF NOT EXISTS net_packages (
    idxno BIGINT NOT NULL DEFAULT nextval('net_packages_idxno_seq'),
    package_name VARCHAR(150) NOT NULL,
    price NUMERIC(10,2) NOT NULL,
    package_category VARCHAR(50),          -- Hourly, Daily, Weekly, Monthly, Special Offers, Unlimited
    validity_type VARCHAR(20),             -- Min, hours, days, weeks, months
    validity_value INTEGER,                -- e.g., 1, 2, 3
    bandwidth_type VARCHAR(50),            -- e.g., kbps, mbps, gbps
    active_status BOOLEAN DEFAULT TRUE,
    speed_download INTEGER,
    speed_upload INTEGER,
    enable_burst BOOLEAN DEFAULT FALSE,
    rate_limit VARCHAR(50),
    burst_limit VARCHAR(50),
    burst_threshold VARCHAR(50),
    burst_time VARCHAR(50),
    date_created TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    approved_by VARCHAR(100),
    is_approved BOOLEAN DEFAULT FALSE,
    PRIMARY KEY (idxno)
);
```

---

## 7. API Endpoint Structure

### 7.1 Public Endpoints (No Authentication Required)

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/auth/login` | User login |
| POST | `/api/auth/register` | User registration |
| POST | `/api/auth/forgot-password` | Password reset request |
| POST | `/api/auth/reset-password` | Password reset |
| POST | `/api/v1/auth/sysadmin/login` | System admin login |
| POST | `/api/v1/auth/sysadmin/verify-otp` | OTP verification for admin |
| POST | `/api/payments/mpesa/callback` | M-Pesa payment callback |
| GET/POST | `/hotspot/**` | Hotspot authentication |
| POST | `/api/pppoe/**` | PPPoE account management |
| GET | `/api/v1/system/packages/active` | Active package listing |
| GET | `/swagger-ui/**` | Swagger UI documentation |
| GET | `/v3/api-docs/**` | OpenAPI specification |

### 7.2 Protected Endpoints (JWT Required)

#### Customer Management
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/customers` | Create customer |
| GET | `/api/v1/customers` | List customers |
| GET | `/api/v1/customers/{id}` | Get customer by ID |
| PUT | `/api/v1/customers/{id}` | Update customer |
| DELETE | `/api/v1/customers/{id}` | Delete customer |

#### PPPoE Account Management
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/pppoe/accounts` | Create PPPoE account |
| GET | `/api/v1/pppoe/accounts` | List PPPoE accounts |
| GET | `/api/v1/pppoe/accounts/{id}` | Get PPPoE account |
| PUT | `/api/v1/pppoe/accounts/{id}` | Update PPPoE account |
| POST | `/api/v1/pppoe/subscriptions` | Create subscription |
| POST | `/api/v1/pppoe/packages` | Create package |
| GET | `/api/v1/pppoe/packages` | List packages |
| POST | `/api/v1/pppoe/assign-package` | Assign package to customer |

#### Network Device Management
| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/v1/network-devices` | List devices |
| GET | `/api/v1/network-devices/{id}` | Get device by ID |
| PATCH | `/api/v1/network-devices/{id}` | Update device |
| DELETE | `/api/v1/network-devices/{id}` | Delete device |
| POST | `/api/v1/network-devices/register` | WireGuard registration |

#### Hotspot Management
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/hotspot/connect` | Hotspot login |
| POST | `/api/v1/hotspot/payment` | Hotspot payment |
| GET | `/api/v1/hotspot/sessions` | List hotspot sessions |

#### Payment Management
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/payments/mpesa/stk-push` | Initiate STK Push |
| GET | `/api/v1/payments/{id}` | Get payment status |
| GET | `/api/v1/payments` | List payments |

#### Network Discovery
| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/v1/network-routers/discover` | Discover routers |
| POST | `/api/v1/network-routers/{id}/finalize` | Finalize router setup |

#### Ticket Management
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/tickets` | Create ticket |
| GET | `/api/v1/tickets` | List tickets |
| GET | `/api/v1/tickets/{id}` | Get ticket |
| POST | `/api/v1/tickets/{id}/comments` | Add comment |
| PUT | `/api/v1/tickets/{id}` | Update ticket |

#### System Setup
| Method | Path | Description |
|--------|------|-------------|
| GET/POST | `/api/v1/system/audit-logs` | Audit log management |
| GET/POST | `/api/v1/system/roles` | Role management |
| GET/POST | `/api/v1/system/menu-items` | Menu configuration |
| GET/POST | `/api/v1/system/users` | System user management |
| GET/POST | `/api/v1/system/packages` | Package management |
| GET/POST | `/api/v1/system/parameters` | System parameters |

#### Notification Providers
| Method | Path | Description |
|--------|------|-------------|
| GET/POST | `/api/v1/notification-providers` | Provider management |
| PUT/DELETE | `/api/v1/notification-providers/{id}` | Provider CRUD |

---

## 8. Runtime Architecture

### 8.1 Docker Services

#### Service: `ibs-api` (Spring Boot Application)
- **Image**: Built from `Dockerfile` (multi-stage: Maven build → Temurin 17 JRE)
- **Container Name**: `ibs-api`
- **Network Mode**: `host` (uses host network directly)
- **Port**: 8381
- **Dependencies**: db (healthy), wireguard (started)
- **Environment**:
  - `SPRING_PROFILES_ACTIVE=dev`
  - `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ibsdb`
  - `SPRING_DATASOURCE_USERNAME=ibsuser`
  - `SPRING_DATASOURCE_PASSWORD=ibspass`

#### Service: `db` (PostgreSQL)
- **Image**: `postgres:16-alpine`
- **Container Name**: `ibs-postgres`
- **Port**: 5432 (exposed)
- **Database**: `ibsdb`
- **Health Check**: `pg_isready -U ibsuser -d ibsdb`
- **Volume**: `postgres_data:/var/lib/postgresql/data`

#### Service: `wireguard` (VPN Server)
- **Image**: `lscr.io/linuxserver/wireguard:latest`
- **Container Name**: `ibs-wireguard`
- **Capabilities**: `NET_ADMIN`, `SYS_MODULE`
- **Port**: 51820/UDP
- **Peers**: mikrotik1, mikrotik2, mikrotik3
- **Subnet**: 10.8.0.0
- **Volume**: `./wireguard/config:/config`

#### Service: `radius` (FreeRADIUS)
- **Image**: `freeradius/freeradius-server:latest`
- **Container Name**: `ibs-radius`
- **Ports**: 1812/UDP (authentication), 1813/UDP (accounting)
- **Volume**: `./radius:/etc/freeradius/3.0`
- **Dependencies**: db (healthy)

#### Service: `nginx` (Reverse Proxy)
- **Image**: `nginx:alpine`
- **Container Name**: `ibs-nginx`
- **Port**: 30 (maps to container port 80)
- **Volume**: `./nginx/nginx.conf:/etc/nginx/conf.d/default.conf`
- **Dependencies**: ibs-api

### 8.2 Network Architecture

```
Internet/WAN
    │
    ├── Port 51820/UDP → WireGuard VPN (peers: mikrotik1,2,3)
    ├── Port 30 → Nginx → localhost:8381 → Spring Boot API
    ├── Port 1812/UDP → FreeRADIUS (RADIUS authentication)
    └── Port 1813/UDP → FreeRADIUS (RADIUS accounting)

Docker Internal Network:
    ┌─────────────────────────────────────────────────┐
    │  Host Network (network_mode: "host")            │
    │                                                  │
    │  WireGuard Tunnel: 10.8.0.0/24                  │
    │  WireGuard Billing Tunnel: 192.168.216.0/24     │
    │                                                  │
    │  PostgreSQL: localhost:5432                      │
    │  API:          localhost:8381                    │
    │  Nginx:        localhost:30 → localhost:8381    │
    │  FreeRADIUS:   localhost:1812-1813/UDP           │
    │  WireGuard:    51820/UDP                         │
    └─────────────────────────────────────────────────┘
```

### 8.3 Data Flow Diagrams

#### Customer Registration Flow
```
Client → Nginx (Port 30) → Spring Boot API (8381) → PostgreSQL (5432)
```

#### PPPoE Authentication Flow
```
Mikrotik Router → FreeRADIUS (1812 UDP) → PostgreSQL → RADIUS Response
```

#### Payment Flow
```
Client → API → M-Pesa Daraja API (External) → API Callback → PostgreSQL
```

#### Device Management Flow
```
API → WireGuard Tunnel → Mikrotik Router (8728 API)
```

---

## 9. Key Environment Variables & Configuration

### 9.1 Configuration File Hierarchy

Spring Boot loads configuration in this order (later sources override earlier):

1. **Command-line arguments** (`--spring.profiles.active=prod`)
2. **Java System properties** (`-Dspring.datasource.url=...`)
3. **OS environment variables** (`SPRING_DATASOURCE_URL=...`)
4. **Profile-specific properties** (`application-{profile}.yml`)
5. **Application properties** (`application.properties`, `application.yml`)

### 9.2 Complete Environment Variable Reference

#### Core Application

| Variable | Default | Description |
|----------|---------|-------------|
| `SPRING_PROFILES_ACTIVE` | `dev` | Active Spring profile (dev/prod/uat) |
| `SERVER_PORT` | `8381` | HTTP server port |
| `SERVER_FORWARD_HEADERS_STRATEGY` | `framework` | Forwarded headers strategy |
| `SPRING_APPLICATION_NAME` | `ibs-api` | Application name |

#### Database (PostgreSQL)

| Variable | Default (dev) | Default (prod) |
|----------|---------------|----------------|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/ibsv1` | `jdbc:postgresql://ibs-postgres:5432/ibsdb` |
| `SPRING_DATASOURCE_USERNAME` | `postgres` | `ibsuser` |
| `SPRING_DATASOURCE_PASSWORD` | `pass@word1` | `ibspass` |
| `SPRING_DATASOURCE_DRIVER_CLASS_NAME` | `org.postgresql.Driver` | `org.postgresql.Driver` |

#### JPA / Hibernate

| Variable | Default | Description |
|----------|---------|-------------|
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `validate` | DDL strategy (validate/none) |
| `SPRING_JPA_SHOW_SQL` | `false` | SQL logging |

#### Flyway

| Variable | Default | Description |
|----------|---------|-------------|
| `SPRING_FLYWAY_ENABLED` | `true` | Enable Flyway migrations |
| `SPRING_FLYWAY_LOCATIONS` | `classpath:db/migration` | Migration scripts location |
| `SPRING_FLYWAY_BASELINE_ON_MIGRATE` | `true` | Auto-baseline existing DB |
| `SPRING_FLYWAY_REPAIR_ON_MIGRATE` | `true` | Auto-repair migration history |
| `SPRING_FLYWAY_OUT_OF_ORDER` | `true` | Allow out-of-order migrations |

#### JWT Security

| Variable | Default | Description |
|----------|---------|-------------|
| `JWT_SECRET` | `K7gNU3sdo+OL0wNhqoVWhr3g6s1xYv72ol/pe/Unols=` | JWT signing secret |
| `JWT_EXPIRATION_MS` | `60000` | Token expiration in milliseconds |

#### Encryption Keys

| Variable | Default | Description |
|----------|---------|-------------|
| `ENCRYPTION_SECRET_KEY` | `iBsS3cr3tK3y1234` | General encryption key |
| `MIKROTIK_ENCRYPTION_KEY` | `ikonex-mikrotik-key-32chars!!!!!` | Mikrotik password encryption |

#### WireGuard VPN

| Variable | Default (dev) | Default (prod) | Description |
|----------|---------------|----------------|-------------|
| `WIREGUARD_MOCK` | `true` | `false` | Enable mock mode for development |
| `WIREGUARD_CONFIG_PATH` | `C:/dev/mock/wg0.conf` | `/etc/wireguard/wg0.conf` | Main WireGuard config |
| `WIREGUARD_BILLING_CONFIG_PATH` | — | `/etc/wireguard/wg-billing.conf` | Billing WireGuard config |
| `WIREGUARD_SERVER_PUBLIC_KEY` | `MOCK_SERVER_PUBLIC_KEY` | — | Server's WireGuard public key |
| `WIREGUARD_SERVER_ENDPOINT` | `184.168.21.114:51820` | — | Server's WireGuard endpoint |
| `WIREGUARD_SERVER_IP` | `184.168.21.114` | — | Server IP for Mikrotik VPN config |
| `WIREGUARD_TUNNEL_BASE_IP` | `10.20.20` | `192.168.216` | Base IP for tunnel allocation |
| `WIREGUARD_TUNNEL_START_INDEX` | — | `4` | Starting index for IP allocation |

#### M-Pesa Daraja API

| Variable | Default | Description |
|----------|---------|-------------|
| `MPESA_CONSUMER_KEY` | `ka60CZxbCignXUMgz6XEKk1CnkRX9YmAAKNMVfpgumOeP8jw` | API consumer key |
| `MPESA_CONSUMER_SECRET` | `urW7mGq4m39Re0ci4SEgVk2pWYTNOf3nf1ynOgyrUHJZaDhUTntua4qUt9J0IJpk` | API consumer secret |
| `MPESA_SHORTCODE` | `174379` | Paybill/Till shortcode |
| `MPESA_PASSKEY` | `bfb279f9aa9bdbcf158e97dd71a467cd2e0c893059b10f78e6b72ada1ed2c919` | Online passkey |
| `MPESA_AUTH_URL` | `https://sandbox.safaricom.co.ke/oauth/v1/generate?grant_type=client_credentials` | OAuth token URL |
| `MPESA_STK_PUSH_URL` | `https://sandbox.safaricom.co.ke/mpesa/stkpush/v1/processrequest` | STK Push endpoint |
| `MPESA_CALLBACK_URL` | `https://yourdomain.com/api/payments/mpesa/callback` | Payment callback URL |

#### Email (SMTP)

| Variable | Description |
|----------|-------------|
| `SPRING_MAIL_HOST` | SMTP server host |
| `SPRING_MAIL_PORT` | SMTP server port |
| `SPRING_MAIL_USERNAME` | SMTP username |
| `SPRING_MAIL_PASSWORD` | SMTP password |
| `SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH` | Enable SMTP authentication |
| `SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE` | Enable STARTTLS |

#### Africa's Talking SMS

| Variable | Description |
|----------|-------------|
| `AFRICASTALKING_USERNAME` | Africa's Talking username |
| `AFRICASTALKING_API_KEY` | Africa's Talking API key |
| `AFRICASTALKING_SENDER` | SMS sender ID |

#### Mikrotik

| Variable | Default | Description |
|----------|---------|-------------|
| `MIKROTIK_CONNECTION_TIMEOUT` | `10000` | API connection timeout in ms |
| `MIKROTIK_ENCRYPTION_KEY` | `ikonex-mikrotik-key-32chars!!!!!` | Password encryption key |

### 9.3 Sourcing Environment Variables

#### Linux/macOS (Bash/Zsh)

```bash
# Method 1: Export individual variables
export SPRING_PROFILES_ACTIVE=dev
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ibsv1
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=pass@word1

# Method 2: Inline with java command
SPRING_PROFILES_ACTIVE=dev SPRING_DATASOURCE_URL=jdbc:postgresql://... java -jar app.jar

# Method 3: Using .env file
cat > .env << 'EOF'
SPRING_PROFILES_ACTIVE=dev
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ibsv1
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=pass@word1
JWT_SECRET=your-secret-here
WIREGUARD_MOCK=true
EOF

# Load .env file
set -a && source .env && set +a

# Method 4: Using systemd service
sudo mkdir -p /etc/ibs-api
sudo cp .env /etc/ibs-api/ibs-api.conf
```

#### Windows (PowerShell)

```powershell
$env:SPRING_PROFILES_ACTIVE="dev"
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/ibsv1"
$env:SPRING_DATASOURCE_USERNAME="postgres"
$env:SPRING_DATASOURCE_PASSWORD="pass@word1"
```

#### Windows (Command Prompt)

```cmd
set SPRING_PROFILES_ACTIVE=dev
set SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ibsv1
```

#### Docker Compose (environment section)

```yaml
services:
  ibs-api:
    build: .
    environment:
      - SPRING_PROFILES_ACTIVE=dev
      - SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ibsdb
      - SPRING_DATASOURCE_USERNAME=ibsuser
      - SPRING_DATASOURCE_PASSWORD=ibspass
      - JWT_SECRET=${JWT_SECRET}
      - WIREGUARD_MOCK=${WIREGUARD_MOCK:-true}
```

#### Docker Compose (.env file)

```bash
# Create .env file in docker-compose.yml directory
cat > .env << 'EOF'
SPRING_PROFILES_ACTIVE=dev
JWT_SECRET=my-super-secret-key
WIREGUARD_MOCK=true
EOF

# Docker Compose automatically loads .env file
docker-compose up -d
```

---

## 10. Build & Run Instructions

### 10.1 Prerequisites

| Tool | Version | Purpose |
|------|---------|---------|
| Java JDK | 17+ | Compile and run |
| Apache Maven | 3.9+ (or use `mvnw`) | Build automation |
| Docker | 24+ | Containerized deployment |
| Docker Compose | 2.20+ | Multi-service orchestration |
| PostgreSQL | 16+ | Database (Docker or local) |

### 10.2 Option A: Run with Docker Compose (Full Stack)

This starts all 5 Docker services: WireGuard, API, PostgreSQL, FreeRADIUS, Nginx.

```bash
# 1. Navigate to project root
cd /home/nyererenicolas/Downloads/IBS-API220620261031/ibs-api

# 2. Build the application image
docker-compose build

# 3. Start all services in detached mode
docker-compose up -d

# 4. Verify services are running
docker-compose ps
# Expected:
# Name                   State   Ports
# ibs-api                Up      8381
# ibs-postgres           Up      5432
# ibs-wireguard          Up      51820/udp
# ibs-radius             Up      1812/udp, 1813/udp
# ibs-nginx              Up      0.0.0.0:30->80/tcp

# 5. View application logs
docker-compose logs -f ibs-api

# 6. Check health
curl http://localhost:8381/actuator/health

# 7. Stop all services
docker-compose down

# To also remove volumes (database data):
docker-compose down -v
```

### 10.3 Option B: Run Spring Boot Locally (API Only)

#### Step 1: Start PostgreSQL

```bash
# Using Docker for PostgreSQL only:
docker run -d \
  --name ibs-postgres \
  -e POSTGRES_DB=ibsv1 \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=pass@word1 \
  -p 5432:5432 \
  postgres:16-alpine

# Verify connection:
psql -U postgres -h localhost -d ibsv1 -c "SELECT 1;"
```

#### Step 2: Set Environment Variables

```bash
export SPRING_PROFILES_ACTIVE=dev
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ibsv1
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=pass@word1
export WIREGUARD_MOCK=true
```

#### Step 3: Build and Run

```bash
# Build the application
mvn clean package -DskipTests

# Run the JAR directly
java -jar target/ibs-api-0.0.1-SNAPSHOT.jar

# OR run with Maven:
mvn spring-boot:run

# OR run with system properties (overriding everything):
java -jar target/ibs-api-0.0.1-SNAPSHOT.jar \
  --spring.profiles.active=dev \
  --spring.datasource.url=jdbc:postgresql://localhost:5432/ibsv1 \
  --spring.datasource.username=postgres \
  --spring.datasource.password=pass@word1
```

### 10.4 Option C: Run with IDE

#### IntelliJ IDEA
1. File → Open → Select `pom.xml` → Open as Project
2. Wait for Maven import to complete
3. Edit Run Configuration:
   - Main class: `com.ikonex.ibs_api.IbsApiApplication`
   - Active profiles: `dev`
   - Environment variables:
     ```
     SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ibsv1;
     SPRING_DATASOURCE_USERNAME=postgres;
     SPRING_DATASOURCE_PASSWORD=pass@word1;
     WIREGUARD_MOCK=true
     ```
4. Run/Debug the application

#### Eclipse / Spring Tool Suite
1. File → Import → Existing Maven Projects
2. Select project root
3. Right-click project → Run As → Spring Boot App
4. Configure VM arguments: `-Dspring.profiles.active=dev`

#### VS Code
1. Install extensions: Extension Pack for Java, Spring Boot Extension Pack
2. Open project folder
3. Press F5 → Select "Spring Boot" configuration
4. Set environment variables in `launch.json`:

```json
{
  "configurations": [
    {
      "type": "java",
      "name": "IbsApiApplication",
      "mainClass": "com.ikonex.ibs_api.IbsApiApplication",
      "env": {
        "SPRING_PROFILES_ACTIVE": "dev",
        "SPRING_DATASOURCE_URL": "jdbc:postgresql://localhost:5432/ibsv1",
        "SPRING_DATASOURCE_USERNAME": "postgres",
        "SPRING_DATASOURCE_PASSWORD": "pass@word1"
      }
    }
  ]
}
```

### 10.5 Database Migration (Flyway)

Flyway runs automatically on application startup. To manage migrations manually:

```bash
# Run migrations
./mvnw flyway:migrate

# Baseline an existing database
./mvnw flyway:baseline

# Repair migration history (if checksums don't match)
./mvnw flyway:repair

# Check migration status
./mvnw flyway:info

# Manually trigger migration after application start:
curl -X POST http://localhost:8381/actuator/flyway
```

### 10.6 Verifying the Setup

```bash
# 1. Check API health
curl http://localhost:8381/actuator/health
# Expected: {"status":"UP"}

# 2. Access Swagger UI
open http://localhost:8381/swagger-ui.html

# 3. Test authentication
curl -X POST http://localhost:8381/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
# Expected: {"token":"eyJhbGciOiJIUzI1NiJ9...", ...}

# 4. Verify database connection (via Actuator)
curl http://localhost:8381/actuator/health | jq .
# Expected: "db": {"status": "UP", "database": "PostgreSQL", "validationQuery": "SELECT 1"}
```

### 10.7 Access Points Summary

| Service | URL | Port |
|---------|-----|------|
| API (Direct) | `http://localhost:8381` | 8381 |
| API (Via Nginx) | `http://localhost:30` | 30 |
| Swagger UI | `http://localhost:8381/swagger-ui.html` | 8381 |
| OpenAPI Spec | `http://localhost:8381/v3/api-docs` | 8381 |
| Actuator Health | `http://localhost:8381/actuator/health` | 8381 |
| PostgreSQL | `localhost:5432` | 5432 |
| FreeRADIUS Auth | `localhost:1812/udp` | 1812 UDP |
| FreeRADIUS Accounting | `localhost:1813/udp` | 1813 UDP |
| WireGuard VPN | `localhost:51820/udp` | 51820 UDP |

---

## 11. Integration Points

### 11.1 Mikrotik RouterOS API

- **Protocol**: Custom binary protocol over TCP
- **Default Port**: 8728
- **Connection**: Socket-based with 10-second timeout
- **Authentication**: Username/password sent with `/login` command
- **Commands**: RouterOS CLI commands over API (e.g., `/interface/wireguard/print`)
- **Security**: Device credentials are encrypted using AES (`AesEncryptionUtil`)
- **Tunnel**: API calls go through WireGuard VPN tunnel for security

### 11.2 FreeRADIUS

- **Protocol**: RADIUS (RFC 2865/2866)
- **Ports**: 1812/UDP (authentication), 1813/UDP (accounting)
- **Docker Integration**: Runs as a separate Docker container (`ibs-radius`)
- **SQL Backend**: Uses `rlm_sql_postgresql` to query the IBS database
- **Client Authentication**: Reads NAS clients from database (`read_clients = yes`)
- **Configuration Files**:
  - `radius/clients.conf` — NAS client definitions
  - `radius/mods-enabled/sql` — SQL module configuration

### 11.3 M-Pesa Daraja API (Safaricom)

- **Provider**: Safaricom (Kenya)
- **API**: Daraja API v2
- **Endpoints Used**:
  - OAuth Token: `https://sandbox.safaricom.co.ke/oauth/v1/generate`
  - STK Push: `https://sandbox.safaricom.co.ke/mpesa/stkpush/v1/processrequest`
- **Authentication**: OAuth 2.0 (consumer key + consumer secret → access token)
- **Payment Flow**: STK Push (customer receives prompt on phone)
- **Callback**: Async callback to `/api/payments/mpesa/callback`
- **Client**: Spring WebFlux `WebClient` (reactive HTTP)

### 11.4 Africa's Talking SMS

- **Provider**: Africa's Talking
- **Configuration**: Stored in `NotificationProvider` database entity
- **Fields**: `provider_name`, `api_key`, `api_secret`, `sender_id`, `is_active`
- **Client**: `AfricaTalkingSmsSenderService`

### 11.5 Email (SMTP)

- **Library**: Spring Boot Mail Starter
- **Configuration**: Via `spring.mail.*` properties (host, port, username, password)
- **Client**: `EmailSenderService`

---

## 12. Scheduled Tasks

| Scheduler | Cron/Frequency | Package | Purpose |
|-----------|---------------|---------|---------|
| `DisconnectScheduler` | Running periodically | `customer.scheduler` | Disconnects expired PPPoE sessions |
| `ExpiryScheduler` | Running periodically | `customer.scheduler` | Marks expired subscriptions |
| `SmsScheduler` | Running periodically | `customer.scheduler` | Sends SMS notifications for expiry |
| `DeviceHealthScheduler` | Running periodically | `networkdevice.scheduler` | Monitors device health (CPU, uptime) |
| `DeviceStatusScheduler` | Every ~5 min | `networkdevice.scheduler` | Updates device online/offline status |
| `SessionExpiryScheduler` | Running periodically | `networkdevice.scheduler` | Expires hotspot sessions |
| `SessionRecoveryService` | Running periodically | `networkdevice.scheduler` | Recovers interrupted sessions |
| `RouterDiscoveryScheduler` | Every ~10 min | `networkdiscovery.scheduler` | Scans network for new routers |
| `SlaEscalationScheduler` | Running periodically | `tickets.scheduler` | Escalates tickets based on SLA |

**Note**: The exact cron expressions are defined by `@Scheduled` annotations in each scheduler class and may use fixed-rate, fixed-delay, or cron expressions.

---

## 13. Security Analysis

### 13.1 Authentication

- **Type**: JWT-based stateless authentication
- **Algorithm**: HMAC-SHA256 (via JJWT library)
- **Secret**: Configured via `jwt.secret` property
- **Expiration**: 60 seconds (configured via `jwt.expiration-ms`)
- **Filter**: `JwtAuthenticationFilter` intercepts all requests
- **Password Storage**: BCrypt hashing

### 13.2 Authorization

- **Roles**: Defined in `roles` table
- **Permissions**: Role-Menu permissions via `role_menu_permissions` table
- **Enforcement**: Spring Security method-level (likely `@PreAuthorize`)
- **Public Endpoints**: Auth, Hotspot, PPPoE, M-Pesa callback

### 13.3 CORS Configuration

- **Allowed Origins**: Any (wildcard pattern `*`)
- **Allowed Methods**: GET, POST, PUT, DELETE, PATCH, OPTIONS
- **Allowed Headers**: Any (`*`)
- **Credentials**: Allowed (`allowCredentials: true`)

### 13.4 CSRF Protection

- **Status**: Disabled (`csrf.disable()`)
- **Reason**: Stateless JWT authentication does not require CSRF protection

### 13.5 Encryption

- **AES Encryption**: Used for device credentials (`AesEncryptionUtil`)
- **Key**: `encryption.secret-key` property
- **Mikrotik Encryption**: Separate key (`mikrotik.encryption.key`)

### 13.6 Security Gaps / Recommendations

| Issue | Severity | Recommendation |
|-------|----------|---------------|
| `jwt.secret` hardcoded in properties | HIGH | Move to environment variables or secrets manager |
| M-Pesa credentials in properties | HIGH | Use environment variables for all API keys |
| Encryption keys in properties | HIGH | Store in secure vault |
| `jwt.expiration-ms` = 60000ms | MEDIUM | Increase to 30-60 minutes for better UX |
| Wildcard CORS allowed | MEDIUM | Restrict to specific origins in production |
| No rate limiting on auth endpoints | MEDIUM | Implement rate limiting to prevent brute force |
| No SSL/TLS configuration shown | HIGH | Configure HTTPS in production |

---

## 14. Troubleshooting Guide

### 14.1 Application Fails to Start - Database Connection Refused

**Symptom**:
```
org.postgresql.util.PSQLException: Connection to localhost:5432 refused.
```

**Root Causes**:
- PostgreSQL is not running
- Wrong host/port in connection string
- Authentication failure

**Solutions**:
```bash
# 1. Check if PostgreSQL is running
sudo systemctl status postgresql
# OR with Docker:
docker ps | grep postgres

# 2. If using Docker PostgreSQL:
docker run -d --name ibs-postgres \
  -e POSTGRES_DB=ibsv1 \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=pass@word1 \
  -p 5432:5432 \
  postgres:16-alpine

# 3. Test connection manually:
psql -U postgres -h localhost -d ibsv1 -c "SELECT 1;"

# 4. Verify environment variables match:
echo $SPRING_DATASOURCE_URL
echo $SPRING_DATASOURCE_USERNAME
```

### 14.2 Flyway Migration Fails

**Symptom**:
```
org.flywaydb.core.api.FlywayException: Validate failed:
Migration checksum mismatch for migration version 1
```

**Root Causes**:
- Migration script modified after execution
- Database manually altered
- Migration conflict

**Solutions**:
```bash
# 1. Check migration status
./mvnw flyway:info

# 2. Repair migration history
./mvnw flyway:repair

# 3. Manual fix in database:
psql -U postgres -d ibsv1 -c "DELETE FROM flyway_schema_history WHERE version = '1';"

# 4. Re-run migrations
./mvnw flyway:migrate
```

### 14.3 JWT Token Authentication Fails

**Symptom**:
```
HTTP 401 Unauthorized
HTTP 403 Forbidden
```

**Root Causes**:
- Missing or malformed Authorization header
- Expired token (60s default)
- Invalid JWT secret mismatch
- Token not in proper format

**Solutions**:
```bash
# 1. Verify Authorization header format:
curl -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..." http://localhost:8381/api/v1/system/roles

# 2. Check token expiration:
# Token is valid for 60 seconds by default
# Obtain a fresh token:
TOKEN=$(curl -s -X POST http://localhost:8381/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' | jq -r '.token')

# 3. Verify JWT secret matches in application.properties
grep jwt.secret src/main/resources/application.properties
```

### 14.4 WireGuard Mock Mode Issues

**Symptom**:
```
[WireGuard][MOCK] Would add peer...
WireGuard operations return mock data
```

**Root Causes**:
- WireGuard is running in mock mode (`wireguard.mock=true`)
- WireGuard kernel module not loaded in Docker
- In production, WireGuard may not be configured

**Solutions**:
```bash
# 1. Check current mode:
grep wireguard.mock src/main/resources/application.properties

# 2. For production, set mock=false:
export WIREGUARD_MOCK=false

# 3. Verify WireGuard kernel module:
lsmod | grep wireguard
# OR in Docker:
docker exec ibs-api lsmod | grep wireguard

# 4. For local testing without WireGuard:
# Keep mock=true - operations will log but not execute
```

### 14.5 M-Pesa Callback Not Received

**Symptom**:
- Payment initiated successfully
- Customer enters PIN
- But callback never arrives at API

**Root Causes**:
- Callback URL not publicly accessible
- Wrong callback URL configured
- Firewall blocking inbound connections
- Using localhost for testing

**Solutions**:
```bash
# 1. Use ngrok for local testing:
ngrok http 8381
# → https://abc123.ngrok.io → localhost:8381

# 2. Update callback URL:
export MPESA_CALLBACK_URL=https://abc123.ngrok.io/api/payments/mpesa/callback

# 3. Check callback logs:
docker logs -f ibs-api | grep -i mpesa

# 4. Verify callback URL in Daraja portal
```

### 14.6 FreeRADIUS Not Authenticating Users

**Symptom**:
```
RADIUS Access-Request rejected
```

**Root Causes**:
- PPPoE account not found in database
- Account status is not ACTIVE
- Subscription expired
- Password mismatch
- FreeRADIUS cannot connect to database

**Solutions**:
```bash
# 1. Check FreeRADIUS logs:
docker logs ibs-radius

# 2. Verify database connection from FreeRADIUS:
docker exec ibs-radius psql -h db -U ibsuser -d ibsdb -c "SELECT 1;"

# 3. Check PPPoE account in database:
psql -U postgres -d ibsv1 -c "
  SELECT username, status FROM pppoe_accounts WHERE username = 'pppoe_cust001';"

# 4. Check subscription status:
psql -U postgres -d ibsv1 -c "
  SELECT s.status, s.expiry_date, p.mikrotik_rate_limit
  FROM pppoe_subscriptions s
  JOIN pppoe_packages p ON s.package_id = p.id
  WHERE s.customer_id = (SELECT id FROM customers WHERE username = 'cust001');"

# 5. Verify RADIUS secret matches:
cat /home/nyererenicolas/Downloads/IBS-API220620261031/ibs-api/radius/clients.conf
```

### 14.7 CORS Errors from Frontend

**Symptom**:
```
Access to XMLHttpRequest at 'http://localhost:8381/api/v1/customers'
from origin 'http://localhost:3000' has been blocked by CORS policy
```

**Solutions**:
```properties
# Update SecurityConfig.java to allow specific origins:
config.setAllowedOriginPatterns(List.of("http://localhost:3000"));
config.setAllowedOrigins(List.of("http://localhost:3000"));
```

### 14.8 Port Already in Use

**Symptom**:
```
Web server failed to start. Port 8381 was already in use.
```

**Solutions**:
```bash
# Linux/macOS:
lsof -ti:8381 | xargs kill -9

# Windows:
netstat -ano | findstr :8381
taskkill /PID <PID> /F

# OR change port in application.properties:
export SERVER_PORT=8382
```

### 14.9 Debug Mode & Logging

```properties
# application.properties - Enable debug logging
logging.level.com.ikonex.ibs_api=DEBUG
logging.level.org.springframework.security=DEBUG
logging.level.org.springframework.web=DEBUG

# Database query logging
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
logging.level.org.hibernate.SQL=DEBUG
logging.level.org.hibernate.type.descriptor.sql.BasicBinder=TRACE

# Flyway detailed logging
logging.level.org.flywaydb=DEBUG
```

### 14.10 Health Checks & Monitoring

```bash
# Health check
curl http://localhost:8381/actuator/health

# Detailed health (with components)
curl http://localhost:8381/actuator/health | jq .

# Database health specifically
curl http://localhost:8381/actuator/health/db

# Environment variables
curl http://localhost:8381/actuator/env | jq .

# Application metrics
curl http://localhost:8381/actuator/metrics

# JVM metrics
curl http://localhost:8381/actuator/metrics/jvm.memory.used
```

---

## Appendix A: Complete Entity Relationship Diagram

### A.1 Text-Based ERD

```
┌─────────────────────────────────────────────────────────────────────────────────────┐
│                                AUTHENTICATION MODULE                                │
└─────────────────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐       ┌──────────────────────────┐
│         users            │       │       api_users          │
│──────────────────────────│       │──────────────────────────│
│ PK  idxno (IDENTITY)     │       │ PK  id                   │
│     username (UNIQUE)    │       │     api_key              │
│     userid               │       │     api_secret           │
│     password (bcrypt)    │       │     status               │
│     role ────────────────│──┐    │     created_at           │
│     email (UNIQUE)       │  │    └──────────────────────────┘
│     phone_number (UNIQUE)│  │
│     fname, middle_name   │  │    ┌──────────────────────────┐
│     isactive             │  │    │      otp_tokens          │
│     created_at           │  │    │──────────────────────────│
└──────────────────────────┘  │    │ PK  id                   │
                               │    │     user_id              │
                               │    │     otp_code             │
                               │    │     expiry_time          │
                               │    │     used                 │
                               │    └──────────────────────────┘
                               │
┌──────────────────────────────┘
│
│   ┌──────────────────────────────────────────────────────────────────────────────┐
│   │                             SYSTEM SETUP MODULE                              │
│   └──────────────────────────────────────────────────────────────────────────────┘
│
│   ┌──────────────────────────┐       ┌───────────────────────────────────────┐
│   │   roles                  │       │   role_menu_permissions              │
│   │──────────────────────────│       │───────────────────────────────────────│
│   │ PK  idxno (IDENTITY)     │       │ COMPOSITE PK:                        │
│   │     role_code (UNIQUE)   │──┐    │   FK role_code → roles.role_code    │
│   │     name (UNIQUE)        │  │    │   FK menu_idxno → menu_items.idxno  │
│   │     description          │  │    │   can_view, can_create              │
│   │     created_at           │  │    │   can_edit, can_delete              │
│   └──────────────────────────┘  │    └───────────────────────────────────────┘
│                                  │
│   ┌──────────────────────────┐  │    ┌──────────────────────────┐
│   │      menu_items          │  │    │      system_users        │
│   │──────────────────────────│  │    │──────────────────────────│
│   │ PK  idxno (IDENTITY)     │──┘    │ PK  idxno (IDENTITY)     │
│   │     name                 │       │     username (UNIQUE)    │
│   │     path                 │       │     password             │
│   │     parent_idxno ────────│──┐    │     role_code ───────────│──┐
│   │     icon                 │  │    │     is_active            │  │
│   │     display_order        │  │    │     created_at           │  │
│   └──────────────────────────┘  │    └──────────────────────────┘  │
│                                  │                                  │
│   ┌──────────────────────────┐  │                                  │
│   │      audit_logs          │  │                                  │
│   │──────────────────────────│  │    ┌──────────────────────────┐  │
│   │ PK  idxno (IDENTITY)     │  │    │      sys_parameters      │  │
│   │     user_id              │──┘    │──────────────────────────│  │
│   │     action               │       │ PK  id                   │  │
│   │     module               │       │     param_key (UNIQUE)   │  │
│   │     details              │       │     param_value          │  │
│   │     ip_address           │       │     description          │  │
│   │     timestamp            │       │     is_active            │  │
│   └──────────────────────────┘       └──────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────────┐
│                               CUSTOMER MODULE                                       │
└─────────────────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐       ┌──────────────────────────┐
│       customers          │       │    pppoe_accounts        │
│──────────────────────────│       │──────────────────────────│
│ PK  idxno (SEQUENCE)     │       │ PK  id (UUID)            │
│     username (UNIQUE)    │──┐    │     customer_id (UUID)───│──┐
│     password             │  │    │     username (UNIQUE)    │  │
│     firstname, lname     │  │    │     password_hash        │  │
│     email (UNIQUE)       │  │    │     router_id ───────────│──│──┐
│     phone_number (UNIQUE)│  │    │     status (ENUM)        │  │  │
│     is_active            │  │    │     is_active            │  │  │
│     accesspoint          │  │    │     created_at           │  │  │
│     ip                   │  │    └──────────────────────────┘  │  │
│     role_id              │──│──┐                               │  │
│     custtype             │  │  │    ┌──────────────────────────┐│  │
│     issub_active         │  │  │    │   pppoe_subscriptions   ││  │
│     can_login            │  │  │    │──────────────────────────││  │
│     acno                 │  │  │    │ PK  id (UUID)            ││  │
│     datecreated          │  │  │    │     customer_id (UUID)───│──┘  │
│     lastactivedate       │  │  │    │     package_id (UUID)──┐│     │
└──────────────────────────┘  │  │    │     start_date         ││     │
                               │  │    │     expiry_date        ││     │
┌──────────────────────────┐  │  │    │     status (ENUM)      ││     │
│     pppoe_packages       │  │  │    │     is_active          ││     │
│──────────────────────────│  │  │    │     created_at         ││     │
│ PK  id (UUID)            │  │  │    └──────────────────────────┘│     │
│     package_name         │──│──│──┘                              │     │
│     price                │  │  │                                 │     │
│     validity_type        │  │  │    ┌──────────────────────────┐ │     │
│     validity_value       │  │  │    │   pppoe_payments         │ │     │
│     bandwidth_type       │  │  │    │──────────────────────────│ │     │
│     speed_download       │  │  │    │ PK  id (UUID)            │ │     │
│     speed_upload         │  │  │    │     customer_id (UUID)───│─┘     │
│     rate_limit           │  │  │    │     subscription_id (UUID)─┘     │
│     burst_limit          │  │  │    │     amount                │       │
│     burst_threshold      │  │  │    │     payment_method        │       │
│     burst_time           │  │  │    │     status (ENUM)        │       │
│     enable_burst         │  │  │    │     created_at           │       │
│     mikrotik_rate_limit  │  │  │    └──────────────────────────┘       │
└──────────────────────────┘  │  │                                        │
                               │  │    ┌──────────────────────────┐       │
┌──────────────────────────┐  │  │    │   pppoe_radius_logs      │       │
│      customer_users      │  │  │    │──────────────────────────│       │
│──────────────────────────│  │  │    │ PK  id (UUID)            │       │
│ PK  id                   │  │  │    │     username             │       │
│     customer_id          │──┘  │    │     action (ENUM: ACCEPT/REJECT)│
│     username             │     │    │     reason               │       │
│     password             │     │    │     is_active            │       │
│     is_primary           │     │    │     created_at           │       │
└──────────────────────────┘     │    └──────────────────────────┘       │
                                  │                                        │
┌──────────────────────────┐     │    ┌──────────────────────────┐       │
│      subscriber          │     │    │   pppoe_alert_config    │       │
│──────────────────────────│     │    │──────────────────────────│       │
│ PK  id                   │     │    │ PK  id                   │       │
│     customer_id          │─────┘    │     customer_id          │       │
│     subscription_id      │          │     alert_type           │       │
│     is_active            │          │     threshold_value      │       │
└──────────────────────────┘          │     is_enabled           │       │
                                       │     created_at           │       │
                                       └──────────────────────────┘       │
                                                                           │
┌─────────────────────────────────────────────────────────────────────────┐
│                          NETWORK DEVICE MODULE                          │
└─────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐       ┌──────────────────────────┐
│     network_device       │       │    hotspot_sessions     │
│──────────────────────────│       │──────────────────────────│
│ PK  id (IDENTITY)        │──┐    │ PK  id (UUID)            │
│     name                 │  │    │     device_id ───────────│─┘
│     ip_address           │  │    │     customer_id (UUID)   │
│     port (8728)          │  │    │     mac_address          │
│     device_type          │  │    │     ip_address           │
│     username             │  │    │     login_time           │
│     password (encrypted) │  │    │     logout_time          │
│     site                 │  │    │     data_used            │
│     region               │  │    │     status (ENUM)        │
│     location             │  │    └──────────────────────────┘
│     active               │  │
│     online               │  │    ┌──────────────────────────┐
│     vpn_ip               │  │    │    device_mac_history    │
│     wireguard_public_key │  │    │──────────────────────────│
│     wireguard_status     │  │    │ PK  id (UUID)            │
│     max_sessions         │  │    │     device_id ───────────│─┘
│     current_sessions     │  │    │     mac_address          │
│     hotspot_subnet       │  │    │     first_seen           │
│     cpu_load             │  │    │     last_seen            │
│     uptime               │  │    └──────────────────────────┘
│     jsonrecord (jsonb)   │  │
│     last_seen_at         │  │
│     last_checked_at      │  │
│     lastStatusUpdate     │  │
│     created_at           │  │
│     description          │  │
└──────────────────────────┘  │
                               │    ┌──────────────────────────┐
                               │    │     new_user             │
                               │    │──────────────────────────│
                               │    │ PK  id                   │
                               │    │     device_id ───────────│─┘
                               │    │     username             │
                               │    │     password             │
                               │    │     is_active            │
                               │    │     created_at           │
                               │    └──────────────────────────┘
                               │
┌─────────────────────────────┘
│
│   ┌───────────────────────────────────────────────────────────────────────────┐
│   │                         NETWORK DISCOVERY MODULE                         │
│   └───────────────────────────────────────────────────────────────────────────┘
│
│   ┌──────────────────────────┐       ┌──────────────────────────┐
│   │     network_routers      │       │   network_credentials    │
│   │──────────────────────────│       │──────────────────────────│
│   │ PK  id (UUID)            │       │ PK  id (UUID)            │
│   │     ip_address           │       │     router_id ───────────│─┘
│   │     hostname             │       │     username             │
│   │     discovery_method     │       │     password (encrypted) │
│   │     status               │       │     snmp_community       │
│   │     last_discovery_at    │       │     snmp_version         │
│   │     is_active            │       │     is_primary           │
│   └──────────────────────────┘       └──────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────────┐
│                           PAYMENT INTEGRATION MODULE                                │
└─────────────────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐
│     trigger_payments     │
│──────────────────────────│
│ PK  id (UUID)            │
│     customer_id (UUID)   │
│     phone_number         │
│     amount               │
│     status (PENDING/COMPLETED/FAILED)│
│     checkout_request_id  │
│     mpesa_receipt        │
│     transaction_desc     │
│     created_at           │
│     updated_at           │
└──────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────────┐
│                           NOTIFICATION MODULE                                       │
└─────────────────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐
│  notification_providers  │
│──────────────────────────│
│ PK  id (UUID)            │
│     provider_name        │
│     api_key (encrypted)  │
│     api_secret (encrypted)│
│     sender_id            │
│     is_active            │
│     created_at           │
│     updated_at           │
└──────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────────┐
│                             TICKETS MODULE                                          │
└─────────────────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐       ┌──────────────────────────┐
│        tickets           │       │    ticket_comments       │
│──────────────────────────│       │──────────────────────────│
│ PK  id (UUID)            │       │ PK  id (UUID)            │
│     customer_id (UUID)   │       │     ticket_id ───────────│─┘
│     subject              │       │     author_id            │
│     description          │       │     content              │
│     status (ENUM)        │       │     created_at           │
│     priority (ENUM)      │       └──────────────────────────┘
│     assigned_to          │
│     created_at           │
│     updated_at           │
│     resolved_at          │
└──────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────────┐
│                            NETWORK PACKAGES (from Flyway)                          │
└─────────────────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐
│     net_packages         │
│──────────────────────────│
│ PK  idxno (SEQUENCE)     │
│     package_name         │
│     price (NUMERIC 10,2) │
│     package_category     │
│     validity_type        │
│     validity_value       │
│     bandwidth_type       │
│     active_status        │
│     speed_download       │
│     speed_upload         │
│     enable_burst         │
│     rate_limit           │
│     burst_limit          │
│     burst_threshold      │
│     burst_time           │
│     date_created         │
│     created_by           │
│     approved_by          │
│     is_approved          │
└──────────────────────────┘
```

### A.2 Key Relationship Summary

| Source Entity | Relationship | Target Entity | Foreign Key |
|--------------|--------------|---------------|-------------|
| `User` | Many-to-One | `Role` | `User.role` → `Role.role_code` |
| `SystemUser` | Many-to-One | `Role` | `SystemUser.roleCode` → `Role.role_code` |
| `RoleMenuPermission` | Many-to-One | `Role` | `role_code` |
| `RoleMenuPermission` | Many-to-One | `MenuItem` | `menu_idxno` |
| `MenuItem` | Self-Ref | `MenuItem` | `parent_idxno` |
| `AuditLog` | Many-to-One | `SystemUser` | `user_id` |
| `Customer` | One-to-Many | `PppoeAccount` | `customer_id` |
| `Customer` | One-to-Many | `PppoeSubscription` | `customer_id` |
| `PppoeSubscription` | Many-to-One | `PppoePackage` | `package_id` |
| `PppoeAccount` | Many-to-One | `NetworkDevice` | `router_id` |
| `NetworkDevice` | One-to-Many | `HotspotSession` | `device_id` |
| `NetworkDevice` | One-to-Many | `DeviceMacHistory` | `device_id` |
| `NetworkRouter` | One-to-Many | `NetworkCredential` | `router_id` |
| `Ticket` | One-to-Many | `TicketComment` | `ticket_id` |

### A.3 ID Generation Strategies

| Strategy | Entities |
|----------|----------|
| `IDENTITY` | `User`, `NetworkDevice`, `Role`, `MenuItem`, `SystemUser`, `AuditLog` |
| `SEQUENCE` | `Customer` (customers_idxno_seq), `NetPackage` (net_packages_idxno_seq) |
| `UUID` | `PppoeAccount`, `PppoeSubscription`, `PppoePackage`, `PppoePayment`, `HotspotSession`, `TriggerPayment`, `Ticket`, `TicketComment`, `NetworkRouter`, `NetworkCredential`, `NotificationProvider` |

---

## Appendix B: API Flow Diagrams

### B.1 Flow 1: PPPoE Subscription & RADIUS Authentication

```
┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 1: CUSTOMER REGISTRATION                                                        │
└─────────────────────────────────────────────────────────────────────────────────────┘

[Admin] → POST /api/v1/customers
  {
    "username": "cust001",
    "firstname": "John",
    "lastname": "Doe",
    "email": "john@example.com",
    "phoneNumber": "254712345678",
    "packageName": "5Mbps-30Days",
    "ip": "192.168.10.10",
    "custtype": "RESIDENTIAL",
    "accesspoint": "Main Tower",
    "acno": "ACC-001"
  }
  
[IBS-API] → CustomerController.createCustomer()
  → CustomerService.createCustomer(request)
    → Creates Customer entity
    → CustomerRepository.save(customer)
    → Returns CustomerResponse
  
  Response: 200 OK
  {
    "idxno": 1,
    "username": "cust001",
    "fullName": "John Doe",
    "email": "john@example.com",
    "phoneNumber": "254712345678",
    "isActive": true,
    "dateCreated": "2026-06-25T12:00:00"
  }

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 2: PPPoE ACCOUNT CREATION                                                       │
└─────────────────────────────────────────────────────────────────────────────────────┘

[Admin] → POST /api/v1/pppoe/accounts
  {
    "customerId": "123e4567-e89b-12d3-a456-426614174000",
    "username": "pppoe_cust001",
    "password": "securePass123",
    "routerId": 1
  }
  
[IBS-API] → PppoeController.createAccount()
  → PppoeAccountService.createAccount(request)
    → PasswordEncoder.encode("securePass123")
    → Creates PppoeAccount:
      - customerId: UUID
      - username: "pppoe_cust001"
      - passwordHash: "$2a$10$..." (BCrypt)
      - routerId: 1
      - status: ACTIVE
    → PppoeAccountRepository.save(account)
    → Returns PppoeAccountResponse
  
  Response: 200 OK
  {
    "id": "223e4567-e89b-12d3-a456-426614174001",
    "customerId": "123e4567-e89b-12d3-a456-426614174000",
    "username": "pppoe_cust001",
    "status": "ACTIVE",
    "routerId": 1
  }

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 3: SUBSCRIPTION CREATION                                                        │
└─────────────────────────────────────────────────────────────────────────────────────┘

[Admin] → POST /api/v1/pppoe/subscriptions
  {
    "customerId": "123e4567-e89b-12d3-a456-426614174000",
    "packageId": "323e4567-e89b-12d3-a456-426614174002",
    "startDate": "2026-06-25",
    "expiryDate": "2026-07-25"
  }
  
[IBS-API] → SubscriptionService.createSubscription(request)
  → Validates package exists
  → Validates customer exists
  → Creates PppoeSubscription:
    - customerId: UUID
    - packageId: UUID
    - startDate: 2026-06-25
    - expiryDate: 2026-07-25
    - status: ACTIVE
  → PppoeSubscriptionRepository.save(subscription)
  
  Response: 200 OK
  {
    "id": "423e4567-e89b-12d3-a456-426614174003",
    "customerId": "...",
    "packageId": "...",
    "startDate": "2026-06-25",
    "expiryDate": "2026-07-25",
    "status": "ACTIVE"
  }

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 4: MIKROTIK ROUTER CONFIGURATION (WireGuard Tunnel)                            │
└─────────────────────────────────────────────────────────────────────────────────────┘

[IBS-API] → WireGuardService.registerPeer() (called during device onboarding)
  → TunnelIpAllocator.assignNextTunnelIp()
    → Returns "192.168.216.5"
  
  → [IF mock=true]: Just log
  → [IF mock=false]:
    → ProcessBuilder: wg set wg-billing peer <public-key> ...
    → Files.writeString: Append peer to wg-billing.conf
  
  → Saves NetworkDevice with:
    - wireguardPublicKey: <provided>
    - vpnIp: "192.168.216.5"
    - wireguardStatus: "REGISTERED"
  
  Response:
  {
    "status": "REGISTERED",
    "tunnelIp": "192.168.216.5",
    "serverPublicKey": "MOCK_SERVER_PUBLIC_KEY",
    "commands": {
      "step1_addServerPeer": "/interface/wireguard/peers/add interface=back-to-home-vpn public-key=\"...\" allowed-address=192.168.216.3/32 persistent-keepalive=15"
    }
  }

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 5: RADIUS AUTHENTICATION (PPPoE Login via FreeRADIUS)                          │
└─────────────────────────────────────────────────────────────────────────────────────┘

[Customer Router] → RADIUS Access-Request (UDP 1812)
  Attributes:
    User-Name = "pppoe_cust001"
    User-Password = "securePass123"
    NAS-IP-Address = 192.168.1.1
    Service-Type = Framed-User
    NAS-Port-Type = Ethernet

[FreeRADIUS] → rlm_sql_postgresql query:
  SELECT password_hash, status
  FROM pppoe_accounts
  WHERE username = 'pppoe_cust001'
  
  → If account found AND password matches:
    SELECT s.status, s.expiry_date, p.mikrotik_rate_limit
    FROM pppoe_subscriptions s
    JOIN pppoe_packages p ON s.package_id = p.id
    WHERE s.customer_id = <UUID> AND s.status = 'ACTIVE'
    
    → If subscription is active AND not expired:
      → RADIUS Access-Accept
      Attributes:
        Framed-IP-Address = 192.168.10.10
        Mikrotik-Rate-Limit = "5M/5M"
        Session-Timeout = 2592000 (30 days in seconds)
    
    → Else:
      → RADIUS Access-Reject
      → Logs to pppoe_radius_logs (action=REJECT, reason=...)
  
  → If account not found or password wrong:
    → RADIUS Access-Reject
    → Logs to pppoe_radius_logs (action=REJECT, reason=...)

[IBS-API] → DisconnectScheduler (periodic)
  → Queries expired subscriptions
  → Updates status to EXPIRED
  → Calls MikrotikService.disconnectUser(username) [TODO: implement]
```

### B.2 Flow 2: M-Pesa Payment Processing

```
┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 1: INITIATE STK PUSH                                                            │
└─────────────────────────────────────────────────────────────────────────────────────┘

[Customer/Web App] → POST /api/v1/payments/mpesa/stk-push
  {
    "phoneNumber": "254712345678",
    "amount": "1000",
    "accountRef": "PPPoE Subscription - cust001",
    "customerId": "123e4567-e89b-12d3-a456-426614174000"
  }

[IBS-API] → TriggerPaymentController.initiateStkPush()
  → TriggerPaymentService.initiatePayment(request)
    → Creates TriggerPayment entity:
      - id: UUID (new)
      - customerId: <UUID>
      - phoneNumber: "254712345678"
      - amount: 1000.00
      - status: PENDING
      - createdAt: now()
    → TriggerPaymentRepository.save(payment)
    
    → MpesaService.initiateStkPush("254712345678", "1000", "PPPoE Subscription - cust001")
      
      → MpesaService.getAccessToken()
        → Base64 encode consumer-key:consumer-secret
        → WebClient.get(MPESA_AUTH_URL)
          → Header: Authorization: Basic <encoded>
        → Returns access_token
      
      → MpesaService.generatePassword(timestamp)
        → password = Base64(Shortcode + Passkey + timestamp)
      
      → MpesaService.formatPhoneNumber("254712345678")
        → Ensures phone starts with "254"
      
      → WebClient.post(MPESA_STK_PUSH_URL)
        → Header: Authorization: Bearer <access_token>
        → Content-Type: application/json
        → Body:
          {
            "BusinessShortCode": "174379",
            "Password": "base64encoded...",
            "Timestamp": "20260625153000",
            "TransactionType": "CustomerPayBillOnline",
            "Amount": "1000",
            "PartyA": "254712345678",
            "PartyB": "174379",
            "PhoneNumber": "254712345678",
            "CallBackURL": "https://yourdomain.com/api/payments/mpesa/callback",
            "AccountReference": "PPPoE Subscription - cust001",
            "TransactionDesc": "Payment for: PPPoE Subscription - cust001"
          }
      
      → Returns StkPushResponseDto:
        {
          "MerchantRequestID": "12345-67890",
          "CheckoutRequestID": "ws_CO_123456789",
          "ResponseCode": "0",
          "ResponseDescription": "Success. Request accepted for processing",
          "CustomerMessage": "Success. Request accepted for processing"
        }
    
    → Updates TriggerPayment:
      - checkoutRequestId: "ws_CO_123456789"
    → TriggerPaymentRepository.save(payment)
  
  Response: 200 OK
  {
    "checkoutRequestId": "ws_CO_123456789",
    "status": "PENDING",
    "message": "STK Push sent to 254712345678"
  }

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 2: CUSTOMER CONFIRMS ON PHONE                                                  │
└─────────────────────────────────────────────────────────────────────────────────────┘

[Customer Phone] → Receives M-Pesa STK Push prompt
  → Displays: "Pay KES 1000 to 174379 - IBS"
  → Customer enters M-Pesa PIN
  → Customer confirms payment
  
[M-Pesa System] → Validates PIN and balance
  → Processes transaction
  → Generates receipt: "QGH123456"
  → Sends callback to IBS-API

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 3: M-PESA CALLBACK (Async)                                                     │
└─────────────────────────────────────────────────────────────────────────────────────┘

[M-Pesa System] → POST https://yourdomain.com/api/payments/mpesa/callback
  Body:
  {
    "Body": {
      "stkCallback": {
        "MerchantRequestID": "12345-67890",
        "CheckoutRequestID": "ws_CO_123456789",
        "ResultCode": "0",
        "ResultDesc": "The service request is processed successfully.",
        "CallbackMetadata": {
          "Item": [
            {"Name": "Amount", "Value": 1000},
            {"Name": "MpesaReceiptNumber", "Value": "QGH123456"},
            {"Name": "TransactionDate", "Value": 20260625153000},
            {"Name": "PhoneNumber", "Value": 254712345678}
          ]
        }
      }
    }
  }

[IBS-API] → TriggerPaymentController.handleCallback(callback)
  → TriggerPaymentService.processCallback()
    → Finds TriggerPayment by checkoutRequestId
    → Updates:
      - status: COMPLETED
      - mpesaReceipt: "QGH123456"
      - updatedAt: now()
    
    → [IF ResultCode=0: Payment Successful]
      → Creates or extends PppoeSubscription
        - expiryDate += 30 days (based on amount)
      → SubscriptionService.extendSubscription()
      → Sends SMS: "Payment of KES 1000 received. Receipt: QGH123456"
      → Sends Email: "Your payment has been processed successfully"
    
    → [IF ResultCode≠0: Payment Failed]
      → status: FAILED
      → Logs failure reason
      → Sends notification: "Payment failed. Please try again."
    
    → TriggerPaymentRepository.save(payment)

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 4: VERIFICATION & RECEIPT                                                      │
└─────────────────────────────────────────────────────────────────────────────────────┘

[Customer] → GET /api/v1/payments/<id>
  Response:
  {
    "id": "523e4567-e89b-12d3-a456-426614174005",
    "customerId": "...",
    "phoneNumber": "254712345678",
    "amount": 1000.00,
    "status": "COMPLETED",
    "mpesaReceipt": "QGH123456",
    "createdAt": "2026-06-25T15:30:00",
    "updatedAt": "2026-06-25T15:30:05"
  }

[Customer] → Receives SMS:
  "IBS Payment Confirmed: KES 1000.00
   Receipt: QGH123456
   Account: PPPoE Subscription - cust001
   Date: 25/06/2026
   Thank you for choosing our service."
```

### B.3 Flow 3: Hotspot Session Management

```
┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 1: CUSTOMER CONNECTS TO HOTSPOT                                                │
└─────────────────────────────────────────────────────────────────────────────────────┘

[Customer Device] → Connects to Mikrotik Hotspot SSID
  → Gets redirected to hotspot login page:
    http://192.168.1.1/hotspot/login.html
  
[Customer] → Enters credentials (username/password)
  → POST http://192.168.1.1/hotspot/login
    username=cust001&password=pass123

[Mikrotik Router] → (If configured to use IBS-API)
  → POST /api/hotspot/authenticate
    {
      "username": "cust001",
      "password": "pass123",
      "macAddress": "00:11:22:33:44:55",
      "ipAddress": "192.168.10.5"
    }

[IBS-API] → HotspotController.authenticate(request)
  → HotspotService.authenticate(request)
    → Validates customer credentials
    → Checks if customer has active subscription
    → Checks concurrent session limit
    
    → If valid:
      → Creates HotspotSession:
        - deviceId: <router-id>
        - customerId: <UUID>
        - macAddress: "00:11:22:33:44:55"
        - ipAddress: "192.168.10.5"
        - loginTime: now()
        - status: ACTIVE
      → HotspotSessionRepository.save(session)
      → Returns success with session token
    
    → If invalid:
      → Returns error with reason
  
  Response:
  {
    "status": "SUCCESS",
    "sessionId": "623e4567-e89b-12d3-a456-426614174006",
    "redirectUrl": "http://localhost:8381/hotspot/success",
    "sessionTimeout": 3600,
    "bandwidthLimit": "5M/5M"
  }

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 2: SESSION MONITORING                                                          │
└─────────────────────────────────────────────────────────────────────────────────────┘

[SessionExpiryScheduler] → Runs periodically
  → Queries expired hotspot sessions:
    SELECT * FROM hotspot_sessions
    WHERE status = 'ACTIVE'
    AND login_time + interval '1 hour' < NOW()
  
  → For each expired session:
    → Updates status to EXPIRED
    → Calls MikrotikClient to disconnect session:
      /ip/hotspot/active/remove = .id=<session-id>
    → Logs to audit trail

[DeviceStatusScheduler] → Runs every ~5 minutes
  → For each NetworkDevice where active=true:
    → Pings device via WireGuard tunnel IP
    → If ping succeeds:
      - online: true
      - lastSeenAt: now()
      - lastCheckedAt: now()
    → If ping fails:
      - online: false
      - lastCheckedAt: now()
    → NetworkDeviceRepository.save(device)

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 3: CUSTOMER DISCONNECTS                                                        │
└─────────────────────────────────────────────────────────────────────────────────────┘

[Customer] → Clicks "Logout" on hotspot page
  → POST /api/hotspot/logout
    {
      "sessionId": "623e4567-e89b-12d3-a456-426614174006"
    }

[IBS-API] → HotspotController.logout()
  → HotspotService.logout(sessionId)
    → Finds HotspotSession by ID
    → Updates:
      - logoutTime: now()
      - status: LOGGED_OUT
    → HotspotSessionRepository.save(session)
    → [Optional] Calls MikrotikClient to force logout:
      /ip/hotspot/active/remove =.id=*<session-index>

  Response:
  {
    "status": "LOGGED_OUT",
    "sessionDuration": "01:23:45",
    "dataUsed": 123456789
  }
```

### B.4 Flow 4: Network Device Onboarding with WireGuard

```
┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 1: ROUTER DISCOVERY (Automated)                                                │
└─────────────────────────────────────────────────────────────────────────────────────┘

[RouterDiscoveryScheduler] → Runs every ~10 minutes
  → NetworkRouterService.discoverRouters()
    → Scans configured IP ranges
    → For each IP:
      → Attempts Mikrotik API connection on port 8728
      → Attempts SSH connection on port 22
      → Attempts SNMP connection
    
    → If router responds:
      → Creates NetworkRouter:
        - ipAddress: "192.168.1.1"
        - hostname: (from system identity print)
        - discoveryMethod: "API"
        - status: DISCOVERED
      → NetworkRouterRepository.save(router)
  
  → Returns count of discovered routers

[Admin] → GET /api/v1/network-routers/discover
  Response:
  [
    {
      "id": "723e4567-e89b-12d3-a456-426614174007",
      "ipAddress": "192.168.1.1",
      "hostname": "MikroTik-001",
      "discoveryMethod": "API",
      "status": "DISCOVERED",
      "lastDiscoveryAt": "2026-06-25T15:00:00"
    }
  ]

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 2: ADMIN FINALIZES ROUTER                                                      │
└─────────────────────────────────────────────────────────────────────────────────────┘

[Admin] → POST /api/v1/network-routers/<id>/finalize
  {
    "username": "admin",
    "password": "routerPassword123",
    "snmpCommunity": "public",
    "deviceName": "MikroTik-001",
    "site": "Main Office",
    "region": "Nairobi",
    "location": "Roof Mount",
    "maxSessions": 100
  }

[IBS-API] → NetworkRouterService.finalizeRouter(id, request)
  → Validates credentials:
    → MikrotikClient.connect(ip, 8728, username, password)
    → If connection fails → throw DeviceOfflineException
  
  → Creates NetworkCredential:
    - routerId: <UUID>
    - username: "admin"
    - password: AES.encrypt("routerPassword123")
    
  → Creates NetworkDevice:
    - name: "MikroTik-001"
    - ipAddress: "192.168.1.1"
    - port: 8728
    - deviceType: "MIKROTIK"
    - username: "admin"
    - password: AES.encrypt("routerPassword123")
    - site: "Main Office"
    - region: "Nairobi"
    - location: "Roof Mount"
    - maxSessions: 100
    - active: true
    - online: false
    
  → NetworkDeviceRepository.save(device)
  
  → Updates NetworkRouter:
    - status: FINALIZED
  → NetworkRouterRepository.save(router)

  Response:
  {
    "deviceId": 1,
    "status": "FINALIZED",
    "message": "Router successfully onboarded",
    "nextStep": "Register device with WireGuard"
  }

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 3: WIREGUARD REGISTRATION                                                      │
└─────────────────────────────────────────────────────────────────────────────────────┘

[IBS-API] → (Automatically after finalize OR manually)
  POST /api/v1/network-devices/register
  {
    "deviceName": "MikroTik-001",
    "publicKey": "mIKROtikPubliCKey12345...",
    "vpnDnsName": "192.168.1.1",
    "vpnPort": 51224,
    "username": "admin",
    "password": "routerPassword123",
    "site": "Main Office",
    "region": "Nairobi",
    "location": "Roof Mount",
    "maxSessions": 100
  }

[IBS-API] → WireGuardService.registerPeer(request)
  → TunnelIpAllocator.assignNextTunnelIp()
    → Reads highest assigned IP from database
    → Increments from base-ip (192.168.216) + start-index (4)
    → Returns "192.168.216.5"
  
  → [IF mock=true]
    → Log: "[WireGuard][MOCK] Would add peer mIKROtikPubliCKey12345... to wg-billing"
  
  → [IF mock=false]
    → wg set wg-billing peer mIKROtikPubliCKey12345... \
        allowed-ips 192.168.216.5/32 \
        endpoint 192.168.1.1:51224 \
        persistent-keepalive 15
    
    → Append to /etc/wireguard/wg-billing.conf:
      # MikroTik-001 — added 2026-06-25T15:30:00
      [Peer]
      PublicKey = mIKROtikPubliCKey12345...
      AllowedIPs = 192.168.216.5/32
      Endpoint = 192.168.1.1:51224
      PersistentKeepalive = 15
  
  → Saves NetworkDevice:
    - wireguardPublicKey: "mIKROtikPubliCKey12345..."
    - wireguardStatus: "REGISTERED"
    - vpnIp: "192.168.216.5"
  → NetworkDeviceRepository.save(device)

  Response:
  {
    "status": "REGISTERED",
    "tunnelIp": "192.168.216.5",
    "serverPublicKey": "MOCK_SERVER_PUBLIC_KEY",
    "commands": {
      "step1_addServerPeer": "/interface/wireguard/peers/add interface=back-to-home-vpn public-key=\"MOCK_SERVER_PUBLIC_KEY\" allowed-address=192.168.216.3/32 persistent-keepalive=15",
      "step2_verify": "/interface/wireguard/peers/print"
    },
    "next": {
      "message": "Device fully registered. Paste command step1 on MikroTik terminal.",
      "endpoint": "GET /api/v1/network-devices"
    }
  }

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 4: ADMIN EXECUTES ON MIKROTIK                                                   │
└─────────────────────────────────────────────────────────────────────────────────────┘

[Admin] → Logs into Mikrotik RouterOS (WinBox/SSH/WebFig)
  → Opens Terminal
  → Pastes commands from registration response:
    
    /interface/wireguard/peers/add \
      interface=back-to-home-vpn \
      public-key="MOCK_SERVER_PUBLIC_KEY" \
      allowed-address=192.168.216.3/32 \
      persistent-keepalive=15
    
  → Verifies peer added:
    /interface/wireguard/peers/print
    # Expected: peer with public-key="MOCK_SERVER_PUBLIC_KEY"

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 5: MIKROTIK CLIENT CONFIGURES WIREGUARD (Automated)                            │
└─────────────────────────────────────────────────────────────────────────────────────┘

[IBS-API] → (When needed, e.g., for PPPoE management)
  → MikrotikClient.connect("192.168.216.5", 8728, "admin", "routerPassword123")
    → VPN tunnel established via WireGuard
    → Traffic flows through wg-billing interface
    
  → MikrotikClient.configureWireguard(serverPublicKey, vpnIp)
    → Check if wg-ibs interface exists:
      /interface/wireguard/print?name=wg-ibs
    
    → If not: Create interface:
      /interface/wireguard/add=name=wg-ibs=listen-port=51820
    
    → Check if server peer exists:
      /interface/wireguard/peers/print?interface=wg-ibs&public-key=<server-key>
    
    → If not: Add server peer:
      /interface/wireguard/peers/add
        =interface=wg-ibs
        =public-key=<server-public-key>
        =endpoint-address=<wireguard.server.ip>
        =endpoint-port=51820
        =allowed-address=10.8.0.0/24
        =persistent-keepalive=25s
    
    → Check if tunnel address exists:
      /ip/address/print?interface=wg-ibs&address=<vpnIp>/24
    
    → If not: Assign address:
      /ip/address/add=address=<vpnIp>/24=interface=wg-ibs
  
  → Disconnect from router

┌─────────────────────────────────────────────────────────────────────────────────────┐
│ STEP 6: MONITORING & STATUS UPDATES                                                 │
└─────────────────────────────────────────────────────────────────────────────────────┘

[DeviceHealthScheduler] → Runs periodically
  → For each active NetworkDevice:
    → MikrotikClient.connect(ip, port, username, password)
    → MikrotikClient.executeCommand("/system/resource/print")
    
    → Updates device:
      - cpuLoad: "15%"
      - uptime: "30d12h45m"
      - online: true
      - lastSeenAt: now()
      - lastCheckedAt: now()

[DeviceStatusScheduler] → Runs every ~5 minutes
  → For each active NetworkDevice:
    → MikrotikClient.executeCommand("/ip/hotspot/active/print")
    → Updates:
      - currentSessions: <count>

[Admin] → GET /api/v1/network-devices/<id>
  Response:
  {
    "id": 1,
    "name": "MikroTik-001",
    "ipAddress": "192.168.1.1",
    "vpnIp": "192.168.216.5",
    "deviceType": "MIKROTIK",
    "wireguardStatus": "REGISTERED",
    "online": true,
    "cpuLoad": "15%",
    "uptime": "30d12h45m",
    "currentSessions": 42,
    "maxSessions": 100,
    "lastSeenAt": "2026-06-25T15:35:00"
  }
```

---

## Appendix C: Mikrotik Integration Deep Dive

### C.1 MikrotikClient Architecture

The `MikrotikClient` (`networkdevice/client/MikrotikClient.java`) implements a raw TCP socket connection to the Mikrotik RouterOS API. It does NOT use any third-party library — it implements the RouterOS API binary protocol directly.

#### Connection Lifecycle

```
MikrotikClient client = new MikrotikClient();

// Step 1: Connect and authenticate
client.connect("192.168.1.1", 8728, "admin", "password123");
  ├── Opens TCP socket to host:port (10s timeout)
  ├── Gets input/output streams
  └── Sends login command:
      /login
      =name=admin
      =password=password123
      (empty)

// Step 2: Execute commands
List<Map<String, String>> result = client.executeCommand(
    "/ppp/secret/print",
    "?name=pppoe_cust001"
);

// Step 3: Disconnect
client.disconnect();
  └── Sends /quit command
  └── Closes socket
```

#### WireGuard VPN Detection

The client automatically detects whether it should configure WireGuard:

```java
public boolean isVpnEnabled() {
    return wireguardServerIp != null && !"disabled".equals(wireguardServerIp);
}
```

When VPN is enabled (`configureWireguard()`), the client will:
1. Check/create `wg-ibs` WireGuard interface
2. Check/add server as WireGuard peer
3. Check/assign tunnel IP address

#### Binary Protocol Details

The Mikrotik RouterOS API uses a word-based binary protocol:

```
Word Encoding:
  - Length < 128:    1 byte length + data
  - Length < 16384:  2 bytes (0x80 | high) + low + data
  - Length < 2097152: 3 bytes (0xC0 | high) + mid + low + data
  - Length < 268435456: 4 bytes (0xE0 | high) + ... + data

Sentence Structure:
  Word[0]: Command (e.g., "/login")
  Word[1..n]: Attributes (e.g., "=name=admin")
  Word[n+1]: Empty word (0-length) = end of sentence

Response:
  !done  - Command completed
  !trap  - Error occurred (check =message attribute)
  !fatal - Fatal error (connection should be closed)
  !re    - Result row (multiple rows possible)
  !debug - Debug message
```

### C.2 Complete Command Reference

The following RouterOS API commands are used by the IBS-API:

| Command | Parameters | Purpose | Used In |
|---------|-----------|---------|---------|
| `/login` | `=name=`, `=password=` | Authenticate to RouterOS | `MikrotikClient.login()` |
| `/quit` | — | Close API session | `MikrotikClient.disconnect()` |
| `/interface/wireguard/print` | `?name=` | List WireGuard interfaces | `MikrotikClient.configureWireguard()` |
| `/interface/wireguard/add` | `=name=`, `=listen-port=` | Create WireGuard interface | `MikrotikClient.configureWireguard()` |
| `/interface/wireguard/peers/add` | `=interface=`, `=public-key=`, `=endpoint-address=`, `=allowed-address=`, `=persistent-keepalive=` | Add WireGuard peer | `MikrotikClient.configureWireguard()` |
| `/interface/wireguard/peers/print` | `?interface=`, `?public-key=` | List WireGuard peers | `MikrotikClient.configureWireguard()` |
| `/ip/address/add` | `=address=`, `=interface=` | Assign IP to interface | `MikrotikClient.configureWireguard()` |
| `/ip/address/print` | `?interface=`, `?address=` | List IP addresses | `MikrotikClient.configureWireguard()` |
| `/ppp/profile/add` | `=name=`, `=local-address=`, `=remote-address=`, `=rate-limit=` | Create PPPoE profile | Planned |
| `/ppp/secret/add` | `=name=`, `=password=`, `=profile=`, `=service=` | Add PPPoE user | Planned |
| `/ppp/secret/remove` | `=.id=` | Remove PPPoE user | Planned |
| `/ip/hotspot/active/print` | — | List active hotspot sessions | `DeviceStatusScheduler` |
| `/ip/hotspot/active/remove` | `=.id=` | Disconnect hotspot session | `SessionExpiryScheduler` |
| `/ip/hotspot/user/add` | `=name=`, `=password=`, `=profile=`, `=limit-uptime=` | Add hotspot user | Planned |
| `/system/resource/print` | — | Get CPU, memory, uptime | `DeviceHealthScheduler` |
| `/system/identity/print` | — | Get router hostname | `RouterDiscoveryScheduler` |

### C.3 Error Handling Strategy

```
Exception Hierarchy:
  RuntimeException
    └── "Failed to connect to MikroTik at <host>:<port> — <message>"
    └── "Failed to execute command: <command> — <message>"
    └── "Failed to <action>: <message>"

Error Response Parsing:
  !trap → Logged, RuntimeException thrown
  !fatal → Logged, RuntimeException thrown

Reconnection:
  reconnect() → Close old socket, connect() with same credentials
  Used when connection is lost during a session

Timeout:
  Socket timeout: 10,000ms (TIMEOUT_MS constant)
  Throws SocketTimeoutException → caught as RuntimeException
```

### C.4 WireGuard Tunnel Establishment (Full Sequence)

```
IBS-API (Server)                              Mikrotik Router (Client)
     │                                              │
     │  [1] wg set wg-billing peer <pub-key>        │
     │      allowed-ips 192.168.216.5/32            │
     │      endpoint 192.168.1.1:51224              │
     │      persistent-keepalive 15                 │
     │─────────────────────────────────────────────>│
     │                                              │
     │  [2] Append peer to wg-billing.conf          │
     │      [Peer]                                  │
     │      PublicKey = <pub-key>                   │
     │      AllowedIPs = 192.168.216.5/32          │
     │      Endpoint = 192.168.1.1:51224            │
     │─────────────────────────────────────────────>│
     │                                              │
     │  [3] API Response to Admin:                  │
     │      "Paste command on MikroTik terminal:"  │
     │      /interface/wireguard/peers/add          │
     │        interface=back-to-home-vpn           │
     │        public-key="SERVER_PUB_KEY"           │
     │<─────────────────────────────────────────────│
     │                                              │
     │  [4] Admin pastes command on MikroTik       │
     │      → Router creates WireGuard peer        │
     │                                              │
     │  [5] WireGuard tunnel established           │
     │      ← 192.168.216.3 ← Tunnel → 192.168.216.5 →│
     │                                              │
     │  [6] IBS-API can now communicate via VPN    │
     │      MikrotikClient.connect("192.168.216.5", │
     │        8728, "admin", "password")            │
     │══════════════════ VPN Tunnel ═══════════════>│
     │                                              │
     │  [7] Optional: Remote WireGuard config       │
     │      MikrotikClient.configureWireguard()     │
     │      → Creates wg-ibs interface             │
     │      → Adds server as peer                  │
     │      → Assigns tunnel IP                     │
```

---

## Appendix D: FreeRADIUS Configuration

### D.1 SQL Module Configuration

**File**: `radius/mods-enabled/sql`

```ini
sql {
    driver = "rlm_sql_postgresql"
    dialect = "postgresql"

    # Database connection
    server = "db"
    port = 5432
    login = "ibsuser"
    password = "ibspass"
    radius_db = "ibsdb"

    # Client table
    read_clients = yes
}
```

### D.2 RADIUS Authentication Flow

```
[Client (NAS)] → Access-Request (UDP 1812)
  ├── User-Name: "pppoe_cust001"
  ├── User-Password: "securePass123"
  ├── NAS-IP-Address: 192.168.1.1
  └── Service-Type: Framed-User

[FreeRADIUS] → authorize {} section
  → Check NAS Client (from nas table or clients.conf)
  → Load check items from radcheck table
    (or custom query to pppoe_accounts)
  
  → authenticate {} section
    → pap: Compare User-Password with stored password
    (IBS-API uses BCrypt, so custom query handles this)

  → post-auth {} section
    → log to radpostauth table
    → If accept: Return Access-Accept with attributes:
      - Framed-IP-Address
      - Mikrotik-Rate-Limit
      - Session-Timeout
    → If reject: Return Access-Reject

[FreeRADIUS] → Access-Accept (UDP 1812)
  ├── Framed-IP-Address: 192.168.10.10
  ├── Mikrotik-Rate-Limit: "5M/5M"
  └── Session-Timeout: 2592000
```

### D.3 Custom RADIUS Logic (Implemented in `RadiusService.java`)

The IBS-API provides a custom RADIUS authentication service (`RadiusService.authenticate()`) that integrates with the database schema directly:

```java
@Transactional
public RadiusAuthResponse authenticate(RadiusAuthRequest request) {
    // 1. Find PPPoE account by username
    PppoeAccount account = pppoeAccountRepository.findByUsername(username);
    if (account == null) return REJECT("Account not found");
    
    // 2. Check account status
    if (account.getStatus() != ACTIVE) return REJECT("Account is not active");
    
    // 3. Verify password (BCrypt)
    if (!passwordEncoder.matches(password, account.getPasswordHash()))
        return REJECT("Invalid password");
    
    // 4. Check active subscription
    PppoeSubscription subscription = getActiveSubscription(customerId);
    if (subscription == null) return REJECT("No active subscription");
    if (subscription.getExpiryDate().isBefore(LocalDate.now()))
        return REJECT("Subscription expired");
    
    // 5. Return accept with rate limit
    return ACCEPT with mikrotikRateLimit from package;
    
    // 6. Log event
    logRadiusEvent(username, ACCEPT/REJECT, reason);
}
```

### D.4 FreeRADIUS Integration with Docker

```
┌─────────────────────────────────────────────────┐
│                Docker Network                    │
│                                                  │
│  ibs-radius:1812/UDP                             │
│  ibs-radius:1813/UDP                             │
│       │                                          │
│       │ SQL Queries                              │
│       ▼                                          │
│  ibs-postgres:5432/ibsdb                        │
│       │                                          │
│       │ UDP packets from Mikrotik routers        │
│       ▼                                          │
│  NAS Clients:                                     │
│  - Mikrotik 1 (from clients.conf)                │
│  - Mikrotik 2 (from nas table)                   │
│  - Mikrotik 3 (from nas table)                   │
└─────────────────────────────────────────────────┘
```

---

## Appendix E: Empty Packages Status

### E.1 Package Inventory

| Package | Path | Status | Sub-packages | Files |
|---------|------|--------|-------------|-------|
| `finance/` | `finance/` | Scaffolding only | controller, dto, entity, repository, service | 0 files |
| `session/` | `session/` | Empty | none | 0 files |
| `userportal/` | `userportal/` | Empty | none | 0 files |
| `security/service/` | `security/service/` | Empty | none | 0 files |

### E.2 Detailed Analysis

#### `finance/` Package

**Creation Date**: 2026-02-25 23:45 (based on directory timestamp)

**Structure**:
```
finance/
├── controller/     (empty)
├── dto/           (empty)
├── entity/        (empty)
├── repository/    (empty)
└── service/       (empty)
```

**Planned Features** (based on naming convention and industry requirements):
- Financial transaction recording
- Invoice generation and management
- Payment reconciliation
- Revenue reporting
- Tax calculations
- Billing history
- Credit/debit note management

**Dependencies Required**:
- New entities: `Invoice`, `Transaction`, `RevenueReport`
- New repositories for each entity
- New DTOs: `InvoiceRequest`, `InvoiceResponse`, `TransactionDto`
- Integration with existing `PppoePayment` and `TriggerPayment` entities

#### `session/` Package

**Creation Date**: 2026-02-25 22:59

**Structure**:
```
session/     (completely empty)
```

**Planned Features**:
- User session management (possibly distinct from hotspot sessions)
- Session token management
- Concurrent session enforcement
- Session history/logging

**Observations**:
- Session management is partially handled by JWT (`security/jwt/`) and `HotspotSession` (`networkdevice/entity/HotspotSession`)
- This package may have been intended for HTTP session management (if migrating from stateful to stateless)
- May be redundant with existing JWT implementation

#### `userportal/` Package

**Creation Date**: 2026-02-25 23:01

**Structure**:
```
userportal/     (completely empty)
```

**Planned Features**:
- Customer self-service REST endpoints
- Usage dashboards
- Payment history for customers
- Profile management
- Support ticket creation from customer side
- Package upgrade/downgrade

**Observations**:
- This would require significant frontend work as well
- Current customer CRUD is in `customer/` package
- Ticket creation is in `tickets/` package
- This package may be intended to expose customer-facing APIs separate from admin APIs

#### `security/service/` Package

**Creation Date**: 2026-03-03 17:07

**Structure**:
```
security/service/     (completely empty)
```

**Planned Features**:
- `UserDetailsService` implementation (Spring Security)
- Custom authentication providers
- Permission evaluation services
- Security event listeners

**Current Implementation**:
- JWT authentication: `security/jwt/JwtAuthenticationFilter.java`
- JWT utilities: `security/jwt/JwtUtil.java`
- Security configuration: `config/SecurityConfig.java`
- Password encoding: `config/SecurityConfig.passwordEncoder()`
- Authentication service: `authentication/service/AuthService.java`

**Observations**:
- The `security/service/` package is intended for security business logic
- Current authentication is handled in `authentication/` package
- A proper `UserDetailsService` should be implemented in this package
- Custom authorization logic (beyond role-checking) should go here

### E.3 Recommendations

| Package | Recommendation | Priority | Effort |
|---------|---------------|----------|--------|
| `finance/` | Implement if financial reporting is needed. Start with `Invoice` entity and integrate with existing payment flow. | HIGH | 2-3 weeks |
| `session/` | Evaluate if needed. Current JWT + HotspotSession may be sufficient. Consider removing if unused. | LOW | 1 day |
| `userportal/` | Implement if customer self-service is required. Coordinate with frontend development. | MEDIUM | 3-4 weeks |
| `security/service/` | Implement `UserDetailsService` and any custom authorization logic. Move authentication logic from `AuthService` to here for clean separation. | MEDIUM | 1 week |

---

*End of Regression Analysis Document*

---

## Document Metadata

| Field | Value |
|-------|-------|
| **Project** | IBS-API (Internet Billing System) |
| **Version** | 0.0.1-SNAPSHOT |
| **Group** | com.ikonex |
| **Analysis Date** | 2026-06-25 |
| **Analyst** | Kilo Code Agent |
| **Total Packages** | 20 (16 implemented, 4 empty/scaffolding) |
| **Total Entities** | 20+ |
| **Total REST Endpoints** | 40+ |
| **Docker Services** | 5 |
| **Scheduled Tasks** | 8 |
| **Integration Points** | 5 (Mikrotik, FreeRADIUS, M-Pesa, Africa's Talking, SMTP) |
