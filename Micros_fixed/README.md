# 🌿 GreenCity – Urban Sustainability & Smart Resource Management System

A **Spring Boot Microservices** architecture for managing urban sustainability, citizen reports, compliance auditing, project tracking, and notifications — all secured with **JWT-based Authentication**.

---

## 📐 Architecture Overview

```
                          ┌─────────────────────────────────────────────────────┐
                          │            CLIENT (Postman / Frontend)               │
                          └──────────────────────┬──────────────────────────────┘
                                                 │ HTTP Requests
                                                 ▼
                          ┌─────────────────────────────────────────────────────┐
                          │             API Gateway  (Port: 8082)               │
                          │       Routes + JWT Filter (Spring Cloud Gateway)    │
                          └────┬──────────┬─────────┬────────┬────────┬─────────┘
                               │          │         │        │        │
              ┌────────────────┘  ┌───────┘  ┌─────┘  ┌─────┘  ┌────┘
              ▼                   ▼           ▼         ▼        ▼
      ┌──────────────┐  ┌──────────────┐  ┌───────────────┐  ┌──────────────┐  ┌────────────────┐
      │  Auth Service│  │ User Service │  │Project Service│  │Citizen Svc   │  │Compliance Svc  │
      │  Port: 8083  │  │  Port: 8081  │  │  Port: 8089   │  │Port: 8190    │  │Port: 8085      │
      └──────┬───────┘  └──────┬───────┘  └───────┬───────┘  └──────┬───────┘  └───────┬────────┘
             │                 │                   │                 │                  │
             └─────────────────┴───────────────────┴─────────────────┴──────────────────┘
                                                   │
                          ┌────────────────────────┴───────────────────────────┐
                          │        Notification Service  (Port: 9191)          │
                          │    Report Service  (Port: 8090)                    │
                          │    Service Registry / Eureka  (Port: 8761)         │
                          └────────────────────────────────────────────────────┘
```

---

## 📦 All Microservices — Summary

| Service | Port | Database | Description |
|---|---|---|---|
| **service-registry** | 8761 | — | Eureka Service Discovery |
| **api-gateway** | 8082 | — | Single entry point, JWT routing |
| **authentication-service** | 8083 | `authservice` (MySQL) | Login, Register, JWT generation |
| **user-service** | 8081 | `userservice` (MySQL) | User CRUD + Audit Logs |
| **ProjectService** | 8089 | `projectservice` (MySQL) | Projects, Resources, Milestones, Impacts |
| **citizenservice** | 8190 | `citizenservice` (MySQL) | Citizen Reports + Feedback |
| **complianceservice** | 8085 | `compliancedb` (MySQL) | Compliance Records + Audits |
| **microservice-notify** | 9191 | `notificationservice` (MySQL) | Notifications |
| **report-service** | 8090 | — | Aggregated Reports (Feign) |

---

## 🗂️ Complete Folder Structure

```
GreenCityMicroservice/
├── service-registry/              ← Eureka Server
├── api-gateway/                   ← Spring Cloud Gateway
├── authentication-service/        ← JWT Auth (Login/Register)
├── user-service/                  ← User Management
├── ProjectService/                ← Projects, Resources
├── citizenservice/                ← Citizen Reports, Feedback
├── complianceservice/             ← Compliance, Audit
├── microservice-notify/           ← Notifications
├── report-service/                ← Aggregated Reports
├── config-server/                 ← Centralized Config
└── Frontent/                      ← Angular Frontend
```

Each service follows the same internal structure:
```
<service>/src/main/java/com/cognizant/...
├── config/          SecurityConfig, ModelMapperConfig, FeignClientInterceptor
├── controller/      REST Controllers
├── dto/             Request/Response DTOs
├── entity/          JPA Entities
├── exception/       Custom Exceptions + GlobalExceptionHandler
├── feignclient/     Feign Clients for inter-service calls
├── filter/          JwtFilter (OncePerRequestFilter)
├── repository/      Spring Data JPA Repositories
├── service/         Business Logic
└── util/            JwtUtil
```

---

## 🔐 Authentication & Authorization — JWT Flow

### How It Works

```
  1. REGISTER  →  POST /api/auth/register
                  Auth-Service → delegates to User-Service → saves user with hashed password
                  Returns: UserDTO (no token)

  2. LOGIN     →  POST /api/auth/login
                  Auth-Service authenticates credentials via AuthenticationManager
                  Generates JWT token with { sub: email, role: ROLE_XXX }
                  Returns: { "accessToken": "eyJhbGci..." }

  3. API CALL  →  ANY protected endpoint
                  Client sends: Authorization: Bearer <token>
                  JwtFilter (in each service) validates token, extracts email + role
                  Sets SecurityContext → request proceeds
```

### JWT Token Details

| Property | Value |
|---|---|
| **Algorithm** | HMAC-SHA (jjwt) |
| **Secret** | `ThisIsAVeryLongSecretKeyThatIsAtLeast32CharactersLongToSatisfyJJWTRequirements` |
| **Expiry** | 60 minutes |
| **Claims** | `sub` (email), `role` (e.g., `ROLE_ADMIN`), `iat`, `exp` |

### User Roles

| Role | Description |
|---|---|
| `ROLE_ADMIN` | Full access |
| `ROLE_PLANNER` | Manage projects & resources |
| `ROLE_CITIZEN` | Submit reports & feedback |
| `ROLE_COMPLIANCE` | Manage compliance records |
| `ROLE_AUDITOR` | Manage audits |

### Security Config per Service

- **Auth-Service** → All `/api/auth/**` are **public** (no JWT needed)
- **User-Service** → `/api/users/register`, `/api/users/username/**`, `/api/users/getid/**` are public. All others require JWT.
- **Project/Citizen/Compliance Services** → All endpoints require a valid JWT.

---

## ⚙️ Prerequisites

- Java 17+
- Maven 3.8+
- MySQL 8.x running on `localhost:3306`
- Postman (for API testing)

### MySQL Databases to Create

```sql
CREATE DATABASE authservice;
CREATE DATABASE userservice;
CREATE DATABASE projectservice;
CREATE DATABASE citizenservice;
CREATE DATABASE compliancedb;
CREATE DATABASE notificationservice;
```

> **Note:** All services use `username=root`, `password=Aman@123`. Change as needed in `application.properties`.

---

## 🚀 Startup Order (IMPORTANT)

Start services **in this exact order**:

```
1. service-registry        (Port 8761) — Eureka must start first
2. config-server           (Port 8888) — optional, for centralized config
3. authentication-service  (Port 8083)
4. user-service            (Port 8081)
5. ProjectService          (Port 8089)
6. citizenservice          (Port 8190)
7. complianceservice       (Port 8085)
8. microservice-notify     (Port 9191)
9. report-service          (Port 8090)
10. api-gateway            (Port 8082) — start last
```

### How to Run Each Service

```bash
cd <service-folder>
./mvnw spring-boot:run
```

Or in IntelliJ/Eclipse: run the `*Application.java` main class.

---

## 🔗 API Gateway Routes

All requests go through **`http://localhost:8082`**.

| Route Prefix | Forwarded To |
|---|---|
| `/api/auth/**` | `http://localhost:8083` (Auth Service) |
| `/api/users/**` | `http://localhost:8081` (User Service) |
| `/api/projects/**`, `/api/resources/**` | `http://localhost:8089` (Project Service) |
| `/api/citizen/**`, `/api/feedback/**` | `http://localhost:8190` (Citizen Service) |
| `/api/audit/**`, `/api/compliance/**` | `http://localhost:8085` (Compliance Service) |
| `/api/notifications/**` | `http://localhost:9191` (Notification Service) |

---

## 🧪 Postman — Step-by-Step Guide

### STEP 1: Register a User

**POST** `http://localhost:8082/api/auth/register`

Headers:
```
Content-Type: application/json
```
Body (raw JSON):
```json
{
  "name": "Aman Kumar",
  "email": "aman@greencity.com",
  "password": "Admin@123",
  "phone": "9876543210"
}
```
Expected Response:
```json
{
  "userId": 1,
  "name": "Aman Kumar",
  "email": "aman@greencity.com",
  "role": "ROLE_CITIZEN"
}
```

---

### STEP 2: Login & Get JWT Token

**POST** `http://localhost:8082/api/auth/login`

Headers:
```
Content-Type: application/json
```
Body:
```json
{
  "email": "aman@greencity.com",
  "password": "Admin@123"
}
```
Expected Response:
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9.eyJyb2xlIjoiUk9MRV9DSVRJWkVOIiwic3ViIjoiYW1hbkBncmVlbmNpdHkuY29tIiwiaWF0IjoxNzE2MDAwMDAwLCJleHAiOjE3MTYwMDM2MDB9.XXXXX"
}
```

> 📌 **Copy this `accessToken`** — you will use it in the Authorization header for all subsequent requests.

---

### STEP 3: Use JWT Token in Postman

For **every protected request**, add this header:

```
Key:   Authorization
Value: Bearer eyJhbGciOiJIUzI1NiJ9...  (paste your full token)
```

In Postman, go to the **Authorization** tab → Type: **Bearer Token** → paste the token.

---

## 📋 All API Endpoints

### 🔑 Authentication Service (via Gateway: 8082)

| Method | Endpoint | Auth Required | Description |
|---|---|---|---|
| POST | `/api/auth/register` | ❌ No | Register a new user |
| POST | `/api/auth/login` | ❌ No | Login and get JWT |

---

### 👤 User Service (via Gateway: 8082)

| Method | Endpoint | Auth Required | Description |
|---|---|---|---|
| GET | `/api/users` | ✅ JWT | List all users |
| GET | `/api/users/{id}` | ✅ JWT | Get user by ID |
| PUT | `/api/users/{id}` | ✅ JWT | Update user |
| DELETE | `/api/users/{id}` | ✅ JWT | Delete user |
| GET | `/api/users/username/{username}` | ❌ No | Get user by username (internal) |
| GET | `/api/users/getid/{email}` | ❌ No | Get user by email (internal) |

**Sample: Get All Users**

```
GET http://localhost:8082/api/users
Authorization: Bearer <your_token>
```

**Sample: Update User**

```
PUT http://localhost:8082/api/users/1
Authorization: Bearer <your_token>
Content-Type: application/json

{
  "name": "Aman Updated",
  "phone": "9999988888",
  "role": "ROLE_ADMIN",
  "status": "ACTIVE"
}
```

---

### 🏗️ Project Service (via Gateway: 8082)

#### Projects

| Method | Endpoint | Auth Required | Description |
|---|---|---|---|
| GET | `/api/projects` | ✅ JWT | List all projects |
| GET | `/api/projects/{id}` | ✅ JWT | Get project by ID |
| POST | `/api/projects` | ✅ JWT | Create project |
| PUT | `/api/projects/{id}` | ✅ JWT | Update project |
| DELETE | `/api/projects/{id}` | ✅ JWT | Delete project |
| GET | `/api/projects/{id}/milestones` | ✅ JWT | List milestones for project |
| POST | `/api/projects/milestones` | ✅ JWT | Create milestone |
| GET | `/api/projects/{id}/impacts` | ✅ JWT | List impacts for project |
| POST | `/api/projects/impacts` | ✅ JWT | Create impact |

**Sample: Create Project**
```
POST http://localhost:8082/api/projects
Authorization: Bearer <your_token>
Content-Type: application/json

{
  "name": "Solar Panel Installation",
  "description": "Install solar panels across district",
  "status": "PLANNED",
  "startDate": "2026-06-01",
  "endDate": "2026-12-31",
  "managerId": 1
}
```

#### Resources

| Method | Endpoint | Auth Required | Description |
|---|---|---|---|
| GET | `/api/resources` | ✅ JWT | List all resources |
| GET | `/api/resources?projectId={id}` | ✅ JWT | List resources by project |
| GET | `/api/resources/{id}` | ✅ JWT | Get resource by ID |
| POST | `/api/resources` | ✅ JWT | Create resource |
| PUT | `/api/resources/{id}` | ✅ JWT | Update resource |
| DELETE | `/api/resources/{id}` | ✅ JWT | Delete resource |
| GET | `/api/resources/{id}/usages` | ✅ JWT | List usages for resource |
| POST | `/api/resources/{id}/usages` | ✅ JWT | Create resource usage |
| GET | `/api/resources/usages/{usageId}` | ✅ JWT | Get specific usage |
| PUT | `/api/resources/usages/{usageId}` | ✅ JWT | Update usage |
| DELETE | `/api/resources/usages/{usageId}` | ✅ JWT | Delete usage |

---

### 🏙️ Citizen Service (via Gateway: 8082)

#### Citizen Reports

| Method | Endpoint | Auth Required | Description |
|---|---|---|---|
| GET | `/api/citizen` | ✅ JWT | List current user's reports |
| GET | `/api/citizen/all` | ✅ JWT | List all citizen reports |
| GET | `/api/citizen/{id}` | ✅ JWT | Get specific report |
| POST | `/api/citizen` | ✅ JWT | Submit new report |
| PUT | `/api/citizen/{id}` | ✅ JWT | Update report |
| DELETE | `/api/citizen/{id}` | ✅ JWT | Delete report |

**Sample: Submit Citizen Report**
```
POST http://localhost:8082/api/citizen
Authorization: Bearer <your_token>
Content-Type: application/json

{
  "title": "Broken Street Light",
  "description": "Street light on MG Road not working since 3 days",
  "location": "MG Road, Block 5",
  "category": "INFRASTRUCTURE"
}
```

#### Feedback

| Method | Endpoint | Auth Required | Description |
|---|---|---|---|
| GET | `/api/feedback` | ✅ JWT | List current user's feedback |
| GET | `/api/feedback/all` | ✅ JWT | List all feedback |
| GET | `/api/feedback/{id}` | ✅ JWT | Get specific feedback |
| POST | `/api/feedback` | ✅ JWT | Submit feedback |
| PUT | `/api/feedback/{id}` | ✅ JWT | Update feedback |
| DELETE | `/api/feedback/{id}` | ✅ JWT | Delete feedback |

**Sample: Submit Feedback**
```
POST http://localhost:8082/api/feedback
Authorization: Bearer <your_token>
Content-Type: application/json

{
  "projectId": 1,
  "rating": 4,
  "comments": "Good progress on the solar project"
}
```

---

### ✅ Compliance Service (via Gateway: 8082)

#### Compliance Records

| Method | Endpoint | Auth Required | Description |
|---|---|---|---|
| GET | `/api/compliance` | ✅ JWT | List all compliance records |
| GET | `/api/compliance/mine` | ✅ JWT | List own compliance records |
| GET | `/api/compliance/{id}` | ✅ JWT | Get compliance record |
| POST | `/api/compliance` | ✅ JWT | Create compliance record |
| PUT | `/api/compliance/{id}` | ✅ JWT | Update compliance record |
| DELETE | `/api/compliance/{id}` | ✅ JWT | Delete compliance record |

#### Audits (nested under Compliance)

| Method | Endpoint | Auth Required | Description |
|---|---|---|---|
| GET | `/api/audit/{complianceId}` | ✅ JWT | List audits for compliance |
| GET | `/api/audit/{complianceId}/{auditId}` | ✅ JWT | Get specific audit |
| POST | `/api/audit/{complianceId}` | ✅ JWT | Create audit |
| PUT | `/api/audit/{complianceId}/{auditId}` | ✅ JWT | Update audit |
| DELETE | `/api/audit/{complianceId}/{auditId}` | ✅ JWT | Delete audit |

**Sample: Create Compliance Record**
```
POST http://localhost:8082/api/compliance
Authorization: Bearer <your_token>
Content-Type: application/json

{
  "projectId": 1,
  "status": "COMPLIANT",
  "description": "Environmental check passed",
  "checkedBy": 2
}
```

**Sample: Create Audit for Compliance**
```
POST http://localhost:8082/api/audit/1
Authorization: Bearer <your_token>
Content-Type: application/json

{
  "auditType": "ENVIRONMENTAL",
  "remarks": "All standards met",
  "auditorId": 3
}
```

---

### 🔔 Notification Service (via Gateway: 8082)

| Method | Endpoint | Auth Required | Description |
|---|---|---|---|
| GET | `/api/notifications` | ✅ JWT | List notifications |
| POST | `/api/notifications` | ✅ JWT | Create notification |

---

## 🔄 Inter-Service Communication (Feign Clients)

Services communicate internally using **OpenFeign**:

| Caller | Calls | Purpose |
|---|---|---|
| `authentication-service` | `user-service` | Validate user credentials & register |
| `ProjectService` | `user-service` | Validate manager/user info |
| `ProjectService` | `microservice-notify` | Send notifications on project events |
| `citizenservice` | `user-service` | Validate citizen identity |
| `citizenservice` | `microservice-notify` | Send notifications for reports |
| `complianceservice` | `user-service` | Validate user info |
| `complianceservice` | `ProjectService` | Validate project/resource |
| `complianceservice` | `microservice-notify` | Send compliance alerts |
| `report-service` | `citizenservice`, `complianceservice`, `ProjectService` | Aggregate data for reports |

---

## 🌊 End-to-End Request Flow

```
User → POST /api/auth/register → API Gateway (8082)
     → Routes to Auth Service (8083)
     → Auth Service calls User Service via Feign: POST /api/users/register
     → User Service saves user with BCrypt-hashed password in MySQL
     → Returns UserDTO to client

User → POST /api/auth/login → API Gateway (8082)
     → Routes to Auth Service (8083)
     → AuthenticationManager.authenticate() → loads user from User Service
     → Validates BCrypt password → generates JWT with role claim
     → Returns { "accessToken": "eyJ..." }

User → GET /api/projects (with Bearer token) → API Gateway (8082)
     → Routes to Project Service (8089)
     → JwtFilter intercepts → validates token → extracts email + role
     → SecurityContext set → Controller executes → Returns project list
```

---

## 🗃️ Database Schema (Key Tables)

### userservice.users
| Column | Type | Notes |
|---|---|---|
| user_id | INT (PK) | Auto increment |
| name | VARCHAR | Not null |
| email | VARCHAR | Unique, not null |
| password_hash | VARCHAR | BCrypt hashed |
| role | VARCHAR | e.g., ROLE_ADMIN |
| phone | VARCHAR | |
| status | VARCHAR | ACTIVE/INACTIVE |

### projectservice.projects
| Column | Type | Notes |
|---|---|---|
| id | BIGINT (PK) | |
| name | VARCHAR | |
| description | TEXT | |
| status | ENUM | PLANNED/ACTIVE/COMPLETED |
| start_date | DATE | |
| end_date | DATE | |

---

## 🛠️ Postman Collection Setup

1. Create a **Collection** named `GreenCity`
2. Create a **Collection Variable**: `baseUrl = http://localhost:8082`
3. Create a **Collection Variable**: `token = ` (leave empty)
4. On the **Login** request → Tests tab, add:
   ```javascript
   var jsonData = pm.response.json();
   pm.collectionVariables.set("token", jsonData.accessToken);
   ```
5. For all protected requests, set Authorization → Bearer Token → `{{token}}`

---

## ❗ Common Errors

| Error | Reason | Fix |
|---|---|---|
| `401 Unauthorized` | No/invalid JWT token | Login first, add `Authorization: Bearer <token>` |
| `403 Forbidden` | Insufficient role | Use an account with the required role |
| `Connection Refused` | Service not running | Start the service on the correct port |
| `Could not extract ResultSet` | DB not created | Create the MySQL database |
| `JWT expired` | Token is older than 60 min | Login again to get a fresh token |

---

## 🏷️ Tech Stack

| Technology | Usage |
|---|---|
| Java 17 | Core language |
| Spring Boot 3.x | Microservice framework |
| Spring Security | Auth + JWT filter chain |
| Spring Cloud Gateway | API Gateway & routing |
| Spring Cloud Eureka | Service discovery |
| OpenFeign | Inter-service HTTP calls |
| jjwt (io.jsonwebtoken) | JWT generation & validation |
| Spring Data JPA | ORM / DB access |
| MySQL 8 | Relational database |
| Lombok | Boilerplate reduction |
| ModelMapper | DTO ↔ Entity mapping |
| BCryptPasswordEncoder | Password hashing |

---

*GreenCity Microservices — Built by Cognizant Team | Spring Boot 3 + JWT + Eureka + Spring Cloud Gateway*
