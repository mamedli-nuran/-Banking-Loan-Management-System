# Banking Loan Management System

Each Maven module builds a standalone Java 21 application. For local development, Docker Compose runs a PostgreSQL 17 instance for each service. Each instance stores its data in a separate named volume.

| Service | HTTP port | PostgreSQL port | Database | Password environment variable |
| --- | ---: | ---: | --- | --- |
| customer-service | 8081 | 5432 | customer | CUSTOMER_DB_PASSWORD |
| loan-service | 8082 | 5433 | loan | LOAN_DB_PASSWORD |
| repayment-service | 8083 | 5434 | repayment | REPAYMENT_DB_PASSWORD |
| reporting-service | 8084 | 5435 | reporting | REPORTING_DB_PASSWORD |
| notification-service | 8085 | 5436 | notification | NOTIFICATION_DB_PASSWORD |

## Build and test

Open the root `pom.xml` as a Maven project in IntelliJ IDEA and select JDK 21 for both the project and Maven. To build and test all services, run the following command from the project root in a terminal configured with Maven and JDK 21.

```powershell
mvn verify
```

The tests start each service’s Spring application context with its own H2 database. To build and test a single service, use its module name, for example `mvn -pl loan-service verify`.

## Run locally

Start Docker Desktop and run the commands below from the project root. Docker Compose reads the five database passwords from the local `.env` file. On a fresh checkout, copy `.env.example` to `.env` and fill in a distinct password for each service. Use letters and digits for compatibility with both Compose and the Java properties format. Keep the same passwords when reusing existing database volumes.

The following commands start the databases, check whether the loan database is ready, and launch the loan service from its JAR.

```powershell
docker compose up -d
docker compose exec loan-db pg_isready -U loan_app -d loan
java -jar loan-service/target/loan-service-0.0.1-SNAPSHOT.jar '--spring.config.import=file:./.env[.properties]'
```

The customer service automatically loads the root `.env` when launched from the project root or the `customer-service` directory. For the other services, use the Spring Boot argument shown above. In IntelliJ IDEA, set the working directory to the project root and add `--spring.config.import=file:./.env[.properties]` to **Program arguments** for those services. To connect to an external PostgreSQL instance, set the connection variables for that service. For the loan service, use `LOAN_DB_URL`, `LOAN_DB_USER`, and `LOAN_DB_PASSWORD`.
