# Independent Makers Marketplace

Spring Boot Lab 02 REST API for managing **Seller Profiles** and **Product Listings** in an independent makers marketplace, backed by Spring Data JPA and PostgreSQL.

## Technology Stack

- **Java**: 17
- **Framework**: Spring Boot `4.2.0`
- **Web**: Spring Web MVC (`spring-boot-starter-webmvc`)
- **Persistence**: Spring Data JPA / Hibernate (`spring-boot-starter-data-jpa`, Hibernate `7.4.15.Final`)
- **Validation**: Jakarta Bean Validation / Hibernate Validator (`spring-boot-starter-validation`)
- **Database**: PostgreSQL (`org.postgresql:postgresql`)
- **Testing**: JUnit Jupiter 6, Mockito, Spring MockMvc, H2 (test scope only, PostgreSQL compatibility mode)
- **Build Tool**: Maven (via included `mvnw` / `mvnw.cmd`)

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
    │   │   │   ├── SellerProfileCreateRequest.java
    │   │   │   ├── SellerProfileReplaceRequest.java
    │   │   │   ├── SellerProfilePatchRequest.java
    │   │   │   ├── SellerProfileResponse.java
    │   │   │   ├── ProductCreateRequest.java
    │   │   │   ├── ProductReplaceRequest.java
    │   │   │   ├── ProductPatchRequest.java
    │   │   │   └── ProductResponse.java
    │   │   ├── entity/
    │   │   │   ├── SellerProfile.java
    │   │   │   └── Product.java
    │   │   ├── exception/
    │   │   │   ├── ResourceNotFoundException.java
    │   │   │   └── DuplicateEmailException.java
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
        │   ├── repository/
        │   │   └── MarketplaceRepositoryTests.java
        │   └── service/
        │       └── SellerProfileServiceTest.java
        └── resources/
            └── application-test.properties
```

## Prerequisites

- **JDK 17** installed and available on `PATH`
- **PostgreSQL** running locally or remotely (for running the application)
- Internet access on first build if Maven dependencies are not cached locally

## PostgreSQL Setup

Create a database for the application using `psql` or pgAdmin:

```sql
CREATE DATABASE independent_makers_marketplace;
```

Hibernate is configured with `spring.jpa.hibernate.ddl-auto=update`, so the required tables (`seller_profiles`, `seller_profile_tags`, `products`, and `product_tags`), unique constraint (`uk_seller_profiles_email`), and foreign keys (`fk_products_owner`, `fk_seller_profile_tags_profile`, `fk_product_tags_product`) are created automatically on startup and records persist across restarts.

## Environment-Variable Configuration

Database credentials are never hardcoded. See [`.env.example`](.env.example):

```properties
DB_URL=jdbc:postgresql://localhost:5432/independent_makers_marketplace
DB_USERNAME=postgres
DB_PASSWORD=change_me
```

### Windows PowerShell

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/independent_makers_marketplace"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_actual_password"
```

### macOS / Linux

```bash
export DB_URL="jdbc:postgresql://localhost:5432/independent_makers_marketplace"
export DB_USERNAME="postgres"
export DB_PASSWORD="your_actual_password"
```

Do not commit `.env` files containing real credentials (`.env` and `.env.local` are listed in `.gitignore`).

## Running the Application

After setting `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`:

```powershell
# Windows
.\mvnw.cmd spring-boot:run
```

```bash
# macOS / Linux
./mvnw spring-boot:run
```

The server starts on `http://localhost:8080` by default.

## API Endpoints

### Seller Profiles (`/api/profiles`)

| Method | Endpoint | Controller Method | Description |
|--------|----------|-------------------|-------------|
| `POST` | `/api/profiles` | `create` | Create a new seller profile (`201 Created` + `Location` header) |
| `GET` | `/api/profiles` | `findAll` | List all seller profiles (`200 OK`) |
| `GET` | `/api/profiles/{id}` | `findById` | Get a seller profile by ID (`200 OK` / `404 Not Found`) |
| `PUT` | `/api/profiles/{id}` | `replace` | Replace all editable fields of a seller profile (`200 OK` / `404` / `409`) |
| `PATCH` | `/api/profiles/{id}` | `patch` | Partially update supplied fields (`200 OK` / `404` / `409`) |
| `GET` | `/api/profiles/search?tag={tag}` | `searchByTag` | Case-insensitive exact tag search, distinct results (`200 OK` / `400`) |

### Product Listings (`/api/listings`)

| Method | Endpoint | Controller Method | Description |
|--------|----------|-------------------|-------------|
| `POST` | `/api/listings` | `create` | Create a new product under an existing owner (`201 Created` + `Location`) |
| `GET` | `/api/listings` | `findAll` | List all product listings (`200 OK`) |
| `GET` | `/api/listings/{id}` | `findById` | Get a product by ID (`200 OK` / `404 Not Found`) |
| `PUT` | `/api/listings/{id}` | `replace` | Replace all editable fields including owner (`200 OK` / `404`) |
| `PATCH` | `/api/listings/{id}` | `patch` | Partially update supplied fields (`200 OK` / `404`) |
| `GET` | `/api/listings/search?tag={tag}` | `searchByTag` | Case-insensitive exact tag search, distinct results (`200 OK` / `400`) |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | List all products owned by the given seller ID (`200 OK`) |

> Owner lookup behavior:
> - Existing owner with products: `200 OK` and a product array.
> - Existing owner without products: `200 OK` and `[]`.
> - Nonexistent owner: `404 Not Found`.
> Owner existence is also validated on product `POST`, `PUT`, and `PATCH` when `ownerId` is supplied.

## Example Request & Response Bodies (Sample Workflow)

### 1. Create SellerProfile (`POST /api/profiles`)

Request:

```json
{
  "shopName": "Clay Studio",
  "email": "clay@example.test",
  "description": "Makes ceramic kitchenware",
  "tags": ["ceramics"]
}
```

Response (`201 Created`, header `Location: http://localhost:8080/api/profiles/1`):

```json
{
  "id": 1,
  "shopName": "Clay Studio",
  "email": "clay@example.test",
  "description": "Makes ceramic kitchenware",
  "tags": ["ceramics"]
}
```

### 2. Create Product (`POST /api/listings`)

Request:

```json
{
  "name": "Glazed tea mug",
  "description": "Handmade blue stoneware mug",
  "tags": ["drinkware"],
  "ownerId": 1
}
```

Response (`201 Created`, header `Location: http://localhost:8080/api/listings/1`):

```json
{
  "id": 1,
  "name": "Glazed tea mug",
  "description": "Handmade blue stoneware mug",
  "tags": ["drinkware"],
  "ownerId": 1
}
```

### 3. Replace SellerProfile (`PUT /api/profiles/1`)

```json
{
  "shopName": "Kiln & Clay",
  "email": "hello@kilnclay.test",
  "description": "Wheel-thrown stoneware",
  "tags": ["stoneware", "pottery"]
}
```

### 4. Patch SellerProfile (`PATCH /api/profiles/1`)

```json
{
  "shopName": "Kiln Studio"
}
```

### 5. Patch Product (`PATCH /api/listings/1`)

```json
{
  "description": "Limited-edition blue stoneware mug"
}
```

### 6. Search & Lookup Responses

- `GET /api/profiles/search?tag=ceramics` → `200 OK` returning matching `SellerProfileResponse` array
- `GET /api/listings/search?tag=drinkware` → `200 OK` returning matching `ProductResponse` array
- `GET /api/listings/by-owner/1` → `200 OK` returning `ProductResponse` array with `"ownerId": 1`

## Design Decisions

### Entity Relationships

- `Product` holds a unidirectional `@ManyToOne(fetch = FetchType.LAZY, optional = false)` reference to `SellerProfile` via foreign key column `owner_id`.
- No bidirectional `@OneToMany` collection was added on `SellerProfile`, avoiding unnecessary coupling and circular JSON serialization issues.
- Both `SellerProfile.tags` and `Product.tags` use `@ElementCollection` backed by dedicated join tables (`seller_profile_tags`, `product_tags`).
- `spring.jpa.open-in-view=false` is enabled so lazy associations are strictly resolved inside `@Transactional` service methods and never during JSON rendering.

### DTO Separation

- Separate request DTOs exist for Create (`POST`), Replace (`PUT`), and Patch (`PATCH`), plus dedicated response DTOs (`SellerProfileResponse`, `ProductResponse`).
- Controllers never expose JPA entities or Hibernate proxies.
- `ProductResponse` exposes `ownerId` (`Long`) rather than nesting the `SellerProfile` entity.
- Client-supplied `id` fields are absent from request DTOs and therefore ignored on creation and replacement; database-generated IDs are always preserved.
- Emails are trimmed and normalized to lowercase before saving so both service checks and the PostgreSQL `UNIQUE (email)` constraint enforce case-insensitive uniqueness, even under concurrent writes.
- Tags are trimmed and deduplicated case-insensitively on write (preserving first-seen casing and order). JPQL search queries additionally use `DISTINCT` and `LOWER(t) = LOWER(:tag)` for exact, case-insensitive tag matching without duplicates or substring false positives.

### PUT vs PATCH Semantics & Explicit `null` Handling

| Behavior | `PUT` (Replace) | `PATCH` (Partial Update) |
|----------|-----------------|--------------------------|
| Required fields | All editable fields are required (`@NotBlank`, `@NotEmpty`, `@NotNull`, `@Email`) | All fields are optional (nullable Java types, no primitives) |
| Database ID | Original ID preserved | Original ID preserved |
| Omitted fields | Rejected with `400 Bad Request` | Preserved unchanged |
| Explicit `null` values | Rejected with `400 Bad Request` | **Ignored / preserved** — existing persisted values are never overwritten with `null` |
| Non-null invalid values (blank strings, bad email, empty `tags`, blank tag element) | Rejected with `400 Bad Request` | Rejected with `400 Bad Request` |
| Nonexistent `ownerId` (Product) | `404 Not Found` | `404 Not Found` (when supplied) |

### Exception Handling & HTTP Status Codes

This project avoids a large generic global error-handling framework. It uses two focused `@ResponseStatus` exceptions (`ResourceNotFoundException` → `404`, `DuplicateEmailException` → `409`), Spring's built-in validation/request error responses (`400`), `ResponseStatusException` for blank search tags (`400`), and `DataIntegrityViolationException` translation inside `SellerProfileService.saveAndFlushHandlingDuplicateEmail(...)` (checking SQLState `23505` or constraint name `uk_seller_profiles_email`).

| Situation | HTTP Status |
|-----------|-------------|
| Successful creation (`POST`) | `201 Created` |
| Successful reads (`GET`) | `200 OK` |
| Successful updates (`PUT`, `PATCH`) | `200 OK` |
| Invalid input (validation errors, blank tag query, malformed JSON) | `400 Bad Request` |
| Missing seller or product record | `404 Not Found` |
| Missing owner on product write | `404 Not Found` |
| Duplicate seller email (exact, case-insensitive, or DB constraint violation) | `409 Conflict` |

## Testing Instructions

Run the automated test suite (uses the `test` Spring profile with an in-memory H2 database configured in PostgreSQL compatibility mode — no PostgreSQL credentials required):

```powershell
# Windows
.\mvnw.cmd clean test
```

```bash
# macOS / Linux
./mvnw clean test
```

### Postman Collection

Import [`postman/IndependentMakersMarketplace.postman_collection.json`](postman/IndependentMakersMarketplace.postman_collection.json) into Postman. It defines `baseUrl` (`http://localhost:8080`), `sellerId`, and `productId` variables and includes requests for:

- Full sample workflow (Clay Studio → Glazed tea mug → tag searches → by-owner lookup)
- Full CRUD (list, get, replace, patch, explicit null patch)
- Validation and error checks (400, 404, 409)

## Verification Results

### Executed Automated Tests (`.\mvnw.cmd clean test`)

- **Build**: `BUILD SUCCESS` (Java 17 compilation, Spring Boot `4.2.0`)
- **Total tests**: **13 run, 0 failures, 0 errors, 0 skipped**
  - `IndependentMakersMarketplaceApplicationTests` (1): full Spring Boot context load with `test` profile
  - `MarketplaceRepositoryTests` (4): `@DataJpaTest` verifying `findByEmailIgnoreCase`, `uk_seller_profiles_email` unique constraint, `findDistinctByTag` (exact, case-insensitive, distinct, no substring match), and `findByOwner_Id`
  - `SellerProfileServiceTest` (2): Mockito unit tests verifying `DataIntegrityViolationException` with SQLState `23505` translates to `DuplicateEmailException` (`409`) and unrelated integrity errors are rethrown
  - `MarketplaceIntegrationTests` (6): full `@SpringBootTest` + `MockMvc` tests (`open-in-view=false`) covering the Clay Studio / Glazed tea mug sample workflow, SellerProfile CRUD & search, Product CRUD / search / owner validation, existing owners with and without products, nonexistent owners, explicit `null` PATCH handling, validation (`400`), missing records/owners (`404`), and duplicate/case-insensitive email conflicts (`409`)

### Environment Note (PostgreSQL Runtime Verification)

- A PostgreSQL 19 Windows service (`postgresql-x64-19`) is running on this machine, but `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` were **not configured** in the environment during verification.
- Therefore, automated JPA/JPQL/constraint and end-to-end MockMvc tests were executed against H2 in `MODE=PostgreSQL` under the `test` profile.
- Starting the application directly against a live PostgreSQL database with your own credentials has not been executed in this session.
