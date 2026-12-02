# Appointment Service (`appointment-service`)

A Spring Boot microservice responsible for managing appointments within the Appointment System ecosystem. Built with Java 25 and Spring Boot 4.1.2, this service exposes both RESTful HTTP APIs and gRPC endpoints, publishes/consumes events via Apache Kafka, persists data in PostgreSQL using Spring Data JDBC and Flyway, and integrates with Spring Cloud Config and HashiCorp Vault for centralized configuration and secrets management.

---

## Table of Contents

- [Core Capabilities](#core-capabilities)
- [Architecture & Tech Stack](#architecture--tech-stack)
- [Prerequisites](#prerequisites)
- [Pre-loaded Data for Testing](#pre-loaded-data-for-testing)
- [Environment Variables](#environment-variables)
- [Running the Application](#running-the-application)
- [Code Quality & Formatting](#code-quality--formatting)
- [API Documentation & Health Checks](#api-documentation--health-checks)
- [Testing](#testing)

---

## Core Capabilities

- **Appointment Management:**
  - **Customers:**
    - Book or cancel their appointments
  - **Administrator / Teller:**
    - Manage appointments
    - Confirm appointments
    - Cancel appointments with a reason
- **Inter-Service Communication ([gRPC](https://grpc.io/) Client):**
  - Acts as a gRPC client to retrieve data from downstream services:
    - **Auth Service:** Requests user details required for sending appointment notifications.
    - **Branch Service:** Retrieves branch details to include in booking confirmation email notifications.

---

## Architecture & Tech Stack

| Category | Technology / Version |
| :--- | :--- |
| **Language** | Java 25 |
| **Framework** | Spring Boot `4.1.2` |
| **Cloud & Config** | Spring Cloud `2025.1.4` (Config Client, Vault Config) |
| **Web & API** | Spring WebMVC, SpringDoc OpenAPI (`3.2.0`) |
| **RPC** | Spring Boot gRPC Server & gRPC Client |
| **Messaging** | Apache Kafka (`spring-boot-starter-kafka`) |
| **Persistence** | PostgreSQL, Spring Data JDBC, Flyway (`flyway-database-postgresql`) |
| **Security** | Spring Security, OAuth2 Resource Server |
| **Utilities** | MapStruct (`1.6.3`), Lombok, `appointment-system-shared` (`1.0.0`) |
| **Observability** | Spring Boot Actuator (Liveness & Readiness Probes) |
| **Code Quality** | Maven Checkstyle (`3.6.0`), Spotless (`3.10.4` with Palantir Java Format `2.102.0`) |

---

## Prerequisites

Before building and running the service locally, ensure you have the following installed and running:

- **JDK 25**
- **Maven 3.9+** (or Maven Wrapper `./mvnw`)
- **PostgreSQL** instance
- **Apache Kafka** broker
- **Spring Cloud Config Server** running at `http://localhost:8888`
- **HashiCorp Vault** running at `http://localhost:8200` (with KV secrets engine enabled at `secret/appointment-system/shared/dev`)
- **Internal Maven Artifacts** available in your local or remote Maven repository:
  - `co.appointment.shared:appointment-system-shared:1.0.0`
  - `za.co:code-format:1.0.0` (used by Checkstyle during the `validate` phase)

---

## Pre-loaded Data for Testing

To test scheduling an appointment, the **Branch Service** pre-loads the following provinces, cities and branches into the database. An administrator can load other branches using the UI but loaded branches should be enough for testing:

```json
[
  {
    "name": "Eastern Cape",
    "cities": [
      {
        "name": "Bhisho",
        "branches": []
      },
      {
        "name": "Gqeberha",
        "branches": []
      },
      {
        "name": "East London",
        "branches": []
      }
    ]
  },
  {
    "name": "Free State",
    "cities": [
      {
        "name": "Bloemfontein",
        "branches": []
      }
    ]
  },
  {
    "name": "Gauteng",
    "cities": [
      {
        "name": "Johannesburg",
        "branches": []
      }
    ]
  },
  {
    "name": "KwaZulu-Natal",
    "cities": [
      {
        "name": "Pietermaritzburg",
        "branches": []
      },
      {
        "name": "Durban",
        "branches": [
          {
            "name": "The Workshop 72",
            "physicalAddress": {
              "addressLine1": "Shop 78, The Workshop Shopping Centre",
              "addressLine2": "Samora Machel St",
              "suburb": "Durban Central",
              "postalCode": "4001"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          },
          {
            "name": "West 448",
            "physicalAddress": {
              "addressLine1": "448 West St",
              "addressLine2": "",
              "suburb": "Durban Central",
              "postalCode": "4001"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          },
          {
            "name": "Smith 407",
            "physicalAddress": {
              "addressLine1": "Shop 5, Salmon Grove Chambers",
              "addressLine2": "Beach Grove",
              "suburb": "Durban Central",
              "postalCode": "4001"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          },
          {
            "name": "Aliwal",
            "physicalAddress": {
              "addressLine1": "Shop 2, Boland Bank House",
              "addressLine2": "Samora Machel St",
              "suburb": "Durban Central",
              "postalCode": "4001"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          },
          {
            "name": "Salisbury House",
            "physicalAddress": {
              "addressLine1": "Shop 27, Salisbury House",
              "addressLine2": "328 Anton Lembede St",
              "suburb": "Durban Central",
              "postalCode": "4001"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          },
          {
            "name": "The Wheel Centre",
            "physicalAddress": {
              "addressLine1": "Shop 18A, The Wheel Shopping Centre",
              "addressLine2": "Anton Lembede St",
              "suburb": "Durban Central",
              "postalCode": "4001"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          }
        ]
      }
    ]
  },
  {
    "name": "Limpopo",
    "cities": [
      {
        "name": "Polokwane",
        "branches": []
      }
    ]
  },
  {
    "name": "Northern Cape",
    "cities": [
      {
        "name": "Kimberley",
        "branches": []
      }
    ]
  },
  {
    "name": "North West",
    "cities": [
      {
        "name": "Mahikeng",
        "branches": []
      }
    ]
  },
  {
    "name": "Western Cape",
    "cities": [
      {
        "name": "Cape Town",
        "branches": [
          {
            "name": "Woodstock",
            "physicalAddress": {
              "addressLine1": "172 Victoria Rd",
              "addressLine2": "",
              "suburb": "Woodstock",
              "postalCode": "7915"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          },
          {
            "name": "Cape Town Riebeeck",
            "physicalAddress": {
              "addressLine1": "Riebeek St",
              "addressLine2": "",
              "suburb": "Cape Town City Centre",
              "postalCode": "8000"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          },
          {
            "name": "Cape Town Constitution House",
            "physicalAddress": {
              "addressLine1": "Constitution House, 116 Adderley St",
              "addressLine2": "",
              "suburb": "Cape Town City Centre",
              "postalCode": "8001"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          },
          {
            "name": "Cape Town Grand Central",
            "physicalAddress": {
              "addressLine1": "Shop 20, Grand Central",
              "addressLine2": "Adderley St",
              "suburb": "Foreshore",
              "postalCode": "8001"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          },
          {
            "name": "Cape Town Golden Acre",
            "physicalAddress": {
              "addressLine1": "Shop S41, Golden Acre Shopping Centre",
              "addressLine2": "Strand St",
              "suburb": "Foreshore",
              "postalCode": "8001"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          },
          {
            "name": "Cape Town Gardens Centre",
            "physicalAddress": {
              "addressLine1": "Shop 39A, Gardens Shopping Centre",
              "addressLine2": "Mill St",
              "suburb": "Gardens",
              "postalCode": "8001"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          },
          {
            "name": "V&A Waterfront",
            "physicalAddress": {
              "addressLine1": "Victoria Wharf Shopping Centre",
              "addressLine2": "Dock Rd",
              "suburb": "V&A Waterfront",
              "postalCode": "8001"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          },
          {
            "name": "Capitec Business Centre Cape Town",
            "physicalAddress": {
              "addressLine1": "Ground Floor, Roggebaai Place",
              "addressLine2": "Jetty St",
              "suburb": "Cape Town City Centre",
              "postalCode": "8000"
            },
            "email": "",
            "faxNo": "",
            "landLine": ""
          }
        ]
      },
      {
        "name": "Stellenbosch",
        "branches": []
      },
      {
        "name": "George",
        "branches": []
      },
      {
        "name": "Paarl",
        "branches": []
      }
    ]
  },
  {
    "name": "Mpumalanga",
    "cities": [
      {
        "name": "Mbombela",
        "branches": []
      }
    ]
  }
]
```

## Running the Application

The service runs on port **`9003`**.
```shell
mvn spring-boot:run
```