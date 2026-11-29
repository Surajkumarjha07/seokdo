ridempotency-spring-boot/
├── pom.xml
├── README.md
├── LICENSE
├── CHANGELOG.md
├── .github/
│   └── workflows/
│       ├── ci.yml
│       └── release.yml
│
├── idempotency-core/
│   └── src/
│       └── main/
│           └── java/
│               └── io/github/<your-username>/idempotency/
│                   ├── annotation/
│                   │   └── Idempotent.java
│                   ├── model/
│                   │   ├── IdempotencyRecord.java
│                   │   └── IdempotencyStatus.java
│                   ├── store/
│                   │   ├── IdempotencyStore.java
│                   │   └── InMemoryIdempotencyStore.java
│                   ├── key/
│                   │   └── KeyResolver.java
│                   ├── serialization/
│                   │   └── ResponseSerializer.java
│                   └── exception/
│                       ├── DuplicateRequestException.java
│                       ├── RequestInProgressException.java
│                       └── PayloadMismatchException.java
│
├── idempotency-store-redis/
│
├── idempotency-store-jdbc/
│
├── idempotency-store-dynamodb/
│
├── idempotency-spring-boot-autoconfigure/
│   └── src/
│       └── main/
│           ├── java/
│           │   └── io/github/<your-username>/idempotency/autoconfigure/
│           │       ├── IdempotencyAutoConfiguration.java
│           │       ├── IdempotencyProperties.java
│           │       └── IdempotencyAspect.java
│           └── resources/
│               └── META-INF/
│                   └── spring/
│                       └── org.springframework.boot.autoconfigure.AutoConfiguration.imports
│
├── idempotency-spring-boot-starter/
│   └── pom.xml
│
└── idempotency-sample-app/
└── pom.xml