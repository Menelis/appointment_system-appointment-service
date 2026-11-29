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

To test scheduling an appointment, the **Branch Service** pre-loads the following provinces and cities into the database. An administrator only needs to create at least one branch within one of these locations before booking appointments:

```json
[
  {
    "name": "Eastern Cape",
    "cities": [
      {
        "name": "Bhisho"
      },
      {
        "name": "Gqeberha"
      },
      {
        "name": "East London"
      }
    ]
  },
  {
    "name": "Free State",
    "cities": [
      {
        "name": "Bloemfontein"
      }
    ]
  },
  {
    "name": "Gauteng",
    "cities": [
      {
        "name": "Johannesburg"
      }
    ]
  },
  {
    "name": "KwaZulu-Natal",
    "cities": [
      {
        "name": "Pietermaritzburg"
      },
      {
        "name": "Durban"
      }
    ]
  },
  {
    "name": "Limpopo",
    "cities": [
      {
        "name": "Polokwane"
      }
    ]
  },
  {
    "name": "Northern Cape",
    "cities": [
      {
        "name": "Kimberley"
      }
    ]
  },
  {
    "name": "North West",
    "cities": [
      {
        "name": "Mahikeng"
      }
    ]
  },
  {
    "name": "Western Cape",
    "cities": [
      {
        "name": "Cape Town"
      },
      {
        "name": "Stellenbosch"
      },
      {
        "name": "George"
      },
      {
        "name": "Paarl"
      }
    ]
  },
  {
    "name": "Mpumalanga",
    "cities": [
      {
        "name": "Mbombela"
      }
    ]
  }
]
```
## Environment Variables

Before starting the server, configure the following required environment variables:

| Variable | Required | Example Value | Description |
| :--- | :---: | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | Yes | `default` | Active Spring profile(s) for the apopintment service. |
| `SPRING_CLOUD_CONFIG_LABEL` | Yes | `dev` | Git branch/label used by Spring Cloud Config Server to load the configuration. |
| `VAULT_TOKEN` | Yes | `hvs.xxxxxxxxxxxxxxxxxxxx` | Authentication token used to read secrets from HashiCorp Vault. |

---

## Running the Application

The service runs on port **`9003`**.

### Windows
```shell
SET SPRING_PROFILES_ACTIVE=default
SET SPRING_CLOUD_CONFIG_LABEL=dev
SET VAULT_TOKEN=hvs.xxxxxxxxxxxxxxxxxxxx

mvn spring-boot:run
```

### Linux / macOS
```shell
export SPRING_PROFILES_ACTIVE=default
export SPRING_CLOUD_CONFIG_LABEL=dev
export VAULT_TOKEN=hvs.xxxxxxxxxxxxxxxxxxxx
mvn spring-boot:run
```