# Inventory & Order Management API

A backend inventory and order management service built with **Spring Boot**, **PostgreSQL**, **Redis**, and **Docker**.

The service provides REST APIs for managing products and processing orders with transactional, concurrency-safe stock allocation, Redis caching, request validation, centralized error handling, and automated unit and web-layer tests.

## Key Capabilities

- **Product Catalog Management:** Create, retrieve, update, and delete products via REST endpoints.
- **Concurrency-Safe Order Processing:** Uses JPA pessimistic write locking (`PESSIMISTIC_WRITE`) inside database transactions to prevent overselling under concurrent order requests.
- **Redis Cache-Aside Pattern:** Caches product lookups by ID and keeps the cache consistent on updates (`@CachePut`) and deletions (`@CacheEvict`).
- **Referential Integrity Protection:** Blocks deletion of products that are already referenced by existing orders (`409 Conflict`).
- **Validation & Centralized Error Handling:** Validates incoming payloads with Jakarta Bean Validation and maps domain and validation errors to clean HTTP responses via `@RestControllerAdvice`.
- **Containerized Stack:** Includes `Dockerfile` and `docker-compose.yml` for running the Spring Boot application alongside PostgreSQL and Redis.
- **Automated Testing:** Includes unit and controller tests built with JUnit 5, Mockito, and Spring MockMvc.

## Tech Stack

- **Language & Framework:** Java 25, Spring Boot 4.1.0 (Web MVC, Data JPA, Validation, Data Redis)
- **Database & Cache:** PostgreSQL, Hibernate, Redis
- **Build & Packaging:** Maven (with Maven Wrapper)
- **Testing:** JUnit 5, Mockito, Spring WebMvcTest / MockMvc
- **Containerization:** Docker, Docker Compose

## Architecture

```text
Client / API Consumer
         |
         v
  REST Controllers (/api/products, /api/orders)
         |
         v
   Service Layer (Business Logic, Transactions, Cache Annotations)
      |        |
      v        v
 PostgreSQL   Redis
 (Primary DB) (Cache)
```

- **Controllers** expose the REST endpoints and trigger request validation.
- **Services** enforce business rules, manage transactions, and coordinate Redis caching.
- **Repositories** handle persistence, native existence checks, and pessimistic row-level locking in PostgreSQL.

## API Endpoints

### Products

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/products` | Retrieve all products |
| `GET` | `/api/products/{id}` | Retrieve a product by ID (cached in Redis) |
| `POST` | `/api/products` | Create a new product |
| `PUT` | `/api/products/{id}` | Update an existing product and refresh cache |
| `DELETE` | `/api/products/{id}` | Delete a product (if not linked to orders) and evict cache |

### Orders

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/orders?productId={id}&quantity={quantity}` | Place an order and atomically deduct stock |

## Example Requests

### Create a Product

```http
POST /api/products
Content-Type: application/json
```

```json
{
  "name": "MacBook Air",
  "price": 89999,
  "stock": 10
}
```

### Get All Products

```http
GET /api/products
```

### Get Product by ID

```http
GET /api/products/1
```

### Update a Product

```http
PUT /api/products/1
Content-Type: application/json
```

```json
{
  "name": "MacBook Air M4",
  "price": 94999,
  "stock": 5
}
```

### Delete a Product

```http
DELETE /api/products/1
```

If an order already references the product, deletion is rejected with `409 Conflict` to preserve order history integrity.

### Create an Order

```http
POST /api/orders?productId=1&quantity=3
```

When sufficient stock is available, the requested quantity is deducted from the product and an order is saved with status `CREATED`. If the quantity is invalid (`<= 0`) or stock is insufficient, the request fails cleanly (`400 Bad Request` or `409 Conflict`).

## Concurrency-Safe Stock Management

Order creation runs inside a `@Transactional` boundary and acquires a pessimistic write lock (`SELECT ... FOR UPDATE`) on the target product row before verifying and deducting inventory:

```text
POST /api/orders
       |
       v
Fetch & Lock Product Row (PESSIMISTIC_WRITE)
       |
       v
Validate Quantity & Available Stock
       |
       +---- Insufficient Stock ----> 409 Conflict (Rollback)
       |
     Available
       |
       v
Deduct Stock & Save Order (CREATED)
       |
       v
Commit Transaction & Release Lock
```

## Redis Caching Strategy

- **Read (`GET /api/products/{id}`):** Annotated with `@Cacheable(value = "products", key = "#id")` to serve repeated lookups from Redis.
- **Update (`PUT /api/products/{id}`):** Annotated with `@CachePut(value = "products", key = "#id")` to keep cached entries up to date.
- **Delete (`DELETE /api/products/{id}`):** Annotated with `@CacheEvict(value = "products", key = "#id")` to remove stale entries.
- Serialization is configured in `CacheConfig` using `GenericJacksonJsonRedisSerializer`.

## Validation & Error Handling

`GlobalExceptionHandler` intercepts validation and runtime exceptions and maps them to structured JSON responses:

- **Invalid product input** (`@NotBlank` name, `@Positive` price, `@Min(0)` stock) -> `400 Bad Request` with field-level error messages.
- **Not enough stock** or **Cannot delete product because orders exist for it** -> `409 Conflict`.
- **Product not found** or **Quantity must be greater than 0** -> `400 Bad Request`.

## Running Locally

### Prerequisites

- Java 25
- PostgreSQL and Redis (or Docker / Docker Compose)

### Configuration

Configure database and Redis connection properties in `src/main/resources/application.properties` or via environment variables:

```properties
POSTGRES_PASSWORD=postgres
```

### Build & Run Tests

Linux / macOS:

```bash
./mvnw test
```

Windows:

```cmd
mvnw.cmd test
```

Package the application JAR:

```bash
./mvnw clean package
```

## Running with Docker Compose

1. Set `POSTGRES_PASSWORD` in your environment or a local `.env` file (excluded from Git via `.gitignore`):

   ```env
   POSTGRES_PASSWORD=your_secure_password
   ```

2. Build the application JAR and image, then start the full stack (application, PostgreSQL, and Redis):

   ```bash
   ./mvnw clean package -DskipTests
   docker build -t inventory-order-api .
   docker compose up -d --build
   ```

3. Verify running containers:

   ```bash
   docker compose ps
   ```

4. Stop the stack:

   ```bash
   docker compose down
   ```

The API will be available at `http://localhost:8080` (for example, `http://localhost:8080/api/products`).

## Project Structure

```text
├── Dockerfile
├── docker-compose.yml
├── pom.xml
└── src
    ├── main
    │   ├── java/<base-package>
    │   │   ├── config
    │   │   │   └── CacheConfig.java
    │   │   ├── exception
    │   │   │   └── GlobalExceptionHandler.java
    │   │   ├── order
    │   │   │   ├── Order.java
    │   │   │   ├── OrderController.java
    │   │   │   ├── OrderRepository.java
    │   │   │   └── OrderService.java
    │   │   └── product
    │   │       ├── dto
    │   │       │   └── ProductRequest.java
    │   │       ├── Product.java
    │   │       ├── ProductController.java
    │       │       ├── ProductRepository.java
    │       │       └── ProductService.java
    │   └── resources
    │       └── application.properties
    └── test
        └── java/<base-package>
            ├── order
            │   └── OrderServiceTest.java
            └── product
                ├── ProductControllerTest.java
                └── ProductServiceTest.java
```

## Future Enhancements

- JWT-based authentication and role-based access control
- Order history, pagination, sorting, and product filtering APIs
- OpenAPI / Swagger interactive documentation
- Integration testing with Testcontainers (PostgreSQL & Redis)
- CI/CD pipeline for automated builds and tests
