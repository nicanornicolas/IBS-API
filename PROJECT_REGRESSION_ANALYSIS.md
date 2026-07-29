# IBS-API Project Regression Analysis

## Comprehensive Architecture, Configuration & Runtime Analysis

**Version**: 4.0  
**Date**: 2026-07-28  
**Project**: Internet Billing System (IBS) — ISP Billing & Core Orchestration Platform  
**Repository Base**: `/home/nyererenicolas/Downloads/IBS-API220620261031/ibs-api`  
**Verification Status**: Verified against actual codebase (2026-07-28)  
**Previous Version**: 3.0 (2026-07-13)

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
15. [Local Development Setup (Step-by-Step)](#15-local-development-setup-step-by-step)
16. [Frontend Integration Guide](#16-frontend-integration-guide)
- [Appendix A: Complete Entity Relationship Diagram](#appendix-a-complete-entity-relationship-diagram)
- [Appendix B: API Flow Diagrams](#appendix-b-api-flow-diagrams)
- [Appendix C: Mikrotik Integration Deep Dive](#appendix-c-mikrotik-integration-deep-dive)
- [Appendix D: FreeRADIUS Configuration](#appendix-d-freeradius-configuration)
- [Appendix E: Empty Packages Status](#appendix-e-empty-packages-status)
- [Appendix F: Known Bugs & Issues Tracker](#appendix-f-known-bugs--issues-tracker)
- [Appendix G: Changelog Since v1.1](#appendix-g-changelog-since-v11)

---

## 1. Project Overview

### 1.1 System Purpose

The Internet Billing System (IBS) API is a comprehensive ISP (Internet Service Provider) billing and core orchestration platform. It provides:

- **Customer Management**: Registration, authentication, and profile management
- **PPPoE/DSL Management**: Account creation, subscription management, package provisioning
- **RADIUS Authentication**: Integration with FreeRADIUS for PPPoE authentication (NT-Password via BouncyCastle MD4)
- **Mikrotik Router Management**: Centralized management of Mikrotik routers via managed API connections and WireGuard VPN
- **Hotspot Management**: Session creation, authentication, and bandwidth enforcement
- **Payment Integration**: M-Pesa (Safaricom Daraja API) for STK Push payments — fully active with CheckoutRequestID-based callback
- **VPN Onboarding**: WireGuard tunnel provisioning with Zero-Touch Provisioning (ZTP) scripts
- **AAA Service Plane Orchestration**: Automated PPPoE/Hotspot NAS provisioning on MikroTik routers
- **Notification Services**: SMS (Africa's Talking) and Email (SMTP) notifications
- **Ticket System**: Customer support ticket management with SLA escalation
- **Network Discovery**: Automated discovery of network routers
- **Network Infrastructure Management**: Region → Location → Station hierarchy with capacity-aware provisioning
- **Router Health Monitoring**: Real-time telemetry with SSE streaming via dedicated @Async worker
- **System Administration**: RBAC with @EnableMethodSecurity, audit logging, system parameter configuration

### 1.2 High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                        CLIENTS / USERS                              │
│              (Web App, Mobile App, Mikrotik Routers)                │
└─────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────┐
│                          NGINX (Port 80)                            │
│                    ⚠️ Broken: docker maps 30:30                     │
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
│  │ System   │ │ Notific. │ │ Network  │ │ Network  │ │ User    │  │
│  │  Setup   │ │ Module   │ │ Discov.  │ │ Infra &  │ │ Portal  │  │
│  └──────────┘ └──────────┘ └──────────┘ │ Monitor  │ └─────────┘  │
│                                          └──────────┘              │
│  ┌──────────┐  ┌──────────────────────────────────────────────┐    │
│  │ Finance  │  │ MikrotikClientManager → MikrotikConnection   │    │
│  │ (Empty)  │  │ ServicePlaneOrchestrator → RouterTelemetry   │    │
│  └──────────┘  └──────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────────────┘
          │              │              │              │
          ▼              ▼              ▼              ▼
┌──────────┐    ┌─────────────┐  ┌──────────┐  ┌──────────────┐
│PostgreSQL│    │FreeRADIUS   │  │WireGuard │  │M-Pesa Daraja│
│Port 5432 │    │Ports 1812/13│  │Port 51820│  │  (External) │
│          │    │NT-Password  │  │10.8.0.0/16│  └──────────────┘
└──────────┘    └─────────────┘  └──────────┘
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
| BouncyCastle | RADIUS NT-Hash (MD4) generation | 1.77 |
| Apache PDFBox | PDF generation (invoices, statements) | 2.0.31 |
| H2 Database | In-memory database for tests | Managed by Spring Boot |

### 2.3 Spring Boot Configuration

- **JPA DDL Auto**: `validate` (production) / `update` (dev.properties override)
- **Session Management**: Stateless (JWT-based)
- **Enable Scheduling**: Yes (`@EnableScheduling`)
- **Enable Async**: Yes (`@EnableAsync` via `AsyncConfig`)
- **Enable Method Security**: Yes (`@EnableMethodSecurity` — enables `@PreAuthorize`, `@PostAuthorize`, `@Secured`)
- **Flyway**: Enabled with baseline-on-migrate and repair-on-migrate, 13 migration scripts

---

## 3. Project Structure Analysis

### 3.1 Root Directory Layout

```
ibs-api/
├── pom.xml                          # Maven build file
├── Dockerfile                       # Multi-stage Docker build (includes wireguard-tools)
├── docker-compose.yml               # Docker service orchestration
├── README.md                        # Comprehensive guide (345 lines)
├── BUILD_STATUS.md                  # Build status report
├── PROJECT_REGRESSION_ANALYSIS.md   # This document
├── mvnw / mvnw.cmd                  # Maven wrapper scripts (broken: missing .mvn/wrapper/)
├── HELP.md                          # Spring Boot generated help
├── .gitignore / .gitattributes      # Git configuration
├── .env                             # Environment variables (actual values)
├── .env.example                     # Environment variables template (74 lines)
├── mikrotik-hotspot-config.md       # Mikrotik hotspot configuration guide (renamed from mikrotik-hotspot-guide.md)
├── mikrotik-pppoe-config.md         # Mikrotik PPPoE configuration guide
├── .apt_generated/                  # Annotation processor output
├── target/                          # Build output
├── nginx/
│   └── nginx.conf                   # Nginx reverse proxy config (listens on port 80)
├── radius/
│   ├── clients.conf                 # FreeRADIUS NAS clients (restricted to 10.8.0.0/16)
│   └── mods-enabled/
│       └── sql                      # FreeRADIUS SQL module config
├── wireguard/
│   └── config/                      # WireGuard configuration
├── .kilo/                           # Kilo agent config & plans
│   ├── package.json                 # @kilocode/plugin dependency
│   └── plans/                       # Operational plans
├── .vscode/                         # VS Code settings
├── .idea/                           # IntelliJ IDEA settings
└── src/
    ├── main/
    │   ├── java/com/ikonex/ibs_api/ # Java source (~250 files)
    │   └── resources/               # Configuration & static resources
    └── test/
        └── java/com/ikonex/ibs_api/ # Test source
```

### 3.2 Package Organization

```
com.ikonex.ibs_api/
│
├── IbsApiApplication.java                       # Main entry point (@EnableScheduling)
│
├── authentication/                               # Authentication & authorization (20 files)
│   ├── controller/AuthController.java
│   ├── dto/ (LoginRequest, AuthResponse, RegisterRequest, ForgotPasswordRequest,
│   │         ResetPasswordRequest, ResetPasswordWithOtpRequest, AdminResetPasswordRequest,
│   │         VerifyOtpRequest, SysAdminLoginRequest, SysAdminOtpVerifyRequest)
│   ├── entity/ (ApiUser, OtpToken, User)
│   ├── repository/ (ApiUserRepository, OtpTokenRepository, UserRepository)
│   └── service/ (AuthService, OtpService, SysAdminAuthService)
│
├── common/                                        # Shared utilities
│   ├── audit/AuditModules.java
│   ├── constants/AppConstants.java               # EMPTY
│   ├── exception/ (ApiException, ErrorResponse, GlobalExceptionHandler)
│   ├── response/ (ApiResponse, ResponseFactory)
│   └── util/RadiusPasswordUtil.java              # NEW: BouncyCastle MD4 NT-Hash generation (45 lines)
│
├── config/                                        # Application configuration
│   ├── AppConfig.java                            # RestTemplate bean
│   ├── AsyncConfig.java                          # @EnableAsync thread pool
│   ├── SecurityConfig.java                       # JWT + CORS + BCrypt + @EnableMethodSecurity
│   ├── SwaggerConfig.java                        # OpenAPI/Swagger config
│   ├── MpesaCallbackIpFilter.java                # IP whitelist for M-Pesa callback
│   └── MpesaCallbackFilterConfig.java            # Registers MpesaCallbackIpFilter
│
├── customer/                                      # Customer & PPPoE management (49 files)
│   ├── controller/ (CustomerController, PppoeController)
│   ├── dto/ (CustomerRequest, CustomerResponse, PppoeAccountRequest, PppoeAccountResponse,
│   │         PppoePackageRequest, PppoePackageResponse, PppoePaymentRequest,
│   │         AssignPackageRequest, RadiusAuthRequest, RadiusAuthResponse)
│   ├── entity/ (Customer, CustomerUser, NewUser, Subscriber, PppoeAccount,
│   │           PppoeSubscription, PppoePackage, PppoePayment, PppoeRadiusLog, PppoeAlertConfig)
│   ├── enums/ (PppoeAccountStatus, PppoeSubscriptionStatus, PppoePaymentStatus, RadiusAction)
│   ├── repository/ (10 repositories)
│   ├── scheduler/ (DisconnectScheduler, ExpiryScheduler, SmsScheduler)
│   └── service/ (CustomerService, PppoeAccountService, PppoePackageService, SubscriptionService,
│                  PaymentService, RadiusService, RadiusUserService, HotspotRadiusService,
│                  MikrotikService [fully implemented], SmsService [stub])
│
├── customer/device/                               # Customer Device Management (NEW in v4.0)
│   ├── controller/CustomerDeviceController.java
│   ├── dto/ (CreateCustomerDeviceRequest, CustomerDeviceResponse, UpdateCustomerDeviceRequest)
│   ├── entity/CustomerDevice.java
│   ├── repository/CustomerDeviceRepository.java
│   ├── service/CustomerDeviceService.java
│   └── scheduler/CustomerDeviceSyncScheduler.java
│
├── analytics/                                     # Analytics Module (NEW in v4.0)
│   ├── controller/AnalyticsController.java
│   ├── dto/ (PaymentSummaryResponse, PaymentTrendResponse, ProfitLossResponse)
│   └── service/AnalyticsService.java
│
├── finance/                                       # Finance Module (POPULATED in v4.0)
│   ├── expense/
│   │   ├── controller/ExpenseController.java
│   │   ├── dto/ (ExpenseRequest, ExpenseResponse, ExpenseSummaryResponse)
│   │   ├── entity/Expense.java
│   │   ├── repository/ExpenseRepository.java
│   │   └── service/ExpenseService.java
│   └── statement/
│       ├── controller/StatementController.java
│       ├── dto/ (StatementRequest, StatementResponse)
│       ├── entity/Statement.java
│       ├── repository/StatementRepository.java
│       └── service/StatementService.java
│
├── network/                                       # Network Infrastructure & Monitoring
│   ├── infrastructure/
│   │   ├── controller/ (RegionController, LocationController, StationController,
│   │   │                RouterOnboardingController, ProvisioningController)
│   │   ├── dto/ (6 DTOs + OnboardRouterVpnRequest, OnboardRouterVpnResponse,
│   │   │         ServicePlaneProvisioningRequest)
│   │   ├── entity/ (Region, Location, Station)
│   │   ├── repository/ (3 repositories)
│   │   └── service/ (InfrastructureService, ProvisioningService, CapacityService,
│   │                  ServicePlaneOrchestrator)   # NEW: AAA/PPPoE provisioning (152 lines)
│   └── monitoring/
│       ├── controller/RouterMonitoringController.java
│       ├── entity/RouterHealthSnapshot.java
│       ├── event/RouterTelemetryEvent.java
│       ├── scheduler/RouterHealthScheduler.java  # Thin scheduler, delegates to worker
│       └── service/RouterTelemetryWorker.java    # NEW: @Async("taskExecutor") worker (102 lines)
│
├── networkdevice/                                 # Network device management (34+ files)
│   ├── client/MikrotikClient.java                # Retained as utility (reduced role)
│   ├── client/MikrotikClientManager.java         # NEW: Factory for managed connections (49 lines)
│   ├── client/MikrotikConnection.java            # NEW: AutoCloseable RouterOS protocol (250 lines)
│   ├── controller/ (HotspotController, NetworkDeviceController, WireGuardController)
│   ├── dto/ (12 DTOs)
│   ├── entity/ (DeviceMacHistory, HotspotSession, NetworkDevice)
│   ├── exception/DeviceOfflineException.java      # UNUSED exception class
│   ├── repository/ (3 repositories)
│   ├── scheduler/ (DeviceHealthScheduler, DeviceStatusScheduler, SessionExpiryScheduler,
│   │               SessionRecoveryService, HotspotReconciliationService)
│   ├── service/ (HotspotService [fully implemented], HotspotSessionService, NetworkDeviceService,
│   │             WireGuardService, HotspotReconciliationService)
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
│   └── service/ (RouterDiscoveryService, NetworkRouterService)
│
├── notification/                                  # SMS & Email notifications
│   ├── controller/NotificationProviderController.java
│   ├── dto/ (NotificationProviderRequest, NotificationProviderResponse)
│   ├── entity/NotificationProvider.java
│   ├── repository/NotificationProviderRepository.java
│   ├── service/ (AfricaTalkingSmsSenderService, EmailSenderService, NotificationProviderService)
│   └── util/EncryptionUtil.java
│
├── paymentintegration/                            # M-Pesa payment integration
│   ├── config/MpesaConfig.java
│   ├── controller/TriggerPaymentController.java   # ✅ UNCOMMENTED and ACTIVE (118 lines)
│   ├── dto/ (5 DTOs)
│   ├── entity/TriggerPayment.java
│   ├── repository/TriggerPaymentRepository.java
│   └── service/ (MpesaService, TriggerPaymentService)
│
├── security/                                      # JWT security
│   ├── jwt/ (JwtAuthenticationFilter, JwtUtil, UserPrincipal.java)
│   └── service/SecurityUtils.java
│
├── session/                                       # EMPTY - Planned feature
│
├── systemsetup/                                   # System administration
│   ├── controller/ (AuditLogController, NetPackageController, SystemSetupController,
│   │                SystemUserController)
│   ├── dto/ (13 DTOs)
│   ├── entity/ (AuditLog, MenuItem, NetPackage, Role, RoleMenuPermission,
│   │            RoleMenuPermissionId, SysParameter, SystemUser)
│   ├── repository/ (8 repositories)
│   └── service/ (AuditLogService, MenuItemService, NetPackageService, RoleMenuService,
│                  RoleService, SystemParameterService, SystemUserService)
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
└── util/                                          # EMPTY - No files
```

### 3.3 Key Files Inventory

| File | Path | Purpose |
|------|------|---------|
| **pom.xml** | `./pom.xml` | Maven project configuration |
| **Dockerfile** | `./Dockerfile` | Multi-stage Docker build (includes wireguard-tools) |
| **docker-compose.yml** | `./docker-compose.yml` | All Docker services |
| **application.properties** | `src/main/resources/application.properties` | Base properties (45 lines, env var placeholders) |
| **application.yml** | `src/main/resources/application.yml` | Base YAML config (16 lines) |
| **application-dev.yml** | `src/main/resources/application-dev.yml` | Dev profile YAML (25 lines, new WireGuard/RADIUS props) |
| **application-dev.properties** | `src/main/resources/application-dev.properties` | Dev profile properties override |
| **application-prod.yml** | `src/main/resources/application-prod.yml` | Prod profile (23 lines, new WireGuard/RADIUS props) |
| **application-uat.yml** | `src/main/resources/application-uat.yml` | UAT profile |
| **application-test.yml** | `src/test/resources/application-test.yml` | Test profile (H2 in-memory) |
| **.env** | `./.env` | Environment variables (actual values) |
| **.env.example** | `./.env.example` | Environment template (74 lines) |
| **V1-V12 SQL** | `src/main/resources/db/migration/` | 13 Flyway migration scripts (V1-V12, with V6.1) |
| **nginx.conf** | `nginx/nginx.conf` | Nginx proxy config (port 80 → 8381) |
| **sql (mods-enabled)** | `radius/mods-enabled/sql` | FreeRADIUS SQL module config |
| **clients.conf** | `radius/clients.conf` | FreeRADIUS NAS client definitions (10.8.0.0/16) |
| **mikrotik_hotspot_guide.md** | `src/main/resources/commands-mikrotik/` | Mikrotik hotspot configuration guide |
| **mikrotik-hotspot-config.md** | `./mikrotik-hotspot-config.md` | Root-level hotspot guide (renamed) |
| **mikrotik-pppoe-config.md** | `./mikrotik-pppoe-config.md` | Root-level PPPoE config guide |
| **BUILD_STATUS.md** | `./BUILD_STATUS.md` | Build status report |
| **MikrotikConnection.java** | `networkdevice/client/` | AutoCloseable RouterOS binary protocol (250 lines) |
| **MikrotikClientManager.java** | `networkdevice/client/` | Factory for managed connections (49 lines) |
| **ServicePlaneOrchestrator.java** | `network/infrastructure/service/` | AAA/PPPoE provisioning (152 lines) |
| **RouterTelemetryWorker.java** | `network/monitoring/service/` | @Async telemetry polling (102 lines) |
| **RadiusPasswordUtil.java** | `common/util/` | BouncyCastle MD4 NT-Hash (45 lines) |

---

## 4. Configuration Analysis

### 4.1 Application Profiles

| Profile | File | Database URL | WireGuard Mode | Primary Use |
|---------|------|--------------|----------------|-------------|
| `dev` | `application-dev.yml` + `application-dev.properties` | `jdbc:postgresql://localhost:5432/ibsdb` | Mock (`mock=true`) | Local development |
| `prod` | `application-prod.yml` | `jdbc:postgresql://ibs-postgres:5432/ibsdb` | Real (`mock=false`) | Production deployment |
| `uat` | `application-uat.yml` | `jdbc:postgresql://uat-db:5432/ibs_uat` | (inherits from base) | User acceptance testing |
| `test` | `application-test.yml` | `jdbc:h2:mem:ibsdb;MODE=PostgreSQL` | N/A | Unit/integration tests |

### 4.2 Configuration File Loading Order

1. **Command-line arguments** (`--spring.profiles.active=prod`)
2. **Java System properties** (`-Dspring.datasource.url=...`)
3. **OS environment variables** (`SPRING_DATASOURCE_URL=...`)
4. **Profile-specific properties** (`application-{profile}.yml`, then `application-{profile}.properties`)
5. **Application properties** (`application.yml`, `application.properties`)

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

# JWT (env var with fallback)
jwt.secret=${JWT_SECRET:changeme_jwt_secret_at_least_32_chars}
jwt.expiration-ms=${JWT_EXPIRATION_MS:60000}

# Encryption (env var with fallback)
encryption.secret-key=${ENCRYPTION_SECRET_KEY:changeme_encryption_key_16_chars}
mikrotik.encryption.key=${MIKROTIK_ENCRYPTION_KEY:changeme_mikrotik_key_32_chars}

# Swagger / OpenAPI
springdoc.swagger-ui.url=/v3/api-docs
springdoc.swagger-ui.config-url=/v3/api-docs/swagger-config
springdoc.swagger-ui.disable-swagger-default-url=true

# Server
server.forward-headers-strategy=framework
server.use-forward-headers=true

# M-Pesa (Sandbox — all env var with fallback)
mpesa.consumer-key=${MPESA_CONSUMER_KEY:changeme_mpesa_consumer_key}
mpesa.consumer-secret=${MPESA_CONSUMER_SECRET:changeme_mpesa_consumer_secret}
mpesa.shortcode=${MPESA_SHORTCODE:174379}
mpesa.passkey=${MPESA_PASSKEY:changeme_mpesa_passkey}
mpesa.auth-url=${MPESA_AUTH_URL:https://sandbox.safaricom.co.ke/oauth/v1/generate?grant_type=client_credentials}
mpesa.stk-push-url=${MPESA_STK_PUSH_URL:https://sandbox.safaricom.co.ke/mpesa/stkpush/v1/processrequest}
mpesa.callback-url=${MPESA_CALLBACK_URL:https://yourdomain.com/api/payments/mpesa/callback}
mpesa.callback.allowed-ips=${MPESA_CALLBACK_ALLOWED_IPS:}

# WireGuard
wireguard.server.ip=${WIREGUARD_SERVER_IP:184.168.21.114}
wireguard.mock=${WIREGUARD_MOCK:true}
wireguard.config.path=${WIREGUARD_CONFIG_PATH:/tmp/wg0.conf}
wireguard.server.public-key=${WIREGUARD_SERVER_PUBLIC_KEY:mock_server_public_key}
wireguard.server.endpoint=${WIREGUARD_SERVER_ENDPOINT:184.168.21.114:51820}
wireguard.tunnel.base-ip=${WIREGUARD_TUNNEL_BASE_IP:10.8.0}

# Mikrotik
mikrotik.connection.timeout=${MIKROTIK_CONNECTION_TIMEOUT:10000}
```

**Key change from v1.1**: All sensitive values now use `${ENV_VAR:default}` Spring property placeholders instead of hardcoded values.

### 4.4 Dev Profile (`application-dev.yml`)

```yaml
server:
  port: 8381

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/ibsdb
    username: ibsuser
    password: ibspass

wireguard:
  mock: true
  config:
    path: C:/dev/mock/wg0.conf
  server:
    public-key: MOCK_SERVER_PUBLIC_KEY
    endpoint: 184.168.21.114:51820
    tunnel-ip: 10.8.0.1          # NEW in v3.0
  tunnel:
    base-ip: 10.20.20
    base-subnet: 10.8            # NEW in v3.0

radius:
  nas:
    default-secret: IBS_AAA_Secure_Secret_2026!   # NEW in v3.0
```

### 4.5 Dev Profile Override (`application-dev.properties`)

```properties
spring.jpa.hibernate.ddl-auto=update
spring.flyway.enabled=true
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
wireguard.mock=true
```

**⚠️ CONFLICT**: `application-dev.properties` sets `ddl-auto=update` while `application.properties` sets `ddl-auto=validate`. The `.properties` file wins for the dev profile, meaning JPA will auto-modify schema in dev — this can cause Flyway/JPA conflicts.

### 4.6 Prod Profile (`application-prod.yml`)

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
  server:
    tunnel-ip: 10.8.0.1          # NEW in v3.0
  tunnel:
    base-ip: 192.168.216
    base-subnet: 10.8            # NEW in v3.0
    start-index: 4

radius:
  nas:
    default-secret: ${RADIUS_NAS_SECRET:IBS_AAA_Secure_Secret_2026!}  # NEW in v3.0 (env var with fallback)
```

**⚠️ SECURITY**: Prod profile hardcodes `ibspass` instead of using `${DB_PASSWORD}`.

### 4.7 Test Profile (`application-test.yml`)

```yaml
spring:
  datasource:
    url: jdbc:h2:mem:ibsdb;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1
    driver-class-name: org.h2.Driver
    username: sa
    password:
  jpa:
    database-platform: org.hibernate.dialect.H2Dialect
    hibernate:
      ddl-auto: create-drop
  flyway:
    enabled: false
jwt:
  secret: testSecretKeyThatIsLongEnoughForHmacSha256Algorithm!!
  expiration-ms: 3600000
mikrotik:
  encryption:
    key: testEncryptionKey32BytesLong!!
encryption:
  secret-key: testSecretKey1234567890123456
```

### 4.8 `.env` File (Actual Values)

Contains real environment variables:
- `DB_USERNAME=ibsuser`, `DB_PASSWORD=ibspass`
- `JWT_SECRET=K7gNU3sdo+OL0wNhqoVWhr3g6s1xYv72ol/pe/Unols=`
- `JWT_EXPIRATION_MS=3600000` (60 minutes — differs from default 60s)
- `ENCRYPTION_SECRET_KEY=iBsS3cr3tK3y1234`
- `MIKROTIK_ENCRYPTION_KEY=ikonex-mikrotik-key-32chars!!!!!`
- M-Pesa sandbox credentials (actual sandbox keys)
- `WIREGUARD_SERVER_IP=102.219.208.161` (differs from default 184.168.21.114)
- `WIREGUARD_MOCK=true`
- `WIREGUARD_TUNNEL_BASE_SUBNET=10.8` (NEW in v3.0)
- `RADIUS_SHARED_SECRET=...` (NEW in v3.0)

### 4.9 Security Configuration

```java
// SecurityConfig.java — v3.0
@Configuration
@EnableMethodSecurity     // NEW in v3.0
public class SecurityConfig {
    http
      .cors(cors -> cors.configurationSource(corsConfigurationSource()))
      .csrf(csrf -> csrf.disable())
      .sessionManagement(session -> session.sessionCreationPolicy(STATELESS))
      .authorizeHttpRequests(auth -> auth
        .requestMatchers(
          "/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html",
          "/api/v1/auth/userlogin",
          "/api/v1/auth/forgot-password",
          "/api/v1/auth/reset-password",
          "/api/v1/auth/sysadminlogin",
          "/api/v1/auth/sysadminlogin/verify",
          "/api/payments/mpesa/callback",
          "/api/v1/payments/mpesa/callback",   // NEW in v3.0
          "/hotspot/**", "/api/hotspot/**", "/api/v1/hotspot/**",
          "/api/pppoe/**", "/api/v1/pppoe/**",
          "/api/v1/system/packages/active"
        ).permitAll()
        .requestMatchers("/api/v1/network/**").authenticated()   // NEW in v3.0
        .anyRequest().authenticated()
      )
      .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
      .formLogin(form -> form.disable());

    // CORS: Allow all origins, methods, headers with credentials
    // Password Encoder: BCrypt
}
```

---

### 4.10 Network Configuration Directive

The removal of `network_mode: "host"` from `docker-compose.yml` (v4.0) requires a clear configuration strategy for different deployment scenarios.

#### Docker Compose Deployment (Recommended for Prod/Dev Server)

- `ibs-api` service uses explicit port mapping (`ports: ["8381:8381"]`), NOT `network_mode: "host"`
- Inter-container communication uses Docker's internal DNS (service names: `db`, `ibs-postgres`, `wireguard`, `radius`)
- The `SPRING_DATASOURCE_URL` in `docker-compose.yml` defaults to `jdbc:postgresql://db:5432/ibsdb`
- Nginx fixed: host port `30` → container port `80` (was `30:30`, resolves M23)
- All services communicate via Docker's bridge network (no host network required)
- PostgreSQL is accessible at `db:5432` internally, `localhost:5433` externally

#### Local Development (Spring Boot on Host)

- Run infrastructure services only: `docker compose up -d db wireguard radius`
- PostgreSQL is accessible at `localhost:5433` (Docker external mapping from `docker-compose.yml`)
- Run Spring Boot directly: `mvn spring-boot:run` (NOT via Docker)
- Set `SPRING_PROFILES_ACTIVE=dev` and `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/ibsdb`
- WireGuard mock mode: `WIREGUARD_MOCK=true`

#### Key Implication

The `application-dev.yml` has `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ibsdb`, but Docker maps PostgreSQL to external port `5433`. For local development with Docker DB, override to `localhost:5433`. For Docker Compose deployment, the container uses `db:5432` (internal Docker network).

#### Configuration Summary Table

| Scenario | Command | Database URL | Port Mapping |
|----------|---------|--------------|--------------|
| Docker Compose (full stack) | `docker compose up -d` | `jdbc:postgresql://db:5432/ibsdb` | Internal DNS |
| Local dev with Docker DB | `mvn spring-boot:run` | `jdbc:postgresql://localhost:5433/ibsdb` | External `5433` |
| Local dev with local DB | `mvn spring-boot:run` | `jdbc:postgresql://localhost:5432/ibsdb` | Local install |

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
| org.bouncycastle | bcprov-jdk18on | 1.77 | compile | **RADIUS NT-Hash (MD4) generation** |
| com.h2database | h2 | — | test | In-memory DB for tests |
| org.springframework.boot | spring-boot-starter-test | 3.5.11 | test | Test framework |
| io.projectreactor | reactor-test | — | test | Reactive test |
| org.springframework.security | spring-security-test | — | test | Security test |

---

## 6. Database Schema Analysis

### 6.1 Flyway Migration Scripts

Located at `src/main/resources/db/migration/` (18 scripts):

| Migration | File | Purpose |
|-----------|------|---------|
| V1 | `V1__create_net_packages.sql` | Creates `net_packages` table and sequence |
| V2 | `V2__create_otp_tokens.sql` | Creates `otp_tokens` table with email index |
| V3 | `V3__alter_notification_providers.sql` | Creates `notification_providers` table |
| V4 | `V4__create_tunnel_ip_sequence.sql` | Creates `tunnel_ip_seq` for WireGuard IP allocation |
| V5 | `V5__create_customers_table.sql` | Creates `customers` table and sequence |
| V6 | `V6__create_trigger_payments.sql` | Creates `trigger_payments` table |
| V6.1 | `V6.1__create_network_routers.sql` | Creates `network_routers` table (51 columns) |
| V7 | `V7__infrastructure_hierarchy.sql` | Creates `regions`, `locations`, `stations` tables |
| V8 | `V8__add_router_onboarding_credentials.sql` | Adds `router_username`, `router_password` to `network_routers` |
| V9 | `V9__create_router_health_snapshots.sql` | Creates `router_health_snapshots` table |
| V10 | `V10__upgrade_tunnel_ip_seq_to_16_and_add_vpn_columns.sql` | Upgrades `tunnel_ip_seq` MAXVALUE to 65534; adds `vpn_ip` (VARCHAR 50), `wireguard_public_key` (VARCHAR 100) to `network_routers` |
| V11 | `V11__add_payment_tracking_columns.sql` | Adds `checkout_request_id`, `mpesa_receipt`, `status` (default 'PENDING') to `trigger_payments` |
| V12 | `V12__add_checkout_request_id_to_pppoe_payments.sql` | Adds `checkout_request_id` to `pppoe_payments` |
| V13 | `V13__update_trigger_payments_to_uuid_id.sql` | Changes `trigger_payments.id` from INTEGER IDENTITY to UUID (resolves inconsistency) |
| V14 | `V14__update_hotspot_session_payment_id_to_uuid.sql` | Updates `hotspot_session` payment ID to UUID |
| V15 | `V15__create_expenses_table.sql` | Creates `expenses` table for finance module |
| V16 | `V16__create_statements_table.sql` | Creates `statements` table for finance module |
| V2026071701 | `V2026071701__create_customer_devices.sql` | Creates `customer_devices` table for customer device sub-module |

### 6.2 Known Database Entities

#### Authentication Module
- **`users`** — System users with login credentials (mapped by `User`, `CustomerUser`, `NewUser` — ⚠️ THREE entity classes for one table)
- **`apiuser`** — System administrators with login attempt tracking (mapped by `ApiUser`)
- **`otp_tokens`** — One-time password tokens for password reset and sys admin login

#### Customer Module
- **`customers`** — ISP customer profiles (legacy, sequence-based ID)
- **`subscribers`** — Subscriber records linked to users
- **`pppoe_accounts`** — PPPoE login accounts (UUID PK)
- **`pppoe_subscriptions`** — Active/expired PPPoE subscriptions (UUID PK)
- **`pppoe_packages`** — Internet package definitions (UUID PK)
- **`pppoe_payments`** — Payment records (UUID PK, now with `checkout_request_id` from V12)
- **`pppoe_radius_logs`** — RADIUS authentication logs (UUID PK)
- **`pppoe_alert_configs`** — Alert configuration for PPPoE (UUID PK)

#### Network Device Module
- **`network_device`** — Mikrotik router records (UUID PK)
- **`hotspot_session`** — Active hotspot sessions (Long PK, FK to `network_device`)
- **`device_mac_history`** — MAC address history per device

#### Network Infrastructure Module
- **`regions`** — Geographic regions (BIGSERIAL PK)
- **`locations`** — Locations within regions (BIGSERIAL PK, FK to `regions`)
- **`stations`** — POP stations within locations (BIGSERIAL PK, FK to `locations`)
- **`router_health_snapshots`** — Time-series router telemetry data (BIGSERIAL PK, FK to `network_routers`)

#### Network Discovery Module
- **`network_routers`** — Discovered router records (51+ columns, BIGSERIAL PK; now with `vpn_ip` and `wireguard_public_key` from V10)
- **`network_credentials`** — Router access credentials

#### Notification Module
- **`notification_providers`** — SMS/Email provider configurations

#### Payment Integration Module
- **`trigger_payments`** — M-Pesa payment transaction records (UUID PK as of V13; now with `checkout_request_id`, `mpesa_receipt`, `status` from V11) ✅ **FIXED**: ID inconsistency resolved in v4.0

#### Finance Module (NEW in v4.0)
- **`expenses`** — Expense records for financial tracking (UUID PK)
- **`statements`** — Financial statements for customers (UUID PK)

#### Customer Device Module (NEW in v4.0)
- **`customer_devices`** — Customer device records for device management (UUID PK)

#### System Setup Module
- **`system_users`** / **`users`** — System administration users (shares `users` table)
- **`roles`** — Role definitions
- **`menu_items`** — Menu/UI navigation items
- **`role_menu_permissions`** — Role-menu permission mappings (composite PK)
- **`audit_log`** — System audit trail
- **`sys_parameters`** — System configuration parameters
- **`net_packages`** — Network package definitions (from Flyway migration V1)

#### Tickets Module
- **`tickets`** — Support ticket records (with optimistic locking `@Version`)
- **`ticket_comments`** — Ticket comment history

### 6.3 Database Sequences

| Sequence Name | Used By | Start | Range |
|---------------|---------|-------|-------|
| `customers_idxno_seq` | `Customer.idxno` | 1 | — |
| `net_packages_idxno_seq` | `NetPackage.idxno` | — | — |
| `tunnel_ip_seq` | `TunnelIpAllocator` | 4 | 4-65534 (upgraded from 254 in V10) |
| `ticket_number_seq` | `TicketRepository.getNextTicketNumberSequence()` | — | — |

### 6.4 ID Generation Strategies

| Strategy | Entities |
|----------|----------|
| `IDENTITY` / `BIGSERIAL` | `User`, `SystemUser`, `NetworkDevice`, `Role`, `MenuItem`, `AuditLog`, `Region`, `Location`, `Station`, `RouterHealthSnapshot`, `HotspotSession`, `DeviceMacHistory` |
| `SEQUENCE` | `Customer` (customers_idxno_seq), `NetPackage` (net_packages_idxno_seq) |
| `UUID` | `PppoeAccount`, `PppoeSubscription`, `PppoePackage`, `PppoePayment`, `PppoeRadiusLog`, `PppoeAlertConfig`, `NetworkRouter`, `NetworkCredential`, `NotificationProvider`, `Ticket`, `TicketComment`, `TriggerPayment` (✅ Fixed in V13), `CustomerDevice`, `Expense`, `Statement` |

---

## 7. API Endpoint Structure

### 7.1 Public Endpoints (No Authentication Required)

| Method | Path | Description | Status |
|--------|------|-------------|--------|
| POST | `/api/v1/auth/userlogin` | User login | ✅ Active |
| POST | `/api/v1/auth/forgot-password` | Password reset request (OTP via email) | ✅ Active |
| POST | `/api/v1/auth/reset-password` | Password reset (OTP verification) | ✅ Active |
| POST | `/api/v1/auth/sysadminlogin` | Sys admin login (factor 1) | ✅ Active |
| POST | `/api/v1/auth/sysadminlogin/verify` | Sys admin OTP verify (factor 2) | ✅ Active |
| GET | `/api/v1/auth/active?password=` | **DEBUG**: BCrypt hash generator | ⚠️ Security risk |
| POST | `/api/v1/pppoe/radius/auth` | RADIUS authentication | ✅ Active |
| POST | `/api/v1/pppoe/payments/callback` | M-Pesa PPPoE payment callback | ✅ Active |
| POST | `/api/v1/hotspot/payment/callback` | M-Pesa hotspot payment callback | ✅ Active |
| POST | `/api/v1/payments/mpesa/callback` | M-Pesa trigger payment callback | ✅ **NEW** |
| GET | `/api/v1/system/packages/active` | Active package listing | ✅ Active |
| GET | `/swagger-ui/**` | Swagger UI documentation | ✅ Active |
| GET | `/v3/api-docs/**` | OpenAPI specification | ✅ Active |

### 7.2 Protected Endpoints (JWT Required)

#### Authentication (6 endpoints)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/auth/userlogin` | User login |
| POST | `/api/v1/auth/forgot-password` | Forgot password |
| POST | `/api/v1/auth/reset-password` | Reset password with OTP |
| POST | `/api/v1/auth/sysadminlogin` | Sys admin login |
| POST | `/api/v1/auth/sysadminlogin/verify` | Sys admin OTP verify |
| GET | `/api/v1/auth/active?password=` | BCrypt hash utility |

#### Customer Management (8 endpoints)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/customers` | Create customer |
| GET | `/api/v1/customers` | List customers (paginated) |
| GET | `/api/v1/customers/{idxno}` | Get customer by ID |
| PUT | `/api/v1/customers/{idxno}` | Update customer |
| PATCH | `/api/v1/customers/{idxno}/renew` | Renew subscription |
| PATCH | `/api/v1/customers/{idxno}/change-password` | Change PPPoE password |
| DELETE | `/api/v1/customers/{idxno}` | Delete customer |
| PATCH | `/api/v1/customers/{idxno}/toggle-active` | Toggle active status |

#### Customer Device Management (3 endpoints - NEW in v4.0)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/customers/{customerIdxno}/devices` | Create customer device |
| GET | `/api/v1/customers/{customerIdxno}/devices` | List customer devices |
| DELETE | `/api/v1/customers/devices/{deviceIdxno}` | Delete customer device |

#### PPPoE Management (13 endpoints)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/pppoe/packages` | Create PPPoE package |
| GET | `/api/v1/pppoe/packages` | Get all packages |
| GET | `/api/v1/pppoe/packages/{id}` | Get package by ID |
| POST | `/api/v1/pppoe/accounts` | Create PPPoE account |
| GET | `/api/v1/pppoe/accounts/{id}` | Get account by ID |
| GET | `/api/v1/pppoe/accounts/customer/{customerId}` | Get accounts by customer |
| PATCH | `/api/v1/pppoe/accounts/{id}/suspend` | Suspend account |
| PATCH | `/api/v1/pppoe/accounts/{id}/activate` | Activate account |
| POST | `/api/v1/pppoe/subscriptions/activate` | Assign package / activate subscription |
| POST | `/api/v1/pppoe/subscriptions/renew` | Renew subscription |
| POST | `/api/v1/pppoe/payments/stk-push` | Initiate M-Pesa STK Push |
| POST | `/api/v1/pppoe/payments/callback` | M-Pesa callback (public) |
| POST | `/api/v1/pppoe/radius/auth` | RADIUS auth (public) |

#### Network Device Management (5 endpoints - UPDATED in v4.0)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/network-devices` | Add device (auto-provisions WireGuard) |
| GET | `/api/v1/network-devices` | Get all devices |
| GET | `/api/v1/network-devices/{id}/status` | Get cached device status |
| GET | `/api/v1/network-devices/{id}/interfaces` | Get cached device interfaces |
| PUT | `/api/v1/network-devices/{id}` | Update network device (NEW in v4.0) |

#### WireGuard Management (2 endpoints)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/network-devices/wireguard/register` | Register WireGuard peer |
| DELETE | `/api/v1/network-devices/wireguard/{publicKey}` | Remove WireGuard peer |

#### Hotspot Management (8 endpoints)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/hotspot/initiate` | Initiate hotspot payment |
| POST | `/api/v1/hotspot/provision/radius/{deviceId}` | Provision RADIUS on device |
| POST | `/api/v1/hotspot/reconnect` | Check for active session (reconnect) |
| GET | `/api/v1/hotspot/devices/{phoneNumber}` | Get saved devices for phone |
| GET | `/api/v1/hotspot/sessions/active/{deviceId}` | Get active sessions for device |
| GET | `/api/v1/hotspot/sessions/mac/{macAddress}` | Get sessions by MAC |
| POST | `/api/v1/hotspot/sessions/{sessionId}/disconnect` | Disconnect session |
| POST | `/api/v1/hotspot/payment/callback` | M-Pesa hotspot callback (public) |

#### Network Infrastructure Management (18 endpoints)
| Method | Path | Description | Status |
|--------|------|-------------|--------|
| POST | `/api/v1/network/regions` | Create region | ✅ Active |
| GET | `/api/v1/network/regions` | Get all regions (optional tree) | ✅ Active |
| GET | `/api/v1/network/regions/{id}` | Get region by ID | ✅ Active |
| DELETE | `/api/v1/network/regions/{id}` | Delete region | ✅ Active |
| POST | `/api/v1/network/locations` | Create location | ✅ Active |
| GET | `/api/v1/network/locations/region/{regionId}` | Get locations by region | ✅ Active |
| DELETE | `/api/v1/network/locations/{id}` | Delete location | ✅ Active |
| POST | `/api/v1/network/stations` | Create station | ✅ Active |
| GET | `/api/v1/network/stations/location/{locationId}` | Get stations by location | ✅ Active |
| DELETE | `/api/v1/network/stations/{id}` | Delete station | ✅ Active |
| POST | `/api/v1/network/routers/validate-connectivity` | Validate router connectivity | ✅ Active |
| POST | `/api/v1/network/routers/onboard` | Onboard router | ✅ Active |
| POST | `/api/v1/network/routers/onboard-vpn` | **Onboard router via WireGuard VPN (ZTP script)** | ✅ **NEW** |
| GET | `/api/v1/network/routers` | Get all routers | ✅ Active |
| POST | `/api/v1/network/routers/{id}/provision-service-plane` | **Provision AAA service plane** | ✅ **NEW** |
| GET | `/api/v1/network/provisioning/station/{stationId}/load` | Get station load metrics | ✅ Active |
| POST | `/api/v1/network/provisioning/pppoe` | Provision PPPoE subscriber (async) | ✅ Active |

#### Router Health Monitoring (3 endpoints)
| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/v1/network/monitoring/router/{routerId}/history` | Historical telemetry (paginated) |
| GET | `/api/v1/network/monitoring/router/{routerId}/latest` | Latest diagnostic snapshot |
| GET | `/api/v1/network/monitoring/router/{routerId}/live` | Real-time SSE stream |

#### Network Discovery (6 endpoints)
| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/v1/network-routers/pending` | Discovered routers awaiting finalization |
| POST | `/api/v1/network-routers/{id}/finalize` | Finalize router setup |
| GET | `/api/v1/network-routers/topology` | Recursive topology tree |
| GET | `/api/v1/network-routers/{id}` | Router details |
| PATCH | `/api/v1/network-routers/{id}` | Update router config |
| PATCH | `/api/v1/network-routers/{id}/action` | Execute router action (reboot, etc.) |

#### Ticket Management (7 endpoints)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/tickets` | Create ticket |
| GET | `/api/v1/tickets` | List tickets |
| GET | `/api/v1/tickets/{id}` | Get ticket by ID |
| PATCH | `/api/v1/tickets/{id}/assign/{agentId}` | Assign ticket |
| PATCH | `/api/v1/tickets/{id}/status?status=` | Update status |
| POST | `/api/v1/tickets/{id}/comments` | Add comment |
| GET | `/api/v1/tickets/{id}/comments` | Get comments |

#### System Setup (16+ endpoints)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/system-setup/user/register` | Register system user |
| GET | `/api/v1/system-setup/all-menus` | Get all menu items |
| POST | `/api/v1/system-setup/add-role` | Create role |
| GET | `/api/v1/system-setup/all-roles` | Get all roles |
| GET | `/api/v1/system-setup/get-role/{id}` | Get role by ID |
| PUT | `/api/v1/system-setup/update-role/{id}` | Update role |
| GET | `/api/v1/system-setup/{roleCode}/menus` | Get menus by role |
| POST | `/api/v1/system-setup/{roleCode}/menus` | Set role menu permissions |
| GET | `/api/v1/system-setup/{roleCode}/users` | Get users by role |
| GET | `/api/v1/system-setup/parameters` | Get system parameters |
| POST | `/api/v1/system/packages` | Create package |
| GET | `/api/v1/system/packages` | Get all packages |
| GET | `/api/v1/system/packages/active` | Get active packages (public) |
| GET | `/api/v1/system/packages/category/{category}` | Get packages by category |
| GET | `/api/v1/system/packages/{idxno}` | Get package by ID |
| PATCH | `/api/v1/system/packages/{idxno}` | Update package |
| PATCH | `/api/v1/system/packages/{idxno}/deactivate` | Deactivate package |
| DELETE | `/api/v1/system/packages/{idxno}` | Delete package |
| GET | `/api/v1/systemsetup/audit-logs` | Get audit logs |
| GET | `/api/system/users/staff` | Get staff users |

#### Notification Providers (7 endpoints - UPDATED in v4.0)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/notification-providers` | Create provider |
| GET | `/api/v1/notification-providers` | Get all providers |
| GET | `/api/v1/notification-providers/{id}` | Get provider by ID |
| GET | `/api/v1/notification-providers/channel/{channel}` | Get by channel |
| PUT | `/api/v1/notification-providers/{id}` | Update provider |
| DELETE | `/api/v1/notification-providers/{id}` | Delete provider |
| POST | `/api/v1/notification-providers/test-sms?phoneNumber=` | Test SMS (accepts phoneNumber param - FIXED in v4.0) |

#### Payment Integration (3 endpoints — ✅ **NEWLY ACTIVE**)
| Method | Path | Description | Status |
|--------|------|-------------|--------|
| POST | `/api/v1/payments/trigger` | Trigger M-Pesa STK Push payment | ✅ **Active** |
| GET | `/api/v1/payments` | Get all payments (filters: `paymentmode`, `issuccessfull`) | ✅ **Active** |
| POST | `/api/v1/payments/mpesa/callback` | M-Pesa payment callback | ✅ **Active** |

#### Analytics Module (7 endpoints - NEW in v4.0)
| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/v1/analytics/payments/summary` | Payment summary analytics |
| GET | `/api/v1/analytics/payments/trend` | Payment trend analytics |
| GET | `/api/v1/analytics/payments/top-customers` | Top customers by payment |
| GET | `/api/v1/analytics/payments/by-status` | Payments by status |
| GET | `/api/v1/analytics/profit-and-loss` | Profit & loss statement |
| GET | `/api/v1/analytics/profit-and-loss/trend` | P&L trend |
| GET | `/api/v1/analytics/profit-and-loss/dashboard` | P&L dashboard |

#### Finance Module - Expenses (6 endpoints - NEW in v4.0)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/finance/expenses` | Create expense |
| GET | `/api/v1/finance/expenses/{id}` | Get expense by ID |
| GET | `/api/v1/finance/expenses` | List expenses |
| PUT | `/api/v1/finance/expenses/{id}` | Update expense |
| DELETE | `/api/v1/finance/expenses/{id}` | Delete expense |
| GET | `/api/v1/finance/expenses/summary` | Expense summary |

#### Finance Module - Statements (3 endpoints - NEW in v4.0)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/finance/statements/generate` | Generate statement |
| GET | `/api/v1/finance/statements/{statementId}/download` | Download statement |
| GET | `/api/v1/finance/statements/customer/{customerId}` | Get customer statements |

### 7.3 Endpoint Count Summary

| Module | Endpoints | Status |
|--------|-----------|--------|
| Authentication | 6 | ✅ Active |
| Customer Management | 8 | ✅ Active |
| Customer Device Management | 3 | ✅ **NEW** (v4.0) |
| PPPoE Management | 13 | ✅ Active |
| Network Device | 5 | ✅ **UPDATED** (+1 PUT) |
| WireGuard | 2 | ✅ Active |
| Hotspot | 8 | ✅ Active |
| Network Infrastructure | 18 | ✅ **UPDATED** (+2 VPN/provisioning) |
| Router Monitoring | 3 | ✅ Active |
| Network Discovery | 6 | ✅ Active |
| Tickets | 7 | ✅ Active |
| System Setup | ~16 | ✅ Active |
| Notification Providers | 7 | ✅ **UPDATED** (test-sms fixed) |
| Payment Integration | 3 | ✅ **NEWLY ACTIVE** |
| Analytics Module | 7 | ✅ **NEW** (v4.0) |
| Finance Module (Expenses + Statements) | 9 | ✅ **NEW** (v4.0) |
| **TOTAL** | **~125+** | |

---

## 8. Runtime Architecture

### 8.1 Docker Services

#### Service: `ibs-api` (Spring Boot Application)
- **Image**: Built from `Dockerfile` (multi-stage: Maven build → Temurin 17 JRE)
- **Container Name**: `ibs-api`
- **Network Mode**: Bridge (explicit port mapping, NO longer `host`)
- **Port**: `8381:8381` (host:container)
- **Dependencies**: db (healthy), wireguard (started)
- **Environment**: Uses `${VAR:-default}` syntax from `.env` file
- **Note**: Dockerfile now includes `RUN apk add --no-cache wireguard-tools` (v3.0)
- **SPRING_DATASOURCE_URL**: Defaults to `jdbc:postgresql://db:5432/ibsdb` (Docker internal DNS)

#### Service: `db` (PostgreSQL)
- **Image**: `postgres:16-alpine`
- **Container Name**: `ibs-postgres`
- **Port**: **5433:5432** (external:internal)
- **Database**: `ibsdb`
- **Health Check**: `pg_isready -U ibsuser -d ibsdb`
- **Volume**: `postgres_data:/var/lib/postgresql/data`

#### Service: `wireguard` (VPN Server)
- **Image**: `lscr.io/linuxserver/wireguard:latest`
- **Container Name**: `ibs-wireguard`
- **Timezone**: `Indian/Mauritius`
- **Server IP**: `${WIREGUARD_SERVER_PUBLIC_IP:-102.219.208.161}`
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
- **Port**: **30:80** (✅ **FIXED** in v4.0: host port 30 → container port 80, resolves M23)
- **Volume**: `./nginx/nginx.conf:/etc/nginx/conf.d/default.conf`
- **Dependencies**: ibs-api

### 8.2 Network Architecture

```
Internet/WAN
    │
    ├── Port 51820/UDP → WireGuard VPN (peers: mikrotik1,2,3; subnet: 10.8.0.0/16)
    ├── Port 30 → Nginx (port 80 internal) → localhost:8381 → Spring Boot API (✅ FIXED: M23)
    ├── Port 8381 → Spring Boot API (direct)
    ├── Port 5433 → PostgreSQL (external) / 5432 internal (Docker)
    ├── Port 1812/UDP → FreeRADIUS (RADIUS authentication)
    └── Port 1813/UDP → FreeRADIUS (RADIUS accounting)

Docker Internal Network (Bridge):
    ┌─────────────────────────────────────────────────┐
    │  Docker Bridge Network (default)                │
    │                                                  │
    │  WireGuard Tunnel: 10.8.0.0/16                  │
    │  WireGuard Billing Tunnel: 192.168.216.0/24     │
    │                                                  │
    │  PostgreSQL: db:5432 (internal DNS)              │
    │  API:        ibs-api:8381 (internal DNS)         │
    │  Nginx:      ibs-nginx:80 (internal DNS)         │
    │  FreeRADIUS: ibs-radius:1812-1813/UDP            │
    │  WireGuard:  ibs-wireguard:51820/UDP              │
    └─────────────────────────────────────────────────┘
```

**Note**: As of v4.0, `ibs-api` uses explicit port mapping (`8381:8381`) instead of `network_mode: "host"`. Inter-container communication uses Docker's internal DNS (service names: `db`, `ibs-postgres`, `wireguard`, `radius`).

---

## 9. Key Environment Variables & Configuration

### 9.1 Complete Environment Variable Reference

#### Core Application

| Variable | Default | Description |
|----------|---------|-------------|
| `SPRING_PROFILES_ACTIVE` | `dev` | Active Spring profile (dev/prod/uat) |
| `SERVER_PORT` | `8381` | HTTP server port |

#### Database (PostgreSQL)

| Variable | Default (dev) | Default (prod) |
|----------|---------------|----------------|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/ibsdb` | `jdbc:postgresql://ibs-postgres:5432/ibsdb` |
| `DB_USERNAME` / `SPRING_DATASOURCE_USERNAME` | `ibsuser` | `ibsuser` |
| `DB_PASSWORD` / `SPRING_DATASOURCE_PASSWORD` | `ibspass` | `ibspass` |

#### JWT Security

| Variable | Default | Override (.env) |
|----------|---------|-----------------|
| `JWT_SECRET` | `changeme_jwt_secret_at_least_32_chars` | `K7gNU3sdo+OL0wNhqoVWhr3g6s1xYv72ol/pe/Unols=` |
| `JWT_EXPIRATION_MS` | `60000` (60s) | `3600000` (60 min) |

#### Encryption Keys

| Variable | Default | Override (.env) |
|----------|---------|-----------------|
| `ENCRYPTION_SECRET_KEY` | `changeme_encryption_key_16_chars` | `iBsS3cr3tK3y1234` |
| `MIKROTIK_ENCRYPTION_KEY` | `changeme_mikrotik_key_32_chars` | `ikonex-mikrotik-key-32chars!!!!!` |

#### WireGuard VPN

| Variable | Default | Override (.env) |
|----------|---------|-----------------|
| `WIREGUARD_MOCK` | `true` | `true` |
| `WIREGUARD_CONFIG_PATH` | `/tmp/wg0.conf` | `/etc/wireguard/wg0.conf` |
| `WIREGUARD_SERVER_PUBLIC_KEY` | `mock_server_public_key` | `MOCK_SERVER_PUBLIC_KEY` |
| `WIREGUARD_SERVER_ENDPOINT` | `184.168.21.114:51820` | `102.219.208.161:51820` |
| `WIREGUARD_SERVER_IP` | `184.168.21.114` | `102.219.208.161` |
| `WIREGUARD_TUNNEL_BASE_IP` | `10.8.0` | `10.8.0.0/24` |
| `WIREGUARD_TUNNEL_BASE_SUBNET` | `10.8` | `10.8` (NEW in v3.0) |

#### M-Pesa Daraja API

| Variable | Default | Override (.env) |
|----------|---------|-----------------|
| `MPESA_CONSUMER_KEY` | `changeme_mpesa_consumer_key` | Actual sandbox key |
| `MPESA_CONSUMER_SECRET` | `changeme_mpesa_consumer_secret` | Actual sandbox secret |
| `MPESA_SHORTCODE` | `174379` | `174379` |
| `MPESA_PASSKEY` | `changeme_mpesa_passkey` | Actual sandbox passkey |
| `MPESA_CALLBACK_ALLOWED_IPS` | (empty — allow all) | — |

#### Mikrotik

| Variable | Default | Description |
|----------|---------|-------------|
| `MIKROTIK_CONNECTION_TIMEOUT` | `10000` | API connection timeout in ms |

#### FreeRADIUS (NEW in v3.0)

| Variable | Default | Description |
|----------|---------|-------------|
| `RADIUS_SHARED_SECRET` | (see .env.example) | FreeRADIUS shared secret |

---

## 10. Build & Run Instructions

### 10.1 Prerequisites

| Tool | Version | Purpose |
|------|---------|---------|
| Java JDK | 17+ | Compile and run |
| Apache Maven | 3.9+ (use `mvn` directly; `./mvnw` is broken) | Build automation |
| Docker | 24+ | Containerized deployment |
| Docker Compose | 2.20+ | Multi-service orchestration |
| PostgreSQL | 16+ | Database (Docker or local) |

**⚠️ KNOWN ISSUE**: `./mvnw` (Maven wrapper) is broken — missing `.mvn/wrapper/` directory. Use system-installed `mvn` instead.

### 10.2 Option A: Run with Docker Compose (Full Stack)

```bash
# 1. Navigate to project root
cd /home/nyererenicolas/Downloads/IBS-API220620261031/ibs-api

# 2. Copy and configure environment variables
cp .env.example .env
# Edit .env with your actual values

# 3. Build the application image
docker-compose build

# 4. Start all services
docker-compose up -d

# 5. Verify services
docker-compose ps
# Expected: ibs-api, ibs-postgres, ibs-wireguard, ibs-radius, ibs-nginx

# 6. View logs
docker-compose logs -f ibs-api

# 7. Check health
curl http://localhost:8381/actuator/health

# 8. Stop all
docker-compose down
```

### 10.3 Option B: Run Spring Boot Locally

```bash
# 1. Start PostgreSQL via Docker
docker compose up -d db

# 2. Set environment (or source .env)
export SPRING_PROFILES_ACTIVE=dev
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/ibsdb
export SPRING_DATASOURCE_USERNAME=ibsuser
export SPRING_DATASOURCE_PASSWORD=ibspass
export WIREGUARD_MOCK=true

# 3. Build and run
mvn clean package -DskipTests
java -jar target/ibs-api-0.0.1-SNAPSHOT.jar

# OR run with Maven:
mvn spring-boot:run
```

### 10.4 Access Points Summary

| Service | URL | Port |
|---------|-----|------|
| API (Direct) | `http://localhost:8381` | 8381 |
| API (Via Nginx) | `http://localhost:30` | 30 (⚠️ BROKEN — see M23) |
| Swagger UI | `http://localhost:8381/swagger-ui.html` | 8381 |
| OpenAPI Spec | `http://localhost:8381/v3/api-docs` | 8381 |
| Actuator Health | `http://localhost:8381/actuator/health` | 8381 |
| PostgreSQL (Docker ext) | `localhost:5433` | 5433 |
| FreeRADIUS Auth | `localhost:1812/udp` | 1812 UDP |
| FreeRADIUS Accounting | `localhost:1813/udp` | 1813 UDP |
| WireGuard VPN | `localhost:51820/udp` | 51820 UDP |

---

## 11. Integration Points

### 11.1 Mikrotik RouterOS API

- **Protocol**: Custom binary protocol over TCP
- **Default Port**: 8728
- **Connection Architecture**: ✅ **Thread-safe** — `MikrotikClientManager` (@Service) creates a new `MikrotikConnection` (AutoCloseable) per request. No shared socket state.
- **Authentication**: Username/password sent with `/login` command
- **Commands**: RouterOS CLI commands over API
- **Security**: Device credentials are encrypted using AES-256-GCM (`AesEncryptionUtil`)
- **Tunnel**: API calls go through WireGuard VPN tunnel for security

```
Old (v2.0): MikrotikClient (@Component singleton) → shared socket → race conditions
New (v3.0): MikrotikClientManager (@Service) → opens MikrotikConnection per request → AutoCloseable → thread-safe
```

### 11.2 FreeRADIUS

- **Protocol**: RADIUS (RFC 2865/2866)
- **Ports**: 1812/UDP (authentication), 1813/UDP (accounting)
- **SQL Backend**: `rlm_sql_postgresql` querying `radcheck`/`radreply` tables
- **Client Auth**: ✅ Restricted to `10.8.0.0/16` with secret `IBS_AAA_Secure_Secret_2026!`
- **Password Storage**: ✅ `NT-Password` (MD4 NT-Hash via BouncyCastle `RadiusPasswordUtil`)

### 11.3 M-Pesa Daraja API (Safaricom)

- **Provider**: Safaricom (Kenya)
- **API**: Daraja API v2
- **Authentication**: OAuth 2.0
- **Payment Flow**: STK Push
- **Callback**: Async callback to configured URL (CheckoutRequestID-based lookup)
- **Client**: Spring WebFlux `WebClient`
- **Controller Status**: ✅ TriggerPaymentController is **UNCOMMENTED and fully active** (3 endpoints)

### 11.4 Africa's Talking SMS

- **Configuration**: Stored in `NotificationProvider` database entity
- **Client**: `AfricaTalkingSmsSenderService`

### 11.5 Email (SMTP)

- **Library**: Spring Boot Mail Starter
- **Client**: `EmailSenderService`

---

## 12. Scheduled Tasks

| Scheduler | Frequency | Package | Purpose | Status |
|-----------|-----------|---------|---------|--------|
| `DisconnectScheduler` | Every 5 min | `customer.scheduler` | Marks expired PPPoE subscriptions, calls MikrotikService.disconnectUser() | ✅ **FIXED** — actively calls MikrotikService |
| `ExpiryScheduler` | Daily midnight | `customer.scheduler` | Marks expired subscriptions | ✅ Working |
| `SmsScheduler` | Daily 9AM | `customer.scheduler` | Sends expiry SMS alerts | ⚠️ Logs only, no actual SMS |
| `DeviceStatusScheduler` | Every 30s | `networkdevice.scheduler` | Polls Mikrotik device status | ✅ Working |
| `DeviceHealthScheduler` | Every 2 min | `networkdevice.scheduler` | Checks device online/offline | ✅ Working |
| `SessionExpiryScheduler` | Every 5 min | `networkdevice.scheduler` | Calls HotspotService.terminateExpiredSessions() | ✅ **FIXED** — terminates on hardware |
| `SessionRecoveryService` | On device recovery | `networkdevice.scheduler` | Re-creates hotspot users | ✅ Working |
| `HotspotReconciliationService` | Every 10 min | `networkdevice.scheduler` | Cross-references DB vs RADIUS | ⚠️ Logs only |
| `RouterDiscoveryScheduler` | Every 60s | `networkdiscovery.scheduler` | Scans network for routers | ✅ Working |
| `RouterHealthScheduler` | Every 30s | `network.monitoring` | Delegates to RouterTelemetryWorker | ✅ **FIXED** — @Async extracted |
| `SlaEscalationScheduler` | Every 10 min | `tickets.scheduler` | Escalates SLA-breached tickets | ✅ Working |
| `CustomerDeviceSyncScheduler` | Every 5 min | `customer.device.scheduler` | Syncs customer devices with routers (NEW in v4.0) | ✅ Working |

**Total**: 12 scheduled tasks (+ 1 dedicated @Async worker: `RouterTelemetryWorker`)

---

## 13. Security Analysis

### 13.1 Authentication

- **Type**: JWT-based stateless authentication
- **Algorithm**: HMAC-SHA256 (via JJWT 0.11.5 — uses deprecated API)
- **Secret**: Configurable via `JWT_SECRET` env var (default: `changeme_jwt_secret_at_least_32_chars`)
- **Expiration**: 60s default (`.env` overrides to 3600000ms = 60 min)
- **Filter**: `JwtAuthenticationFilter` intercepts all requests, extracts roles with `ROLE_` prefix
- **User Principal**: `UserPrincipal.java` (NEW in v4.0) — Implements `UserDetails` for Spring Security integration
- **Security Utils**: `SecurityUtils.java` (NEW in v4.0) — Utility class for security context and authentication helpers
- **Password Storage**: BCrypt hashing
- **Two-Factor**: Sys admin uses password + OTP (email-based) flow
- **OTP Comparison**: ✅ Uses `MessageDigest.isEqual()` for constant-time comparison (v3.0)

### 13.2 Authorization

- **Roles**: Defined in `roles` table
- **Permissions**: Role-Menu permissions via `role_menu_permissions` table
- **JWT Claims**: Single role stored per token
- **Public Endpoints**: Auth, Hotspot, PPPoE, M-Pesa callbacks, active packages
- **Method Security**: ✅ `@EnableMethodSecurity` added (v3.0) — enables `@PreAuthorize`, `@PostAuthorize`, `@Secured`

### 13.3 CORS Configuration

- **Allowed Origins**: Any (wildcard pattern `*`)
- **Allowed Methods**: GET, POST, PUT, DELETE, PATCH, OPTIONS
- **Allowed Headers**: Any (`*`)
- **Credentials**: Allowed (`allowCredentials: true`)

### 13.4 CSRF Protection

- **Status**: Disabled (`csrf.disable()`)
- **Reason**: Stateless JWT authentication does not require CSRF protection

### 13.5 Encryption

- **AES-256-GCM**: Used for Mikrotik device credentials (`AesEncryptionUtil`)
- **AES (plain)**: Used for notification provider API secrets (`EncryptionUtil`) — ⚠️ no IV, insecure
- **Separate Keys**: `ENCRYPTION_SECRET_KEY` (general) and `MIKROTIK_ENCRYPTION_KEY` (device-specific)
- **NT-Hash**: BouncyCastle MD4 for RADIUS NT-Password (`RadiusPasswordUtil`) — NEW in v3.0

### 13.6 Security Gaps & Recommendations

| Issue | Severity | Status | Recommendation |
|-------|----------|--------|---------------|
| M-Pesa credentials in `.env` committed to git | HIGH | ⚠️ Open | Move to secrets manager; add `.env` to `.gitignore` |
| `jwt.secret` default is placeholder string | HIGH | ✅ Improved | Now uses env var with `changeme` fallback |
| Encryption keys in properties files | HIGH | ⚠️ Open | Store in secure vault |
| Prod profile hardcodes `ibspass` | HIGH | ⚠️ Open | Use `${DB_PASSWORD}` in prod profile |
| `jwt.expiration-ms` = 60s default | MEDIUM | ⚠️ Open | Increase to 30-60 minutes |
| Wildcard CORS allowed | MEDIUM | ⚠️ Open | Restrict to specific origins in production |
| No rate limiting on auth endpoints | MEDIUM | ⚠️ Open | Implement rate limiting |
| No SSL/TLS configuration | HIGH | ⚠️ Open | Configure HTTPS in production |
| RADIUS secret `12345` | HIGH | ✅ **FIXED** (v3.0) | Now `IBS_AAA_Secure_Secret_2026!` |
| RADIUS allows `0.0.0.0/0` | HIGH | ✅ **FIXED** (v3.0) | Now restricted to `10.8.0.0/16` |
| RADIUS Cleartext-Password | HIGH | ✅ **FIXED** (v3.0) | Now uses NT-Password (MD4 NT-Hash) |
| BCrypt hash endpoint exposed | HIGH | ⚠️ Open | Remove or lock behind admin auth |
| Failed login audit logs `success=true` | HIGH | ⚠️ Open | Fix to log `false` on failure |
| Sys admin lockout is permanent | MEDIUM | ⚠️ Open | Add unlock mechanism |
| No token blacklisting/revocation | MEDIUM | ⚠️ Open | Implement token blacklist |
| OTP compared with `String.equals()` | LOW | ✅ **FIXED** (v3.0) | Now uses `MessageDigest.isEqual()` |
| No input sanitization on Mikrotik commands | HIGH | ⚠️ Open | Sanitize RouterOS command inputs |

---

## 14. Troubleshooting Guide

### 14.1 Application Fails to Start - Database Connection Refused

```bash
# Check PostgreSQL is running
docker ps | grep postgres

# Check port mapping (now 5433 externally)
docker compose ps db

# Test connection
psql -U ibsuser -h localhost -p 5433 -d ibsdb -c "SELECT 1;"

# Verify env vars
echo $SPRING_DATASOURCE_URL
```

### 14.2 Flyway Migration Fails

```bash
# Flyway runs automatically; for manual repair:
mvn flyway:repair
mvn flyway:info

# Note: application-dev.properties sets ddl-auto=update which may conflict with Flyway
```

### 14.3 JWT Token Issues

```bash
# Token expires in 60s by default (or 60 min if .env loaded)
# Get fresh token:
TOKEN=$(curl -s -X POST http://localhost:8381/api/v1/auth/userlogin \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' | jq -r '.data.token')

# Use token:
curl -H "Authorization: Bearer $TOKEN" http://localhost:8381/api/v1/system/packages
```

### 14.4 Maven Wrapper Broken

```bash
# ./mvnw fails with missing .mvn/wrapper/ error
# Use system mvn instead:
mvn clean package -DskipTests
```

### 14.5 Port Conflicts

```bash
# PostgreSQL: Docker maps to 5433 (not 5432) to avoid local pg conflicts
# API: 8381 (host network mode)
# Nginx: 30 (mapped 30:30 — BROKEN, see M23)

# Kill processes on specific ports:
lsof -ti:8381 | xargs kill -9
```

### 14.6 WireGuardService Fails Locally

```bash
# WireGuardService uses ProcessBuilder("wg", ...) which requires wireguard-tools
# In Docker: installed via apk add --no-cache wireguard-tools (see M22)
# Locally: install wireguard-tools for your OS:
#   Ubuntu/Debian: sudo apt install wireguard-tools
#   macOS: brew install wireguard-tools
#   Alpine: apk add wireguard-tools
```

---

## 15. Local Development Setup (Step-by-Step)

### 15.1 Prerequisites

| Tool | Version | Install Command |
|------|---------|-----------------|
| Java JDK | 17+ | `sdk install java 17.0.11-tem` (SDKMAN) or download from Adoptium |
| Apache Maven | 3.9+ | `sdk install maven 3.9.6` or `brew install maven` |
| Docker | 24+ | [docker.com/get-docker](https://docker.com/get-docker) |
| Docker Compose | 2.20+ | Included with Docker Desktop |
| PostgreSQL | 16+ | Only needed for Option C (local) |
| wireguard-tools | Latest | Only needed for Option C or local WireGuard testing |
| jq | Latest | Optional: for parsing JSON in curl examples |

### 15.2 Option A: Full Docker Compose Stack (Recommended)

Best for: First-time setup, production-like environment, integration testing.

```bash
# 1. Clone and navigate
cd /home/nyererenicolas/Downloads/IBS-API220620261031/ibs-api

# 2. Configure environment
cp .env.example .env
# Edit .env — set at minimum:
#   JWT_SECRET=<32+ char secret>
#   ENCRYPTION_SECRET_KEY=<exactly 16 chars>
#   MIKROTIK_ENCRYPTION_KEY=<exactly 32 chars>
#   DB_USERNAME=ibsuser
#   DB_PASSWORD=<your-db-password>

# 3. Build all images
docker-compose build

# 4. Start all services
docker-compose up -d

# 5. Verify all 5 services are running
docker-compose ps
# Expected output:
#   ibs-api       | Up | 0.0.0.0:8381->8381/tcp
#   ibs-postgres  | Up (healthy) | 0.0.0.0:5433->5432/tcp
#   ibs-wireguard | Up | 0.0.0.0:51820->51820/udp
#   ibs-radius    | Up | 0.0.0.0:1812-1813->1812-1813/udp
#   ibs-nginx     | Up | 0.0.0.0:30->30/tcp

# 6. Wait for Spring Boot to finish Flyway migrations (~30s)
docker-compose logs -f ibs-api | grep -m1 "Started IbsApiApplication"

# 7. Verify API health
curl -s http://localhost:8381/actuator/health | jq .
# Expected: {"status": "UP"}

# 8. Open Swagger UI
# Browser: http://localhost:8381/swagger-ui.html
```

### 15.3 Option B: Docker DB + FreeRADIUS + Local Spring Boot

Best for: Active development, fast iteration, debugging with IDE.

```bash
# 1. Start only infrastructure services
docker compose up -d db radius wireguard

# 2. Wait for PostgreSQL health check
docker compose ps db  # should show "(healthy)"

# 3. Set environment variables
export SPRING_PROFILES_ACTIVE=dev
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/ibsdb
export SPRING_DATASOURCE_USERNAME=ibsuser
export SPRING_DATASOURCE_PASSWORD=ibspass
export WIREGUARD_MOCK=true

# 4. Run Spring Boot
mvn spring-boot:run

# OR with IDE:
# Run IbsApiApplication.java with the above env vars in Run Configuration
```

### 15.4 Option C: Everything Local

Best for: CI/CD pipelines, environments without Docker, full control.

```bash
# 1. Install PostgreSQL 16
# Ubuntu: sudo apt install postgresql-16
# macOS: brew install postgresql@16

# 2. Create database and user
sudo -u postgres psql
CREATE USER ibsuser WITH PASSWORD 'ibspass';
CREATE DATABASE ibsdb OWNER ibsuser;
\q

# 3. Install FreeRADIUS
# Ubuntu: sudo apt install freeradius freeradius-postgresql
# Configure radius/mods-enabled/sql and radius/clients.conf
# Copy radius/ configs to /etc/freeradius/3.0/

# 4. Install WireGuard tools (for WireGuardService)
# Ubuntu: sudo apt install wireguard-tools

# 5. Run Spring Boot (Flyway creates all tables)
export SPRING_PROFILES_ACTIVE=dev
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ibsdb
export WIREGUARD_MOCK=true
mvn spring-boot:run
```

### 15.5 Verifying Each Service

| Service | Verification Command | Expected Result |
|---------|---------------------|-----------------|
| PostgreSQL | `psql -U ibsuser -h localhost -p 5433 -d ibsdb -c "SELECT 1;"` | Returns `1` |
| FreeRADIUS | `echo "User-Name=test" \| radclient localhost:1812 auth testing123` | `Received response` |
| Spring Boot | `curl http://localhost:8381/actuator/health` | `{"status":"UP"}` |
| Swagger UI | Open `http://localhost:8381/swagger-ui.html` in browser | API docs page |
| Flyway | `curl -H "Authorization: Bearer $T" http://localhost:8381/api/v1/system/packages` | JSON array |

### 15.6 Common Startup Issues

| Issue | Cause | Fix |
|-------|-------|-----|
| `Connection refused` on port 5432 | PostgreSQL not started or wrong port | Use port 5433 for Docker: `jdbc:postgresql://localhost:5433/ibsdb` |
| Flyway migration conflict | `ddl-auto=update` in dev profile | Either remove `application-dev.properties` override or accept JPA/Flyway coexistence |
| `wireguard-tools not found` | Running locally without WireGuard | Install `wireguard-tools` or set `WIREGUARD_MOCK=true` |
| `Port 8381 already in use` | Another instance running | `lsof -ti:8381 \| xargs kill -9` |
| `JWT_SECRET is too short` | Default placeholder not replaced | Set a 32+ character secret in `.env` |
| nginx returns 502/empty | Port mismatch M23 | Access API directly at `localhost:8381` instead of `localhost:30` |

---

## 16. Frontend Integration Guide

### 16.1 API Base URL

| Access Method | URL | Status |
|---------------|-----|--------|
| Direct (recommended) | `http://localhost:8381` | ✅ Working |
| Via Nginx | `http://localhost:30` | ❌ **Broken** (M23: port mismatch) |

**Recommendation**: Use `http://localhost:8381` directly until M23 is fixed.

### 16.2 Authentication Flow

#### Standard User Login

```bash
# Step 1: Login
curl -X POST http://localhost:8381/api/v1/auth/userlogin \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "admin123"}'

# Response:
# {
#   "status": 200,
#   "success": true,
#   "message": "Login successful",
#   "data": {
#     "token": "eyJhbGciOiJIUzI1NiJ9...",
#     "username": "admin",
#     "role": "ADMIN"
#   }
# }

# Step 2: Use token
curl -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..." \
  http://localhost:8381/api/v1/customers
```

#### Sys Admin Login (Two-Factor)

```bash
# Step 1: Password login
curl -X POST http://localhost:8381/api/v1/auth/sysadminlogin \
  -H "Content-Type: application/json" \
  -d '{"username": "sysadmin", "password": "admin123"}'
# Response: OTP sent to email

# Step 2: OTP verification
curl -X POST http://localhost:8381/api/v1/auth/sysadminlogin/verify \
  -H "Content-Type: application/json" \
  -d '{"username": "sysadmin", "otp": "123456"}'
# Response: JWT token
```

#### Token Details

| Property | Value |
|----------|-------|
| Type | Bearer JWT |
| Header | `Authorization: Bearer <token>` |
| Algorithm | HMAC-SHA256 |
| Expiration | 60 minutes (configurable via `JWT_EXPIRATION_MS`) |
| Claims | `sub` (username), `role` (single role with `ROLE_` prefix) |

### 16.3 CORS Configuration

- **Allowed Origins**: All (`*` wildcard pattern)
- **Allowed Methods**: GET, POST, PUT, DELETE, PATCH, OPTIONS
- **Allowed Headers**: All (`*`)
- **Credentials**: Enabled (`allowCredentials: true`)

Frontend can make cross-origin requests without additional configuration.

### 16.4 API Documentation

| Resource | URL |
|----------|-----|
| Swagger UI | `http://localhost:8381/swagger-ui.html` |
| OpenAPI 3.0 Spec (JSON) | `http://localhost:8381/v3/api-docs` |
| OpenAPI 3.0 Spec (YAML) | `http://localhost:8381/v3/api-docs.yaml` |

### 16.5 Response Format

All API responses use the `ApiResponse<T>` wrapper:

```json
{
  "status": 200,
  "success": true,
  "message": "Operation successful",
  "data": { ... },
  "timestamp": "2026-07-13T10:00:00"
}
```

Error responses:
```json
{
  "status": 404,
  "success": false,
  "message": "Customer not found with id: 999",
  "data": null,
  "timestamp": "2026-07-13T10:00:00"
}
```

### 16.6 Key Frontend Workflows

#### 1. Customer Management
```
POST   /api/v1/customers              → Create customer
GET    /api/v1/customers              → List (paginated: ?page=0&size=20)
GET    /api/v1/customers/{idxno}      → Get by ID
PUT    /api/v1/customers/{idxno}      → Update
DELETE /api/v1/customers/{idxno}      → Delete
PATCH  /api/v1/customers/{idxno}/renew         → Renew subscription
PATCH  /api/v1/customers/{idxno}/toggle-active → Toggle active/inactive
```

#### 2. PPPoE Account Lifecycle
```
Create Account → POST /api/v1/pppoe/accounts
Assign Package → POST /api/v1/pppoe/subscriptions/activate
Renew          → POST /api/v1/pppoe/subscriptions/renew
Expire         → (automatic via ExpiryScheduler)
Disconnect     → (automatic via DisconnectScheduler → MikrotikService)
```

#### 3. Hotspot Session Flow
```
Initiate Payment → POST /api/v1/hotspot/initiate (triggers STK Push)
Callback         → POST /api/v1/hotspot/payment/callback (activates session)
Reconnect        → POST /api/v1/hotspot/reconnect (checks active session by MAC)
Expire           → (automatic via SessionExpiryScheduler → HotspotService)
```

#### 4. Network Infrastructure Hierarchy
```
Regions   → CRUD at /api/v1/network/regions
Locations → CRUD at /api/v1/network/locations (nested under region)
Stations  → CRUD at /api/v1/network/stations (nested under location)
Routers   → Onboard at /api/v1/network/routers/onboard
VPN       → POST /api/v1/network/routers/onboard-vpn (ZTP script)
Service   → POST /api/v1/network/routers/{id}/provision-service-plane (AAA)
```

#### 5. Router Monitoring (SSE)
```
GET /api/v1/network/monitoring/router/{routerId}/live
Accept: text/event-stream

Events stream real-time telemetry:
  data: {"cpuUsage": 15.2, "freeMemory": 256000, "activePppoe": 42, ...}
```

#### 6. Payment Integration
```
Trigger Payment → POST /api/v1/payments/trigger
                  { "packageId": 1, "customerNumber": "254712345678" }
Query Payments  → GET /api/v1/payments?paymentmode=MPESA&issuccessfull=true
Callback        → POST /api/v1/payments/mpesa/callback (auto-called by Safaricom)
```

### 16.7 Error Handling

The `GlobalExceptionHandler` returns consistent error responses:

| HTTP Status | When | Example |
|-------------|------|---------|
| 400 | Validation failed | Missing required fields |
| 401 | No/invalid JWT token | Expired or malformed token |
| 403 | Insufficient permissions | Wrong role for endpoint |
| 404 | Resource not found | Customer ID doesn't exist |
| 500 | Internal server error | Database connection failure |

### 16.8 Public vs Protected Endpoints

| Category | Auth Required | Examples |
|----------|--------------|---------|
| **Public** | No | `/api/v1/auth/*`, `/api/v1/hotspot/**`, `/api/v1/pppoe/**`, `/api/v1/payments/mpesa/callback`, `/api/v1/system/packages/active`, `/swagger-ui/**` |
| **Protected** | JWT Bearer token | All other endpoints, including `/api/v1/customers`, `/api/v1/network/**`, `/api/v1/tickets`, `/api/v1/system-setup/**` |

### 16.9 Suggested Frontend Tech Stack

| Layer | Recommended | Notes |
|-------|------------|-------|
| HTTP Client | Axios (React/Vue) or Fetch API | Set base URL to `http://localhost:8381` |
| State Management | Zustand, Pinia, or NgRx | Cache JWT token, user info |
| Auth Interceptor | Request interceptor | Auto-attach `Authorization: Bearer <token>` header |
| Token Refresh | Timer-based | Refresh before 60-minute expiry |
| SSE Client | EventSource API | For router monitoring dashboard |
| Form Validation | Client-side + server-side | Server uses `@Valid` annotations |
| Error Display | Toast/snackbar | Parse `ApiResponse.message` for user-friendly display |
| Charts | Chart.js, Recharts, or ApexCharts | For router telemetry and analytics |

---

## Appendix A: Complete Entity Relationship Diagram

### A.1 Text-Based ERD

```
┌─────────────────────────────────────────────────────────────────────────────────────┐
│                                AUTHENTICATION MODULE                                │
└─────────────────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐       ┌──────────────────────────┐
│         users            │       │       apiuser            │
│ (3 entity classes!)      │       │──────────────────────────│
│──────────────────────────│       │ PK  idxno (BIGSERIAL)    │
│ PK  idxno (BIGSERIAL)    │       │     username             │
│     username (UNIQUE)    │       │     email                │
│     userid               │       │     phonenumber          │
│     password (bcrypt)    │       │     loginpassword (bcrypt│
│     role                 │       │     loginattempts        │
│     fname, middle_name   │       │     locked               │
│     other_name           │       │     accesstime           │
│     full_name (computed) │       └──────────────────────────┘
│     email (UNIQUE)       │
│     phone_number (UNIQUE)│       ┌──────────────────────────┐
│     isactive             │       │      otp_tokens          │
│     created_at           │       │──────────────────────────│
│     can_login            │       │ PK  id (BIGSERIAL)       │
└──────────────────────────┘       │     email                │
                                   │     otp                  │
                                   │     expires_at           │
                                   │     used                 │
                                   │     created_at           │
                                   └──────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────────┐
│                             SYSTEM SETUP MODULE                                      │
└─────────────────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐       ┌──────────────────────────┐
│   roles                  │       │      menu_items          │
│──────────────────────────│       │──────────────────────────│
│ PK  idxno (BIGSERIAL)    │──┐    │ PK  idxno (BIGSERIAL)    │──┐
│     role_code (UNIQUE)   │  │    │     parent_id            │  │
│     name (UNIQUE)        │  │    │     label                │  │
│     description          │  │    │     route                │  │
│     created_at           │  │    │     icon                 │  │
└──────────────────────────┘  │    │     sort_order           │  │
                              │    │     is_active             │  │
┌──────────────────────────┐  │    │     menu_id              │  │
│  role_menu_permissions   │  │    └──────────────────────────┘  │
│──────────────────────────│  │                                   │
│ PK  role_id ─────────────│──┘    ┌──────────────────────────┐  │
│ PK  menu_item_id ────────│───────│     sys_parameters       │  │
│     can_view             │       │──────────────────────────│  │
│     can_create           │       │ PK  idxno               │  │
│     can_edit             │       │     param_code           │  │
│     can_delete           │       │     param_name           │  │
└──────────────────────────┘       │     param_cat            │  │
                                   │     param_assoc          │  │
┌──────────────────────────┐       │     item_code            │  │
│      audit_log           │       └──────────────────────────┘  │
│──────────────────────────│                                     │
│ PK  idxno (BIGSERIAL)    │       ┌──────────────────────────┐  │
│     username             │       │     net_packages         │  │
│     module               │       │──────────────────────────│  │
│     sub_module           │       │ PK  idxno (SEQUENCE)     │  │
│     action_description   │       │     package_name         │  │
│     action               │       │     price                │  │
│     access_time          │       │     package_category     │  │
│     access_to            │       │     validity_type/value  │  │
└──────────────────────────┘       │     speed_download/upload │  │
                                   │     rate_limit           │  │
                                   │     enable_burst         │  │
                                   │     burst_*              │  │
                                   │     active_status        │  │
                                   │     is_approved          │  │
                                   └──────────────────────────┘  │

┌─────────────────────────────────────────────────────────────────────────────────────┐
│                               CUSTOMER MODULE                                       │
└─────────────────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐       ┌──────────────────────────┐
│       customers          │       │    pppoe_accounts        │
│──────────────────────────│       │──────────────────────────│
│ PK  idxno (SEQUENCE)     │       │ PK  id (UUID)            │
│     username (UNIQUE)    │       │     customer_id (UUID)   │
│     password             │       │     username (UNIQUE)    │
│     firstname, lname     │       │     password_hash        │
│     email (UNIQUE)       │       │     router_id (UUID)     │
│     phone_number (UNIQUE)│       │     status (ENUM)        │
│     is_active            │       │     is_active            │
│     ip, acno             │       │     created_at/updated_at│
│     package, custtype    │       └──────────────────────────┘
│     issub_active         │
│     can_login            │       ┌──────────────────────────┐
│     role                 │       │   pppoe_subscriptions    │
│     datecreated          │       │──────────────────────────│
└──────────────────────────┘       │ PK  id (UUID)            │
                                   │     customer_id (UUID)   │
┌──────────────────────────┐       │     package_id (UUID)──┐ │
│      subscriber          │       │     start_date         │ │
│──────────────────────────│       │     expiry_date        │ │
│ PK  idxno (BIGSERIAL)    │       │     status (ENUM)      │ │
│     user_idxno (FK)      │       │     is_active          │ │
│     acno                 │       └──────────────────────────┘ │
│     accesspoint          │                                     │
│     ip                   │       ┌──────────────────────────┐ │
│     package (quoted)     │       │   pppoe_packages         │ │
│     custtype             │       │──────────────────────────│ │
│     is_sub_active        │       │ PK  id (UUID)            │─┘
│     expiry_date          │       │     name (UNIQUE)        │
└──────────────────────────┘       │     upload/download_speed│
                                   │     duration_days        │
┌──────────────────────────┐       │     mikrotik_rate_limit  │
│   pppoe_payments         │       └──────────────────────────┘
│──────────────────────────│
│ PK  id (UUID)            │       ┌──────────────────────────┐
│     customer_id (UUID)   │       │   pppoe_radius_logs      │
│     phone_number         │       │──────────────────────────│
│     mpesa_receipt (UNIQ) │       │ PK  id (UUID)            │
│     amount               │       │     username             │
│     status (ENUM)        │       │     action (ENUM)        │
│     is_active            │       │     reason               │
│     checkout_request_id  │  ←NEW │     timestamp            │
└──────────────────────────┘       └──────────────────────────┘

┌──────────────────────────┐
│   pppoe_alert_configs    │       ┌──────────────────────────┐
│──────────────────────────│       │   hot_spot_session       │
│ PK  id (UUID)            │       │──────────────────────────│
│     customer_id (UNIQUE) │       │ PK  id (BIGSERIAL)       │
│     notify_days          │       │     device_id (FK)───────│──┐
│     is_active            │       │     mac_address          │  │
└──────────────────────────┘       │     ip_address           │  │
                                   │     client/payer_phone   │  │
                                   │     mpesa_reference      │  │
                                   │     voucher_code         │  │
                                   │     amount_paid          │  │
                                   │     package_id/name      │  │
                                   │     bandwidth_profile    │  │
                                   │     session_status       │  │
                                   │     started/expires/ended│  │
                                   │     session_timeout      │  │
                                   └──────────────────────────┘  │

┌─────────────────────────────────────────────────────────────────────────────────────┐
│                          NETWORK DEVICE MODULE                                      │
└─────────────────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐       ┌──────────────────────────┐
│     network_device       │       │  device_mac_history      │
│──────────────────────────│       │──────────────────────────│
│ PK  id (UUID)            │──┐    │ PK  id (BIGSERIAL)       │
│     name                 │  │    │     phone_number         │
│     ip_address           │  │    │     mac_address          │
│     port (8728)          │  │    │     device_name          │
│     device_type          │  │    │     device_type          │
│     username             │  │    │     last_used_at         │
│     password (AES-GCM)   │  │    │     times_used           │
│     site/region/location │  │    └──────────────────────────┘
│     active/online        │  │
│     vpn_ip               │  │
│     wireguard_public_key │  │
│     wireguard_status     │  │
│     max/current_sessions │  │
│     hotspot_subnet       │  │
│     cpu_load/uptime      │  │
│     jsonrecord (TEXT)    │  │
│     last_checked_at      │  │
│     last_seen_at         │  │
│     created_at           │  │
└──────────────────────────┘  │
                              │
┌─────────────────────────────┘
│
│   ┌───────────────────────────────────────────────────────────────────────────┐
│   │                     NETWORK INFRASTRUCTURE MODULE                         │
│   └───────────────────────────────────────────────────────────────────────────┘
│
│   ┌──────────────────────────┐       ┌──────────────────────────┐
│   │       regions            │       │      stations            │
│   │──────────────────────────│       │──────────────────────────│
│   │ PK  idxno (BIGSERIAL)    │──┐    │ PK  idxno (BIGSERIAL)    │
│   │     region_code (UNIQUE) │  │    │     location_idxno (FK)──│──┐
│   │     name                 │  │    │     name                 │  │
│   │     description          │  │    │     power_type           │  │
│   │     is_active            │  │    │     backhaul_type        │  │
│   └──────────────────────────┘  │    │     is_active            │  │
│                                 │    └──────────────────────────┘  │
│   ┌──────────────────────────┐  │                                  │
│   │      locations           │  │    ┌──────────────────────────┐  │
│   │──────────────────────────│  │    │  router_health_snapshots │  │
│   │ PK  idxno (BIGSERIAL)    │──┘    │──────────────────────────│  │
│   │     region_idxno (FK)    │       │ PK  idxno (BIGSERIAL)    │  │
│   │     name                 │       │     router_id (FK)       │  │
│   │     latitude/longitude   │       │     cpu_usage            │  │
│   │     is_active            │       │     total/free_memory    │  │
│   └──────────────────────────┘       │     temperature          │  │
│                                      │     active_pppoe/hotspot │  │
│   ┌──────────────────────────┐       │     uptime/latency_ms    │  │
│   │    network_routers       │       │     created_at           │  │
│   │    (51+ columns)         │───────└──────────────────────────┘  │
│   │──────────────────────────│                                    │
│   │ PK  idxno (BIGSERIAL)    │       ┌──────────────────────────┐ │
│   │     name/ip/mac          │       │ network_credentials      │ │
│   │     router_type/status   │       │──────────────────────────│ │
│   │     station_idxno (FK)───│───────│ PK  id (UUID)            │ │
│   │     router_username/pass │       │     profile_name         │ │
│   │     vpn_ip (VARCHAR 50)  │  ←NEW │     username             │ │
│   │     wireguard_public_key │  ←NEW │     password_encrypted   │ │
│   │     (many more fields)   │       │     api_port/ssh_port    │ │
│   └──────────────────────────┘       │     device_type          │ │
│                                      └──────────────────────────┘ │

┌─────────────────────────────────────────────────────────────────────────────────────┐
│                           PAYMENT INTEGRATION MODULE                                │
└─────────────────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐
│     trigger_payments     │
│──────────────────────────│
│ PK  idxno (INTEGER ID.)  │
│     package_id (INTEGER) │
│     package_uuid (UUID)  │
│     datecreated          │
│     paymentmode          │
│     customer_number      │
│     issuccessfull        │
│     voucher_code         │
│     checkout_request_id  │  ← NEW (V11)
│     mpesa_receipt        │  ← NEW (V11)
│     status (default      │  ← NEW (V11)
│          'PENDING')      │
└──────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────────┐
│                           NOTIFICATION MODULE                                       │
└─────────────────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐
│  notification_providers  │
│──────────────────────────│
│ PK  idxno (BIGSERIAL)    │
│     channel (SMS/EMAIL)  │
│     provider_name        │
│     api_url              │
│     api_key              │
│     api_secret (encrypted)│
│     sender_id            │
│     from_email           │
│     from_name (UNIQUE)   │
│     is_active            │
│     created_at/updated_at│
└──────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────────┐
│                             TICKETS MODULE                                          │
└─────────────────────────────────────────────────────────────────────────────────────┘

┌──────────────────────────┐       ┌──────────────────────────┐
│        tickets           │       │    ticket_comments       │
│──────────────────────────│       │──────────────────────────│
│ PK  idxno (BIGSERIAL)    │──┐    │ PK  idxno (BIGSERIAL)    │
│     ticket_number (UNIQ) │  │    │     ticket_idxno (FK)───│─┘
│     title                │  │    │     author_user (FK)     │
│     description          │  │    │     author_customer (FK) │
│     status (ENUM)        │  │    │     comment              │
│     priority (ENUM)      │  │    │     created_at           │
│     creator_user (FK)    │  │    │     is_active            │
│     creator_customer(FK) │  │    └──────────────────────────┘
│     assigned_agent (FK)  │  │
│     customer (FK)        │  │
│     router (FK)          │  │
│     created_at/updated_at│  │
│     resolved_at/closed_at│  │
│     sla_deadline         │  │
│     is_escalated         │  │
│     version (@Version)   │  │
└──────────────────────────┘  │
```

### A.2 Key Relationship Summary

| Source Entity | Relationship | Target Entity | Foreign Key |
|--------------|--------------|---------------|-------------|
| `User` | Logical ref | `Role` | `User.role` → `Role.roleCode` (string, no JPA FK) |
| `RoleMenuPermission` | Composite PK | `Role` + `MenuItem` | Composite key columns |
| `MenuItem` | Self-Ref | `MenuItem` | `parentId` |
| `Region` | One-to-Many | `Location` | `region_idxno` (JPA `@OneToMany`) |
| `Location` | One-to-Many | `Station` | `location_idxno` (JPA `@OneToMany`) |
| `Station` | One-to-Many | `NetworkRouter` | `station_idxno` |
| `NetworkRouter` | One-to-Many | `RouterHealthSnapshot` | `router_id` (JPA `@ManyToOne`) |
| `Subscriber` | Logical ref | `CustomerUser` | `userIdxno` (plain column, no JPA FK) |
| `PppoeAccount` | Logical ref | UUID customer | `customerId` (UUID, no JPA FK) |
| `PppoeSubscription` | Logical ref | UUID package | `packageId` (UUID, no JPA FK) |
| `HotspotSession` | Many-to-One | `NetworkDevice` | `device_id` (JPA `@ManyToOne`) |
| `Ticket` | Many-to-One | `SystemUser`, `Customer`, `NetworkRouter` | Multiple JPA FKs |
| `TicketComment` | Many-to-One | `Ticket`, `SystemUser`, `Customer` | Multiple JPA FKs |

---

## Appendix B: API Flow Diagrams

### B.1 Flow 1: PPPoE Subscription & RADIUS Authentication

```
[Admin] → POST /api/v1/customers → Creates CustomerUser + Subscriber + RADIUS user
[Admin] → POST /api/v1/pppoe/subscriptions/activate → Assigns package
[Mikrotik] → RADIUS Access-Request (UDP 1812) → FreeRADIUS → PostgreSQL → Accept/Reject
[ExpiryScheduler] → Marks expired subscriptions daily at midnight
[DisconnectScheduler] → Marks expired subscriptions EXPIRED, calls MikrotikService.disconnectUser()
```

### B.2 Flow 2: Hotspot Session (M-Pesa Payment)

```
[Client] → POST /api/v1/hotspot/initiate → Creates PENDING session + STK Push
[M-Pesa] → POST /api/v1/hotspot/payment/callback → Activates session + creates RADIUS user
[Client] → POST /api/v1/hotspot/reconnect → Checks active session by MAC
[SessionExpiryScheduler] → Calls HotspotService.terminateExpiredSessions() every 5 min
```

### B.3 Flow 3: Network Infrastructure Onboarding

```
[Admin] → POST /api/v1/network/regions → Create region
[Admin] → POST /api/v1/network/locations → Create location in region
[Admin] → POST /api/v1/network/stations → Create station in location
[Admin] → POST /api/v1/network/routers/validate-connectivity → Test router
[Admin] → POST /api/v1/network/routers/onboard → Persist router with credentials
[Admin] → POST /api/v1/network/routers/onboard-vpn → WireGuard VPN onboarding + ZTP script
[Admin] → POST /api/v1/network/routers/{id}/provision-service-plane → AAA provisioning
[RouterHealthScheduler] → Delegates to RouterTelemetryWorker → Polls telemetry every 30s
[Admin] → GET /api/v1/network/monitoring/router/{id}/live → SSE stream
```

### B.4 Flow 4: PPPoE Subscriber Provisioning

```
[Admin] → POST /api/v1/network/provisioning/pppoe → Async provisioning
[ProvisioningService] → Selects least-loaded router → Connects via MikrotikConnection → Creates PPPoE secret
[CapacityService] → Calculates load (40% CPU + 60% session) → HEALTHY/WARNING/CRITICAL
```

### B.5 Flow 5: Payment Integration (Trigger Payment)

```
[Client] → POST /api/v1/payments/trigger → Creates payment + STK Push
[M-Pesa] → POST /api/v1/payments/mpesa/callback → Finds by checkoutRequestId, updates status
[Admin] → GET /api/v1/payments?issuccessfull=true → Query payments with filters
```

---

## Appendix C: Mikrotik Integration Deep Dive

### C.1 Mikrotik Connection Architecture (v3.0)

**Previous (v2.0)**: `MikrotikClient` was a `@Component` (singleton) with instance-level socket state. NOT thread-safe — multiple schedulers and request threads sharing this bean caused race conditions (EOFException, socket corruption).

**Current (v3.0)**: `MikrotikClientManager` is a `@Service` factory that creates a new `MikrotikConnection` per request. `MikrotikConnection` implements `AutoCloseable` and encapsulates the TCP socket + RouterOS binary protocol. Each request gets its own connection — fully thread-safe.

```
Old: MikrotikClient (@Component singleton) → shared socket → race conditions
New: MikrotikClientManager (@Service) → opens MikrotikConnection per request → AutoCloseable → thread-safe
```

Key files:
- `networkdevice/client/MikrotikConnection.java` (250 lines) — AutoCloseable RouterOS binary protocol, per-request socket
- `networkdevice/client/MikrotikClientManager.java` (49 lines) — Factory service, creates MikrotikConnection with decrypted credentials
- `networkdevice/client/MikrotikClient.java` — Retained as utility (reduced role)

### C.2 Binary Protocol

```
Word Encoding:
  Length < 128:    1 byte length + data
  Length < 16384:  2 bytes (0x80 | high) + low + data
  Length < 2097152: 3 bytes (0xC0 | high) + mid + low + data

Sentence: Command word + Attribute words + Empty word (terminator)
Response: !done / !trap / !fatal / !re (result rows)
```

### C.3 Commands Used

| Command | Purpose | Used In |
|---------|---------|---------|
| `/login` | Authenticate | `MikrotikConnection.login()` |
| `/system/resource/print` | CPU, memory, uptime | `DeviceHealthScheduler` |
| `/system/identity/print` | Router hostname | `RouterDiscoveryScheduler` |
| `/interface/wireguard/*` | WireGuard config | VPN onboarding |
| `/ip/hotspot/active/*` | Hotspot sessions | `HotspotSessionService` |
| `/ip/hotspot/user/*` | Hotspot users | `HotspotSessionService` |
| `/ip/hotspot/profile/*` | Hotspot profiles | `HotspotSessionService` |
| `/ppp/secret/*` | PPPoE users | `ProvisioningService` |
| `/ppp/aaa/set` | PPP accounting | `ServicePlaneOrchestrator` |
| `/radius/incoming/set` | RADIUS config | `ServicePlaneOrchestrator` |

---

## Appendix D: FreeRADIUS Configuration

### D.1 SQL Module

```ini
# radius/mods-enabled/sql
sql {
    driver = "rlm_sql_postgresql"
    dialect = "postgresql"
    server = "db"           # Docker service name
    port = 5432
    login = "ibsuser"
    password = "ibspass"    # ⚠️ Hardcoded
    radius_db = "ibsdb"
    read_clients = yes
}
```

### D.2 NAS Clients

```
# radius/clients.conf
client mikrotik {
    ipaddr = 10.8.0.0/16                        # ✅ Restricted to WireGuard tunnel subnet
    secret = IBS_AAA_Secure_Secret_2026!         # ✅ Strong shared secret
}
```

### D.3 RADIUS User Management

The IBS-API manages RADIUS users via direct JDBC to `radcheck`/`radreply` tables:
- `RadiusUserService` — PPPoE users (NT-Password via RadiusPasswordUtil, Mikrotik-Rate-Limit, Session-Timeout)
- `HotspotRadiusService` — Hotspot voucher users (NT-Password via RadiusPasswordUtil; voucher code = username = password)

✅ **SECURITY**: Passwords now stored as `NT-Password` (MD4 NT-Hash) using BouncyCastle `RadiusPasswordUtil.generateNtHash()`. Both services use NT-Password consistently.

---

## Appendix E: Empty Packages Status

### E.1 Package Inventory

| Package | Path | Status | Files |
|---------|------|--------|-------|
| `session/` | `session/` | Empty (no .java files) | 0 |
| `userportal/` | `userportal/` | Empty (no .java files) | 0 |
| `util/` | `util/` | Empty (no .java files) | 0 |

**Updated in v4.0**: `finance/` and `security/service/` are now populated.

### E.2 Recommendations

| Package | Recommendation | Priority |
|---------|---------------|----------|
| `finance/` | Implement for financial reporting, invoicing, revenue tracking | HIGH |
| `session/` | Evaluate necessity — JWT + HotspotSession may suffice | LOW |
| `userportal/` | Implement for customer self-service portal | MEDIUM |
| `security/service/` | Implement `UserDetailsService` for proper Spring Security integration | MEDIUM |
| `util/` | Consolidate shared utilities (encryption, OTP generation) | LOW |

---

## Appendix F: Known Bugs & Issues Tracker

### F.1 Critical Issues (Severity: CRITICAL)

| # | Issue | Location | Description | Status |
|---|-------|----------|-------------|--------|
| C1 | `MikrotikClient` not thread-safe | `networkdevice/client/MikrotikClient.java` | Singleton `@Component` with instance-level socket state shared across schedulers and request threads. Will cause `EOFException` and socket corruption under concurrent access. | ✅ **FIXED** (v3.0) — Replaced with `MikrotikClientManager` → `MikrotikConnection` (AutoCloseable, per-request). Thread-safe by design. |
| C2 | Duplicate entity mapping for `users` table | `customer/entity/CustomerUser.java` + `customer/entity/NewUser.java` + `authentication/entity/User.java` | Three `@Entity` classes map to the same `users` table. Can cause Hibernate boot errors or undefined behavior. | ⚠️ **OPEN** |
| C3 | Payment controller commented out | `paymentintegration/controller/TriggerPaymentController.java` | Entire class body was inside `/* */` block comment. M-Pesa payment endpoints were completely inaccessible. | ✅ **FIXED** (v3.0) — `TriggerPaymentController` is now UNCOMMENTED and fully active. 3 endpoints available. |
| C4 | TriggerPayment table name typo | `paymentintegration/repository/TriggerPaymentRepository.java` | Native query referenced `triger_payments` (single 'g') while entity maps to `trigger_payments`. Would fail at runtime. | ✅ **FIXED** (v3.0) — All 3 native queries now correctly use `trigger_payments` (double 'g'). Verified — zero matches for `triger_payments`. |
| C5 | Production DB password hardcoded | `application-prod.yml` | `password: ibspass` hardcoded instead of using `${DB_PASSWORD}` env var. | ⚠️ **OPEN** |

### F.2 High Severity Issues

| # | Issue | Location | Description | Status |
|---|-------|----------|-------------|--------|
| H1 | BCrypt hash endpoint exposed | `AuthController.java:142` | `GET /api/v1/auth/active?password=` exposes hash generation without authentication. | ⚠️ **OPEN** |
| H2 | Failed login audit logs `success=true` | `AuthController.java:67` | Catch block logs audit with `true` instead of `false`. | ⚠️ **OPEN** |
| H3 | RADIUS uses Cleartext-Password | `RadiusUserService.java` | Passwords were stored in plaintext in `radcheck` table. | ✅ **FIXED** (v3.0) — Both `RadiusUserService` and `HotspotRadiusService` now use `NT-Password` with BouncyCastle MD4 NT-Hash via `RadiusPasswordUtil`. |
| H4 | RADIUS allows any IP | `radius/clients.conf` | Was `0.0.0.0/0` with secret `12345`. | ✅ **FIXED** (v3.0) — Now restricted to `10.8.0.0/16` with secret `IBS_AAA_Secure_Secret_2026!`. |
| H5 | No input sanitization on Mikrotik commands | `MikrotikClient.java` | Raw user-provided data injected into RouterOS commands. | ⚠️ **OPEN** |
| H6 | EncryptionUtil uses plain AES (no IV) | `notification/util/EncryptionUtil.java` | Insecure for production; should use AES/GCM like `AesEncryptionUtil`. | ⚠️ **OPEN** |
| H7 | Sys admin lockout is permanent | `SysAdminAuthService.java` | `ApiUser.locked` set after 5 fails with no unlock mechanism. | ⚠️ **OPEN** |
| H8 | `.env` committed with real credentials | `.env` | Contains actual M-Pesa sandbox keys and encryption secrets. | ⚠️ **OPEN** |

### F.3 Medium Severity Issues

| # | Issue | Location | Description | Status |
|---|-------|----------|-------------|--------|
| M1 | `MikrotikService` is stub | `customer/service/MikrotikService.java` | `disconnectUser()` was empty/no-op. | ✅ **FIXED** (v3.0) — Now fully implemented (166 lines) with `disconnectUser()`, `disconnectPppoeUser()`, `disconnectHotspotUser()`, `assignUserToExpiredPool()`. |
| M2 | `HotspotService` is empty | `networkdevice/service/HotspotService.java` | Empty `@Service` class. | ✅ **FIXED** (v3.0) — Now implements `terminateExpiredSessions()` (114 lines) which queries expiring sessions and calls `terminateSessionOnHardware()` for each. |
| M3 | `DeviceOfflineException` unused | `networkdevice/exception/` | Defined but never thrown. | ⚠️ **OPEN** |
| M4 | `ErrorResponse` and `AppConstants` empty | `common/` | Dead code placeholders. | ⚠️ **OPEN** |
| M5 | `CustomerService.renew()` overwrites instead of extending | `customer/service/CustomerService.java` | Calculates from `now()` instead of current expiry. (Note: `PaymentService.renewOrActivateSubscription()` handles this correctly — calendar-aware extension.) | ⚠️ **OPEN** (partially mitigated) |
| M6 | `PaymentService.handleCallback()` broken lookup | `customer/service/PaymentService.java` | Searched by `mpesaReceipt` which was null at creation time. | ✅ **FIXED** (v3.0) — Now searches by `checkoutRequestId` (set after STK Push). Idempotent. |
| M7 | `PaymentService.activateSubscription()` empty | `customer/service/PaymentService.java` | Empty method with `@Transactional`. | ⚠️ **OPEN** |
| M8 | Two parallel customer systems | `customer/` | `CustomerUser+Subscriber+RadiusUserService` vs `PppoeAccount+PppoeSubscription+RadiusService`. No integration. | ⚠️ **OPEN** |
| M9 | `@Async` on non-public method | `network/monitoring/scheduler/RouterHealthScheduler.java` | `pollSingleRouterAsynchronously()` was protected — Spring proxy-based `@Async` requires public methods. | ✅ **FIXED** (v3.0) — Extracted to `RouterTelemetryWorker` with `@Async("taskExecutor")` on public method. `RouterHealthScheduler` delegates to worker. |
| M10 | Inconsistent API versioning | Multiple | Most use `/api/v1/` but `SystemUserController` uses `/api/system/`. | ⚠️ **OPEN** |
| M11 | `GlobalExceptionHandler` uses string matching | `common/exception/` | Matches error messages like "not found" to determine HTTP status — fragile. | ⚠️ **OPEN** |
| M12 | `DeviceStatusScheduler` uses `System.out.println` | `networkdevice/scheduler/` | All other schedulers use SLF4J. | ⚠️ **OPEN** |
| M13 | CORS allows all origins with credentials | `SecurityConfig.java` | Wildcard `*` with `allowCredentials: true` — security risk. | ⚠️ **OPEN** |
| M14 | No rate limiting on auth endpoints | All auth controllers | Brute-force attacks possible. | ⚠️ **OPEN** |
| M15 | OTP side-channel vulnerability | `OtpService.java`, `SysAdminAuthService.java` | `String.equals()` comparison instead of constant-time. | ✅ **FIXED** (v3.0) — Uses `MessageDigest.isEqual(token.getOtp().getBytes(UTF_8), otp.getBytes(UTF_8))` for constant-time comparison. Also invalidates all previous unused OTPs before issuing new one. |
| M16 | `generateUserId()` collision-prone | `AuthService.java` | Uses `System.currentTimeMillis()` — can collide under concurrent requests. | ⚠️ **OPEN** |
| M17 | DDL-auto conflict in dev | `application-dev.properties` vs `application.properties` | Dev sets `update`, base sets `validate`. | ⚠️ **OPEN** |
| M18 | Hardcoded email in notification | `networkdiscovery/notification/RouterNotificationService.java` | Sends to `ogadamoses59@gmail.com`. | ⚠️ **OPEN** |
| M19 | Hardcoded phone in test SMS | `notification/controller/NotificationProviderController.java` | Hardcoded `+265999475698`. | ✅ **FIXED** (v4.0) — Now accepts `phoneNumber` parameter via `@RequestParam String phoneNumber` |
| M20 | Nginx `server_name` mismatch | `nginx/nginx.conf` | Uses `184.168.21.114` but `.env` uses `102.219.208.161`. | ⚠️ **OPEN** |
| M21 | `ServicePlaneOrchestrator` recursive call risk | `network/infrastructure/service/ServicePlaneOrchestrator.java` | Overload 1 `(Long, String)` looks like it could call itself. | ✅ **FALSE POSITIVE** — Line 31 looks up `NetworkRouter` from repo, then line 42 calls `provisionAaaServicePlane(router, targetLanInterface)` which resolves to Overload 2 `(NetworkRouter, String)`. Java type resolution is unambiguous since `router` is typed `NetworkRouter`. Verified not a bug. |
| M22 | `WireGuardService` requires `wireguard-tools` | `networkdevice/service/WireGuardService.java` | Uses `ProcessBuilder("wg", ...)` which requires `wireguard-tools` to be installed. | ⚠️ **OPEN** — **Mitigated in Docker** (Dockerfile includes `RUN apk add --no-cache wireguard-tools`). Still fails if running locally without `wg` installed. |
| M23 | nginx port mismatch in Docker | `docker-compose.yml` line 100, `nginx/nginx.conf` line 2 | `nginx.conf` listens on port 80 (`listen 80 default_server;`) but `docker-compose.yml` mapped `30:30` (host:30 → container:30). Traffic forwarded to container port 30 hits nothing. | ✅ **FIXED** (v4.0) — docker-compose.yml now uses `"30:80"` (host:30 → container:80) |
| M24 | HotspotRadiusService vs RadiusUserService password inconsistency | `customer/service/`, `customer/service/` | `HotspotRadiusService` may use different password hashing than `RadiusUserService`. | ✅ **FALSE POSITIVE** — Both services now use `NT-Password` via `RadiusPasswordUtil.generateNtHash()` with BouncyCastle MD4. Only behavioral difference: `HotspotRadiusService` uses voucher code as both username and password. Verified consistent. |
| M25 | TriggerPayment table name typo (duplicate of C4) | `paymentintegration/repository/TriggerPaymentRepository.java` | Same as C4 — native queries referenced `triger_payments`. | ✅ **FIXED** (v3.0) — Same fix as C4. All 3 methods use correct `trigger_payments`. Zero matches for `triger_payments` in `src/`. |

### F.4 Low Severity Issues

| # | Issue | Location | Description |
|---|-------|----------|-------------|
| L1 | Deprecated JJWT API | `security/jwt/JwtUtil.java` | Uses `Jwts.parserBuilder()` (0.11.x) — should migrate to 0.12.x. |
| L2 | No refresh token mechanism | Security | Single token with fixed expiration. |
| L3 | No token blacklisting | Security | Logout cannot invalidate tokens. |
| L4 | Single role per JWT | Security | No support for multiple roles/permissions. |
| L5 | `Subscriber.expiryDate` is `LocalDateTime` vs `PppoeSubscription.expiryDate` is `LocalDate` | Customer module | Inconsistent date types. |
| L6 | `Customer` entity appears unused | `customer/entity/Customer.java` | `CustomerService` uses `CustomerUser` instead. |
| L7 | `AuditLog` uses manual getters/setters | `systemsetup/entity/AuditLog.java` | Inconsistent with all other Lombok entities. |
| L8 | `HotspotSession` uses manual getters/setters | `networkdevice/entity/HotspotSession.java` | 134 lines of manual code. |
| L9 | `RestTemplate` + `WebClient` coexist | `config/AppConfig.java` + `MpesaService.java` | Inconsistent HTTP client usage. |
| L10 | No `@Valid` on many controller methods | Multiple | Bean validation annotations exist but `@Valid` is missing. |
| L11 | `VerifyOtpRequest` unused | `authentication/dto/` | No controller or active service uses it. |
| L12 | `PppoeSubscriptionRepository.findByExpiryDateBetweenAndStatus` unused | `customer/repository/` | Defined but never called. |
| L13 | `DeviceMacHistoryRepository.findByMacAddress` unused | `networkdevice/repository/` | Defined but never called. |

### F.5 Bug Status Summary

| Category | v2.0 Count | Fixed (v3.0) | Fixed (v4.0) | False Positive | Remaining Open | New (v3.0) |
|----------|-----------|-------------|--------------|----------------|---------------|-----------|
| Critical | 5 | 3 (C1, C3, C4) | 0 | 0 | 2 (C2, C5) | 0 |
| High | 8 | 2 (H3, H4) | 0 | 0 | 6 | 0 |
| Medium | 20 | 6 (M1, M2, M6, M9, M15, M25) | 2 (M19, M23) | 2 (M21, M24) | 10 | 5 (M21-M25) |
| Low | 13 | 0 | 0 | 0 | 13 | 0 |
| **New bugs (v4.0)** | — | — | — | — | — | **0** |

### F.6 Test Status

| Metric | Value |
|--------|-------|
| Total test files | 1 |
| Test type | Spring context load only |
| Test profile | `test` (H2 in-memory, Flyway disabled) |
| Test result | ❌ FAILS (requires PostgreSQL — H2 config incomplete) |
| Code coverage | ~0% |
| Unit tests | 0 |
| Integration tests | 0 |
| Test framework | JUnit 5 + Spring Boot Test |

---

## Appendix G: Changelog

### G.0 v3.0 Changes (since v2.0, 2026-07-13)

29 commits since d2b5ac6. 53 files changed, +1612 insertions, -487 deletions.

```
acf3dae build(db): expand wireguard tunnel capacity and add payment tracking schema
8b1f68a chore(config): add wireguard tunnel and RADIUS authentication configuration
8ab9f52 refactor(payments): improve callback idempotency and query reliability
e3360f4 feat(payments): add M-Pesa receipt tracking and standardize callback response format
3710689 refactor(client): migrate to managed Mikrotik connections with auto-close
089dc1e feat(query): add method to retrieve enabled network routers
cda7d0e refactor(entity): extend NetworkRouter with VPN and WireGuard configuration
c387ede feat(tunnel): expand IP pool capacity to 65534 addresses with offset-based allocation
dfdcf5d refactor(scheduler): migrate session recovery to managed connection handler
62da4e2 feat(provisioning): implement hotspot session termination and VPN peer provisioning
1d33cda refactor(scheduler): adopt managed connection handler pattern in device health checks
f4375e3 feat(connection): establish managed connection handler for MikroTik API clients
a457129 refactor(monitoring): extract telemetry polling logic into dedicated worker service
52673ac feat(infrastructure): introduce service plane orchestrator for AAA provisioning workflows
675c39a build(infrastructure): add router provisioning data transfer objects
5cda70e feat(vpn): add WireGuard tunnel onboarding for MikroTik routers
a627101 refactor(services): integrate network device management and strengthen credential security
87402e3 feat(subscription): implement early renewal and reactivation logic
011ff41 fix(scheduler): track PPPoE subscription status during disconnect operations
523ccba feat(pppoe): add finder method for checkout request-based payment queries
de61b68 refactor(payment): add checkout request ID to PppoePayment entity
d5fda3c feat(pppoe): support M-Pesa standard callback DTO and response format
375eafe refactor(config): extend payment callback support across API versions and enable method-level security
c891e59 feat(radius): implement NT-Hash generation for RADIUS password authentication
8694178 fix(auth): prevent timing attacks in OTP verification
aee314b chore(radius): configure mikrotik RADIUS client for WireGuard tunnel subnet
4ed0267 build(deps): add BouncyCastle dependency for FreeRADIUS NT-Hash support
0f229c7 chore(docker): configure WireGuard tunnel subnet environment variable
3022af4 docs(config): add WireGuard tunnel base subnet environment variable
```

#### Key Changes Summary

| Category | Change | Impact |
|----------|--------|--------|
| **Mikrotik Client** | Singleton → Managed connections (MikrotikClientManager + MikrotikConnection) | ✅ Fixes C1 thread-safety |
| **Payment System** | TriggerPaymentController uncommented, callback uses CheckoutRequestID | ✅ Fixes C3, M6 |
| **RADIUS Security** | Cleartext-Password → NT-Password (BouncyCastle MD4) | ✅ Fixes H3 |
| **RADIUS Clients** | `0.0.0.0/0` + `12345` → `10.8.0.0/16` + strong secret | ✅ Fixes H4 |
| **OTP Security** | `String.equals()` → `MessageDigest.isEqual()` | ✅ Fixes M15 |
| **Mikrotik Service** | Stub → Full implementation | ✅ Fixes M1 |
| **Hotspot Service** | Empty → `terminateExpiredSessions()` | ✅ Fixes M2 |
| **Scheduled Tasks** | DisconnectScheduler active; @Async extracted to RouterTelemetryWorker | ✅ Fixes M9 |
| **VPN Onboarding** | WireGuard tunnel provisioning with ZTP scripts | New feature |
| **Service Plane** | AAA orchestrator for PPPoE/Hotspot NAS | New feature |
| **Database** | 4 new migrations (V10-V12), tunnel IP pool /16 | Schema upgrade |
| **Configuration** | New WireGuard tunnel-ip, base-subnet, RADIUS NAS secret | Config update |

### G.1 New Features (since 2026-07-02)

| Feature | Description | Commits |
|---------|-------------|---------|
| **Network Infrastructure Module** | Region → Location → Station hierarchy with full CRUD | `3f80135`, `22c27a3`, `2a06a54` |
| **Router Onboarding** | Validate connectivity, onboard with credentials, station assignment | `9fde1bf`, `ff54b43` |
| **VPN Onboarding** | WireGuard tunnel provisioning with ZTP script generation | `5cda70e` |
| **Service Plane Orchestrator** | AAA provisioning (RADIUS + PPPoE/Hotspot NAS) | `52673ac` |
| **Subscriber Provisioning** | Async PPPoE provisioning with capacity-aware router selection | `a26f3c2` |
| **Capacity Management** | Load factor calculation (40% CPU + 60% sessions), health categorization | `a26f3c2` |
| **Router Health Monitoring** | Time-series telemetry snapshots with REST + SSE streaming | `31d3ac7`, `ae49bd7`, `6ad189e` |
| **Router Telemetry Worker** | Dedicated @Async worker for telemetry polling | `a457129` |
| **Database Migrations V10-V12** | Tunnel IP /16 upgrade, payment tracking columns | `acf3dae`, `e3360f4`, `de61b68` |
| **NT-Password RADIUS** | BouncyCastle MD4 NT-Hash for FreeRADIUS | `c891e59`, `4ed0267` |
| **Managed Mikrotik Connections** | Thread-safe AutoCloseable connections | `3710689`, `f4375e3` |
| **Payment System Reactivation** | TriggerPaymentController uncommented, CheckoutRequestID-based | `8ab9f52`, `e3360f4` |

### G.2 Configuration Changes (since v1.1)

| Change | Before (v1.1) | After (v3.0) |
|--------|---------------|--------------|
| Secrets in `application.properties` | Hardcoded values | `${ENV_VAR:changeme}` placeholders |
| Dev DB name | `ibsv1` | `ibsdb` |
| Dev DB credentials | `postgres/pass@word1` | `ibsuser/ibspass` |
| Docker PostgreSQL port | 5432 | 5433:5432 |
| WireGuard server IP (default) | `184.168.21.114` | `184.168.21.114` (unchanged) but `.env` uses `102.219.208.161` |
| WireGuard config path (default) | `C:/dev/mock/wg0.conf` | `/tmp/wg0.conf` |
| WireGuard tunnel subnet | `10.8.0.0/24` | `10.8.0.0/16` (expanded) |
| Nginx listen port | 30 (maps to 80) | 30:30 (⚠️ BROKEN — see M23) |
| JWT expiration (.env) | 60000ms (60s) | 3600000ms (60 min) |
| `.env.example` | Did not exist | 74 lines |
| Flyway migrations | 3 scripts | 13 scripts (V1-V12, with V6.1) |
| RADIUS client | `0.0.0.0/0`, secret `12345` | `10.8.0.0/16`, secret `IBS_AAA_Secure_Secret_2026!` |
| RADIUS passwords | `Cleartext-Password` | `NT-Password` (MD4 NT-Hash) |
| Mikrotik connection | Singleton shared socket | Managed per-request AutoCloseable |
| Method security | Not enabled | `@EnableMethodSecurity` |

### G.3 Git History (29 commits since d2b5ac6)

```
acf3dae build(db): expand wireguard tunnel capacity and add payment tracking schema
8b1f68a chore(config): add wireguard tunnel and RADIUS authentication configuration
8ab9f52 refactor(payments): improve callback idempotency and query reliability
e3360f4 feat(payments): add M-Pesa receipt tracking and standardize callback response format
3710689 refactor(client): migrate to managed Mikrotik connections with auto-close
089dc1e feat(query): add method to retrieve enabled network routers
cda7d0e refactor(entity): extend NetworkRouter with VPN and WireGuard configuration
c387ede feat(tunnel): expand IP pool capacity to 65534 addresses with offset-based allocation
dfdcf5d refactor(scheduler): migrate session recovery to managed connection handler
62da4e2 feat(provisioning): implement hotspot session termination and VPN peer provisioning
1d33cda refactor(scheduler): adopt managed connection handler pattern in device health checks
f4375e3 feat(connection): establish managed connection handler for MikroTik API clients
a457129 refactor(monitoring): extract telemetry polling logic into dedicated worker service
52673ac feat(infrastructure): introduce service plane orchestrator for AAA provisioning workflows
675c39a build(infrastructure): add router provisioning data transfer objects
5cda70e feat(vpn): add WireGuard tunnel onboarding for MikroTik routers
a627101 refactor(services): integrate network device management and strengthen credential security
87402e3 feat(subscription): implement early renewal and reactivation logic
011ff41 fix(scheduler): track PPPoE subscription status during disconnect operations
523ccba feat(pppoe): add finder method for checkout request-based payment queries
de61b68 refactor(payment): add checkout request ID to PppoePayment entity
d5fda3c feat(pppoe): support M-Pesa standard callback DTO and response format
375eafe refactor(config): extend payment callback support across API versions and enable method-level security
c891e59 feat(radius): implement NT-Hash generation for RADIUS password authentication
8694178 fix(auth): prevent timing attacks in OTP verification
aee314b chore(radius): configure mikrotik RADIUS client for WireGuard tunnel subnet
4ed0267 build(deps): add BouncyCastle dependency for FreeRADIUS NT-Hash support
0f229c7 chore(docker): configure WireGuard tunnel subnet environment variable
3022af4 docs(config): add WireGuard tunnel base subnet environment variable
```

### G.4 v4.0 Changes (since v3.0, 2026-07-28)

3 committed changes + multiple uncommitted modifications + 12 new untracked files.

#### Committed Changes (since v3.0)
```
e5794b3 fix(mikrotik): fix MikrotikConnection login handling and error checking
91d845a fix(router): fix RouterOnboardingController path variable annotation
8a75ca2 fix(build): fix pom.xml maven-compiler-plugin annotation processing
```

#### Uncommitted Modifications (Current State)
- `pom.xml`: Added Apache PDFBox 2.0.31 dependency
- `docker-compose.yml`: 
  - Removed `version: '3.8'`
  - Changed `ibs-api` from `network_mode: host` to explicit port mapping `8381:8381`
  - Fixed nginx port mapping from `30:30` to `30:80` (resolves bug M23)
  - Removed unused `networks` section
  - Updated `SPRING_DATASOURCE_URL` default to `jdbc:postgresql://db:5432/ibsdb` for Docker DNS
- `SecurityConfig.java`: Updated security rules
- `NetworkDeviceController.java`: Added `PUT /{id}` endpoint for updating devices
- `NotificationProviderController.java`: 
  - Refactored to use `@RequiredArgsConstructor` (removed `@Autowired`)
  - Fixed test SMS endpoint to accept `phoneNumber` parameter (resolves M19)
- 6 repository interfaces updated with new query methods
- `application-dev.yml` and `application.properties` modified with new config
- `HotspotSession.java`: Modified entity (uncommitted changes)
- `CustomerUserRepository.java`, `PppoePaymentRepository.java`, `SystemUserRepository.java`: New query methods

#### New Untracked Files (v4.0)
**New Flyway Migrations** (resolve existing inconsistencies):
- `V13__update_trigger_payments_to_uuid_id.sql`: Fixes INTEGER IDENTITY inconsistency for `TriggerPayment`
- `V14__update_hotspot_session_payment_id_to_uuid.sql`: Updates payment ID to UUID
- `V15__create_expenses_table.sql`: New finance module table
- `V16__create_statements_table.sql`: New finance module table
- `V2026071701__create_customer_devices.sql`: New customer device sub-module table

**New Modules**:
- `finance/`: Now fully populated with expense and statement sub-modules
- `analytics/`: New module with 7 analytics endpoints
- `customer/device/`: New sub-module for customer device management
- `security/service/`: Now populated with `SecurityUtils.java`
- `security/jwt/UserPrincipal.java`: New UserPrincipal class for Spring Security

**New Features**:
- Customer device management with sync scheduler
- Financial reporting (expenses, statements)
- Analytics module (payment summary, trends, P&L)
- Fixed nginx port mapping (M23 resolved)
- Fixed hardcoded phone number in test SMS (M19 resolved)

#### Key Changes Summary

| Category | Change | Impact |
|----------|--------|--------|
| **Docker Configuration** | Removed `network_mode: host`, added explicit port mapping | ✅ Fixes M23, changes network architecture |
| **TriggerPayment ID** | INTEGER IDENTITY → UUID (V13) | ✅ Fixes ID inconsistency |
| **Test SMS Endpoint** | Hardcoded phone → `phoneNumber` parameter | ✅ Fixes M19 |
| **New Modules** | analytics, finance, customer/device | New features |
| **PDF Generation** | Added Apache PDFBox 2.0.31 | Enables PDF invoices/statements |

Earlier history (v2.0 and before):
```
d2b5ac6 chore: configure test environment with in-memory h2 database
bbb57e5 feat(migrations): add router infrastructure hierarchy schema
e776fd3 chore(dev): update development environment database config
a5719f7 feat(auth): extract JWT roles and establish user authorities
fa531ae feat(persistence): enable router lookup by station index
9fde1bf feat(entities): add authentication to NetworkRouter
dfb46aa fix(hotspot): add error resilience when radacct unavailable
03df395 feat(scheduler): implement async router health polling
6ad189e feat(events): establish event-driven telemetry pipeline
ae49bd7 feat(entities): define router health snapshot model
31d3ac7 feat(monitoring): router health diagnostics REST + SSE
a26f3c2 feat(provisioning): subscriber provisioning with capacity
ff54b43 feat(repository): hierarchical topology queries
3f80135 feat(orm): region-location-station entity hierarchy
2a06a54 feat(dto): network infrastructure request/response models
22c27a3 feat(api): network infrastructure REST endpoints
00cc563 feat(async): enable concurrent task execution
f81a2d4 chore(docker): map PostgreSQL to port 5433
5486935 Merge pull request #1 from nicanornicolas/feature/mywork
aa0f57a added hotspot and pppoe configuration
```

---

## Document Metadata

| Field | Value |
|-------|-------|
| **Project** | IBS-API (Internet Billing System) |
| **Version** | 0.0.1-SNAPSHOT |
| **Group** | com.ikonex |
| **Analysis Date** | 2026-07-28 |
| **Previous Analysis** | 2026-07-13 (v3.0) |
| **Analyst** | Kilo Code Agent |
| **Total Packages** | 18 (13 implemented, 4 empty) |
| **Total Java Files** | ~270 |
| **Total Entities** | 31+ |
| **Total REST Endpoints** | ~125+ |
| **Docker Services** | 5 |
| **Scheduled Tasks** | 12 |
| **Flyway Migrations** | 18 |
| **Integration Points** | 5 (Mikrotik, FreeRADIUS, M-Pesa, Africa's Talking, SMTP) |
| **Critical Bugs** | 2 (C2 open, C5 open) |
| **High Severity Issues** | 6 |
| **Medium Severity Issues** | 10 (M19, M23 fixed — 10 remain open) |
| **Low Severity Issues** | 13 |
| **New Bugs (v4.0)** | 0 |
| **Commits Since d2b5ac6** | 32 |
| **Files Changed (v4.0)** | 53 files, +1612/-487 lines (v3.0 baseline) |
