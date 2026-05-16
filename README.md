# Payment Gateway Challenge

This is the Java version of the Payment Gateway challenge. The goal of this application is to provide a gateway for processing payments through a bank simulator.

## Project Overview

The Payment Gateway is a Spring Boot application that:
- Receives payment requests from merchants.
- Validates the payment details.
- Forwards the payment to a bank simulator for authorization.
- Stores the payment details and authorization status.
- Allows merchants to retrieve details of previously processed payments.

## Requirements
- JDK 17
- Docker

## Template structure

- `src/` - A skeleton SpringBoot Application
- `test/` - Some simple JUnit tests
- `imposters/` - Contains the bank simulator configuration. **Don't change this.**
- `docker-compose.yml` - Configures the bank simulator and the gateway.
- `.editorconfig` - Ensures a consistent set of rules for submissions when reformatting code. **Don't change this.**

## How to Run

### Using Docker (Recommended)
The easiest way to run the application along with the bank simulator is using Docker Compose:

```bash
docker compose up --build
```

This will:
1. Build the Payment Gateway application.
2. Start the bank simulator on port `8080`.
3. Start the Payment Gateway on port `8090`.

### Running Locally
To run the application locally, you first need to start the bank simulator:

```bash
docker compose up bank_simulator
```

Then, run the application using Gradle:

```bash
./gradlew bootRun
```

*Note: Ensure you have JDK 17 installed and your `JAVA_HOME` points to it.*

## API Documentation

The Payment Gateway exposes two main endpoints. You can also view the interactive Swagger UI at: **http://localhost:8090/swagger-ui/index.html**

### 1. Process a Payment
**POST** `/payment`

Processes a new payment request.

**Request Body:**
```json
{
  "request_id": "550e8400-e29b-41d4-a716-446655440000",
  "card_number": "1234567812345678",
  "expiry_month": 12,
  "expiry_year": 2025,
  "currency": "USD",
  "amount": 1000,
  "cvv": "123"
}
```

**Success Response (200 OK):**
```json
{
  "id": "7b7b7b7b-7b7b-7b7b-7b7b-7b7b7b7b7b7b",
  "status": "AUTHORIZED",
  "card_number_last_four": "5678",
  "expiry_month": 12,
  "expiry_year": 2025,
  "currency": "USD",
  "amount": 1000,
  "bank_authorization_code": "a1b2c3d4"
}
```

### 2. Retrieve a Payment
**GET** `/payment/{id}`

Retrieves the details of a previously processed payment by its ID.

**Success Response (200 OK):**
```json
{
  "id": "7b7b7b7b-7b7b-7b7b-7b7b-7b7b7b7b7b7b",
  "status": "AUTHORIZED",
  "card_number_last_four": "5678",
  "expiry_month": 12,
  "expiry_year": 2025,
  "currency": "USD",
  "amount": 1000,
  "bank_authorization_code": "a1b2c3d4"
}
```

---

**Feel free to change the structure of the solution, use a different library etc.**