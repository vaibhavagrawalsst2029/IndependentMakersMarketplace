# Independent Makers Marketplace

Spring Boot **Lab 03** REST API extending Lab 02 for managing **Seller Profiles** and **Product Listings**.

**Repository**: https://github.com/vaibhavagrawalsst2029/IndependentMakersMarketplace (`main`)

## Lab 03 Objective & Features

- Strict Jakarta Bean Validation on create, replace, and patch request DTOs, plus `@Validated` path/query parameters
- Explicit field-presence `PATCH` semantics (`{}` no-op, omitted preserved, explicit `null` rejected with `400`, `[]` clears tags, zero partial writes on failure)
- Database-level pagination (`page=0`, `size=10`, range `1–100`, sorted by `id ASC`) across all five collection routes with accurate `COUNT(DISTINCT ...)` tag search queries
- Specific domain exceptions (`SellerProfileNotFoundException`, `ProductNotFoundException`, `DuplicateSellerProfileEmailException`, `InvalidRequestException`) and centralized `GlobalExceptionHandler` returning safe `ErrorResponse` JSON
- Case-insensitive unique seller email enforcement at both service and PostgreSQL constraint levels (`uk_seller_profiles_email`)

## Technology Stack

- **Java**: 17
- **Framework**: Spring Boot `4.2.0`
- **Web**: Spring Web MVC (`spring-boot-starter-webmvc`)
- **Persistence**: Spring Data JPA / Hibernate (`spring-boot-starter-data-jpa`, Hibernate `7.4.15.Final`)
- **Validation**: Jakarta Bean Validation / Hibernate Validator (`spring-boot-starter-validation`)
- **Database**: PostgreSQL (`org.postgresql:postgresql`)
- **Automated Testing**: JUnit Jupiter 6, Mockito, Spring MockMvc, H2 (test scope only, PostgreSQL compatibility mode)
- **Build Tool**: Maven (`mvnw` / `mvnw.cmd`)

## Project Structure

```text
IndependentMakersMarketplace/
├── .env.example
├── pom.xml
├── postman/
│   └── IndependentMakersMarketplace.postman_collection.json
└── src/
    ├── main/
    │   ├── java/edu/sst/independentmakersmarketplace/
    │   │   ├── IndependentMakersMarketplaceApplication.java
    │   │   ├── controller/
    │   │   │   ├── SellerProfileController.java
    │   │   │   └── ProductController.java
    │   │   ├── dto/
    │   │   │   ├── ErrorResponse.java
    │   │   │   ├── SellerProfileCreateRequest.java
    │   │   │   ├── SellerProfileReplaceRequest.java
    │   │   │   ├── SellerProfilePatchRequest.java
    │   │   │   ├── SellerProfileResponse.java
    │   │   │   ├── SellerProfilePageResponse.java
    │   │   │   ├── ProductCreateRequest.java
    │   │   │   ├── ProductReplaceRequest.java
    │   │   │   ├── ProductPatchRequest.java
    │   │   │   ├── ProductResponse.java
    │   │   │   └── ProductPageResponse.java
    │   │   ├── entity/
    │   │   │   ├── SellerProfile.java
    │   │   │   └── Product.java
    │   │   ├── exception/
    │   │   │   ├── SellerProfileNotFoundException.java
    │   │   │   ├── ProductNotFoundException.java
    │   │   │   ├── DuplicateSellerProfileEmailException.java
    │   │   │   ├── InvalidRequestException.java
    │   │   │   └── GlobalExceptionHandler.java
    │   │   ├── repository/
    │   │   │   ├── SellerProfileRepository.java
    │   │   │   └── ProductRepository.java
    │   │   └── service/
    │   │       ├── SellerProfileService.java
    │   │       └── ProductService.java
    │   └── resources/
    │       └── application.properties
    └── test/
        ├── java/edu/sst/independentmakersmarketplace/
        │   ├── IndependentMakersMarketplaceApplicationTests.java
        │   ├── MarketplaceIntegrationTests.java
        │   ├── exception/
        │   │   └── GlobalExceptionHandlerCatchAllTest.java
        │   ├── repository/
        │   │   └── MarketplaceRepositoryTests.java
        │   └── service/
        │       ├── ProductServiceTest.java
        │       └── SellerProfileServiceTest.java
        └── resources/
            └── application-test.properties
```

## Prerequisites

- **JDK 17** installed and on `PATH`
- **Maven** (or use the included Maven wrapper `mvnw` / `mvnw.cmd`)
- **PostgreSQL** (required only for running the application against a live database; automated tests run on H2)

## PostgreSQL Setup

Create the database:

```sql
CREATE DATABASE independent_makers_marketplace;
```

Hibernate uses `spring.jpa.hibernate.ddl-auto=update`, automatically maintaining tables (`seller_profiles`, `seller_profile_tags`, `products`, `product_tags`), the email unique constraint (`uk_seller_profiles_email`), and foreign keys.

## Environment-Variable Configuration

See [`.env.example`](.env.example). Real credentials are never committed (`.env` and `.env.local` are in `.gitignore`).

```properties
DB_URL=jdbc:postgresql://localhost:5432/independent_makers_marketplace
DB_USERNAME=postgres
DB_PASSWORD=change_me
```

Windows PowerShell:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/independent_makers_marketplace"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_actual_password"
```

macOS / Linux:

```bash
export DB_URL="jdbc:postgresql://localhost:5432/independent_makers_marketplace"
export DB_USERNAME="postgres"
export DB_PASSWORD="your_actual_password"
```

## Running the Application

```powershell
# Windows
.\mvnw.cmd spring-boot:run
```

```bash
# macOS / Linux
./mvnw spring-boot:run
```

The API listens on `http://localhost:8080`.

## Running Tests (No PostgreSQL Required)

Automated tests activate the `test` profile (`src/test/resources/application-test.properties`), which uses an in-memory H2 database in PostgreSQL compatibility mode:

```powershell
# Windows
.\mvnw.cmd clean test
.\mvnw.cmd clean package
```

```bash
# macOS / Linux
./mvnw clean test
./mvnw clean package
```

## API Endpoints

### Seller Profiles (`/api/profiles`)

| Method | Endpoint | Response | Description |
|--------|----------|----------|-------------|
| `POST` | `/api/profiles` | `201 Created` (`SellerProfileResponse` + `Location`) | Create seller profile |
| `GET` | `/api/profiles?page=0&size=10` | `200 OK` (`SellerProfilePageResponse`) | Paginated list sorted by `id` ascending |
| `GET` | `/api/profiles/{id}` | `200 OK` (`SellerProfileResponse`) | Retrieve seller by positive ID |
| `PUT` | `/api/profiles/{id}` | `200 OK` (`SellerProfileResponse`) | Replace all editable fields |
| `PATCH` | `/api/profiles/{id}` | `200 OK` (`SellerProfileResponse`) | Partial update with field-presence checks |
| `GET` | `/api/profiles/search?tag={tag}&page=0&size=10` | `200 OK` (`SellerProfilePageResponse`) | Case-insensitive exact tag search (distinct) |

### Product Listings (`/api/listings`)

| Method | Endpoint | Response | Description |
|--------|----------|----------|-------------|
| `POST` | `/api/listings` | `201 Created` (`ProductResponse` + `Location`) | Create product under existing owner |
| `GET` | `/api/listings?page=0&size=10` | `200 OK` (`ProductPageResponse`) | Paginated list sorted by `id` ascending |
| `GET` | `/api/listings/{id}` | `200 OK` (`ProductResponse`) | Retrieve product by positive ID |
| `PUT` | `/api/listings/{id}` | `200 OK` (`ProductResponse`) | Replace all editable fields including owner |
| `PATCH` | `/api/listings/{id}` | `200 OK` (`ProductResponse`) | Partial update with field-presence checks |
| `GET` | `/api/listings/search?tag={tag}&page=0&size=10` | `200 OK` (`ProductPageResponse`) | Case-insensitive exact tag search (distinct) |
| `GET` | `/api/listings/by-owner/{ownerId}?page=0&size=10` | `200 OK` (`ProductPageResponse`) | Paginated products for an existing owner (`404` if owner missing) |

## Pagination Parameters & Response Format

All five collection endpoints execute pagination directly in the database using Spring Data `Pageable` sorted by `id ASC`, with explicit `COUNT(DISTINCT ...)` queries on tag searches.

| Parameter | Default | Constraints |
|-----------|---------|-------------|
| `page` | `0` | Integer `>= 0` |
| `size` | `10` | Integer `1` to `100` |

Example paginated response:

```json
{
  "content": [
    {
      "id": 1,
      "shopName": "Clay Studio",
      "email": "clay@example.test",
      "description": "Makes ceramic kitchenware",
      "tags": ["ceramics"]
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

Empty datasets return `content: []`, `totalElements: 0`, `totalPages: 0`, `first: true`, `last: true`. Out-of-range pages return `200 OK` with `content: []` and accurate totals.

## Validation Rules

| Field | Constraints |
|-------|-------------|
| `shopName` / `name` | Required on POST/PUT; trimmed; non-blank; 2–100 characters |
| `email` | Required on seller POST/PUT; valid email; trimmed & lowercased; max 254 chars; unique (`uk_seller_profiles_email`) |
| `description` | Required on POST/PUT; trimmed; non-blank; 5–1000 characters |
| `tags` | Required array on POST/PUT; 0–10 tags (empty `[]` is valid); each tag trimmed, non-blank, 1–40 chars; deduplicated case-insensitively |
| `ownerId` | Required on product POST/PUT; positive integer; must reference an existing `SellerProfile` |
| Path `{id}` / `{ownerId}` | Positive integer (`<= 0` returns `400`, non-numeric returns `400`, positive missing returns `404`) |
| Search `tag` | Mandatory; after trimming, non-blank and 1–40 characters |

## PATCH Semantics

`SellerProfilePatchRequest` and `ProductPatchRequest` track explicit property presence via setter flags (`*Present`):

- **Omitted fields**: kept unchanged.
- **Explicit `null`** (for `shopName`, `email`, `description`, `tags`, `name`, or `ownerId`): rejected with `400 Bad Request`.
- **Empty `tags` array (`[]`)**: valid and clears all tags.
- **Empty object (`{}`)**: valid no-op returning the unchanged resource (`200 OK`).
- **Validation before mutation**: explicit-null checks, duplicate-email checks, and owner lookups run before modifying the entity so failed requests never partially persist changes.

## Error Response Structure & HTTP Status Codes

`GlobalExceptionHandler` (`@RestControllerAdvice`) returns a consistent `ErrorResponse`:

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles",
  "errors": {
    "email": "must be a valid email address"
  }
}
```

| Situation | HTTP Status |
|-----------|-------------|
| Successful create (`POST`) | `201 Created` |
| Successful read/update (`GET`, `PUT`, `PATCH`) | `200 OK` |
| Validation error, explicit `null` in PATCH, invalid ID/page/size/tag, malformed JSON, wrong types, missing params | `400 Bad Request` |
| Missing `SellerProfile` or `Product` (including missing owner on product write or `by-owner`) | `404 Not Found` |
| Unsupported HTTP method | `405 Method Not Allowed` |
| Duplicate seller email (exact, case-insensitive, or DB `23505` constraint) | `409 Conflict` |
| Unsupported `Content-Type` | `415 Unsupported Media Type` |
| Unexpected internal error (`message`: `"Internal server error"`, `errors`: `{}`) | `500 Internal Server Error` |

## Postman Collection

Import [`postman/IndependentMakersMarketplace.postman_collection.json`](postman/IndependentMakersMarketplace.postman_collection.json) into Postman. It uses `{{baseUrl}}`, captures `sellerId` and `productId` from the sample workflow create responses, includes `pm.test` assertions on executable requests, and organizes 55 requests into 12 folders covering CRUD, pagination, validation, owner lookups, PATCH semantics, duplicate emails, missing resources, malformed requests, and saved `ErrorResponse` examples.

## Verification Status

- Automated test suite runs against an in-memory **H2** database configured in `MODE=PostgreSQL` (`test` profile) — no PostgreSQL credentials are required to run `.\mvnw.cmd clean test` or `.\mvnw.cmd clean package`.
- Live **PostgreSQL** runtime verification requires setting `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` locally; it was not executed in this automated environment because those variables were unset.
- **Newman** is not installed in this environment, so the Postman collection was validated as Postman v2.1 JSON rather than executed via CLI.
