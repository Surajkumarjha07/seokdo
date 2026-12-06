# 👊 Seokdo

**One request. One punch. No duplicates.**

[![Maven Central](https://img.shields.io/maven-central/v/io.github.surajkumarjha07/idempotency-autoconfigure)](https://central.sonatype.com/artifact/io.github.surajkumarjha07/idempotency-autoconfigure)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

Seokdo is a small Spring Boot library that makes your endpoints safe to retry. Add `@Idempotent` to a method, and repeated calls with the same key run the method **once**. Every duplicate gets the saved response back.

## 💡 Why

Networks time out, clients retry, users double-click. Without protection, a retried `POST /pay` can charge a customer twice. Seokdo stops that.

## ✨ What it does

- 🔁 **Runs once, replays after.** The first call executes your method. Later calls with the same key return the stored response.
- 🔑 **Flexible keys.** Read the key from a request header, or build it from method arguments with a SpEL expression.
- 🛡️ **Payload check.** Reusing a key with a different request body is rejected.
- 🔒 **Duplicate-in-flight protection.** A second request that arrives while the first is still running is rejected.
- 🔌 **Pluggable storage.** Everything goes through an `IdempotencyStore` interface, so you can bring your own store.

## 📦 Install

```xml
<dependency>
    <groupId>io.github.surajkumarjha07</groupId>
    <artifactId>idempotency-autoconfigure</artifactId>
    <version>0.0.1</version>
</dependency>
```

Requires Java 17+ and Spring Boot 4.x (Spring MVC). Auto-configuration does the rest.

## 🚀 Usage

```java
@PostMapping("/pay")
@Idempotent
public PaymentResponse pay(@RequestBody PayRequest request) {
    return paymentService.charge(request);   // runs once per key
}
```

Send a unique key with each request:

```bash
curl -X POST localhost:8080/pay \
  -H "Idempotency-Key: 7c9e6679-7425-40de-944b-e07fc1f90ae7" \
  -H "Content-Type: application/json" \
  -d '{"orderId":"order-42","amount":100}'
```

Repeat the same command, and the method does not run again.

To use a business value as the key instead of a header:

```java
@Idempotent(key = "#request.orderId")
```

## ⚙️ How it works

1. Resolve the key (header or SpEL).
2. Hash the request arguments.
3. Claim the key atomically, then run the method and save the response.
4. Duplicates get the saved response. A different payload or a request still in progress is rejected with `PayloadMismatchException` or `RequestInProgressException`.
5. If your method throws, the claim is released so the client can retry.

## ⚠️ Status

**0.0.1 is for single-instance and development use.** The only store in this release is in-memory, so records are per instance and lost on restart.

- ✅ In-memory store
- 🔜 Redis store
- 🔜 JDBC (SQL database) store
- 🧩 Custom store: define your own `IdempotencyStore` bean and the default backs off

## 📄 License

Apache License 2.0. See [LICENSE](LICENSE).