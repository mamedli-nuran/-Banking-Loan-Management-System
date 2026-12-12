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
## Local Keycloak and Postman

Set distinct local passwords for `KEYCLOAK_ADMIN_PASSWORD` and `BANKING_OFFICER_PASSWORD` in the root `.env`. Run `docker compose up -d --wait keycloak`. The first start imports the `banking` realm and the `officer` test user. Subsequent starts reuse the named volume and skip an existing realm.

In Postman, open **Authorization → OAuth 2.0 → Configure New Token**.

| Setting | Value |
| --- | --- |
| Grant type | Authorization Code (With PKCE) |
| Authorize using browser | Enabled |
| Callback URL | `https://oauth.pstmn.io/v1/browser-callback` |
| Auth URL | `http://localhost:8180/realms/banking/protocol/openid-connect/auth` |
| Access Token URL | `http://localhost:8180/realms/banking/protocol/openid-connect/token` |
| Client ID | `banking-postman` |
| Client secret | Leave empty |
| Client authentication | Send client credentials in body |
| Code challenge method | SHA-256 (S256) |
| Scope | `openid customers.create customers.read customers.update` |

Click **Get New Access Token**, sign in as `officer` with `BANKING_OFFICER_PASSWORD`, then click **Use Token**. The local realm grants the requested customer scopes to users with the `loan_officer` role. Each of these scopes adds the `customer-service` audience. Set `CUSTOMER_JWT_ISSUER_URI=http://localhost:8180/realms/banking` and `CUSTOMER_JWT_AUDIENCE=customer-service` in the root `.env`.

For an existing `banking` realm, sign in at `http://localhost:8180/admin/` with the local admin account. For each missing scope (`customers.read` or `customers.update`), create an OpenID Connect client scope, enable **Include in token scope**, and assign the `loan_officer` realm role on its **Scope** tab. Add an **Audience** mapper with **Included Custom Audience** set to `customer-service` and **Add to access token** enabled. Assign the client scope to `banking-postman` as **Optional**, then request a new token.

Send `GET http://localhost:8081/api/v1/customers/{id}` with the access token and a customer UUID. The endpoint returns the customer profile as JSON, `400` for an invalid UUID, or `404` if the customer does not exist. The existing creation endpoint is `POST http://localhost:8081/api/v1/customers`.

Send `PUT http://localhost:8081/api/v1/customers/{id}` with `customers.update` and a JSON body containing `firstName`, `lastName`, `email`, and `phone`. All four fields are required. The service returns the updated profile with `200 OK`, preserves its ID and creation timestamp, and returns `409 Conflict` with `errors.email` if the email belongs to another customer.
