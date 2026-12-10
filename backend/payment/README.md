# Java Payment module

This Spring Boot service ports the VNPAY payment flow from `Backend-dotnet/Module/Payment`.
It stores payment attempts and settlement outbox events in the shared MariaDB database. Contract
validates invoice ownership and amount, then records the receipt after a signed VNPAY IPN succeeds.

## Run

From the repository root, copy the required values from `.env.example` into your environment
(`.env` files are not loaded automatically by Spring), then run:

```powershell
mvn -f backend\pom.xml -pl payment -am package -DskipTests
java -jar backend\payment\target\payment-0.0.1-SNAPSHOT.jar
```

The service listens on HTTP port `5144` by default. It uses `ms_identity_test`; the payment tables
are created/updated by Hibernate when the service starts. The monthly invoice table must already
exist. When starting all Java modules with `BackendApplication`, Payment is included automatically.

## Run with the full backend

From the repository root, start the backend launcher:

```powershell
mvn -f backend\pom.xml spring-boot:run
```

The launcher packages and starts Payment on port `5144` before Contract and Gateway, then waits for
the Payment port before continuing. Payment shares Contract's database settings by default; set
`PAYMENT_DATABASE_URL`, `PAYMENT_DATABASE_USERNAME`, or `PAYMENT_DATABASE_PASSWORD` only when
Payment should use different connection settings.

## Configuration

`VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET`, and `VNPAY_CALLBACK_URL` are required to create payment URLs.
Never commit merchant credentials. In the Java local setup, the browser return URL defaults to
`https://localhost:7002/api/payment/return` and is routed by Gateway to Payment on HTTP port `5144`.
Configure the VNPay IPN URL separately as `/api/payment/ipn`. For a public sandbox callback, set
`VNPAY_CALLBACK_URL` to the public HTTPS Gateway URL. `VNPAY_CALLER_RESULT_URL` should point to
`/api/invoice/payment-result` on that same Gateway URL; Gateway then forwards the result to Contract.
Port `7093` belongs to the legacy .NET Payment service and should not be used when running the Java backend.

`INTERNAL_API_KEY` must match between Contract and Payment. Contract uses it for the internal
create-url and successful-receipt requests; Payment rejects those requests without the key.
Payment inherits `CONTRACT_DATABASE_URL`, `CONTRACT_DATABASE_USERNAME`, and
`CONTRACT_DATABASE_PASSWORD` when set. The corresponding `PAYMENT_DATABASE_*` variables override
those values if a separate connection is intended.

## API

The controller exposes the VNPAY create-url and IPN/return endpoints, lookup by transaction,
invoice and account, invoice payment status, and cursor-paged transaction history. The browser
checkout endpoints remain under Contract at `/api/invoice/online-payment/{invoiceId}/create` and
`/api/invoice/online-payment/status/{txnRef}`.
