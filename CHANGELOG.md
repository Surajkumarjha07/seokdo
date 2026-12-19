# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.0.4] - Unreleased

### Added
- Added database-backed (JDBC) storage support for idempotency management, selected with `idempotency.store=jdbc`.
- Added optional bundled schema initialization for the JDBC store (`idempotency.jdbc.initialize-schema=true`) for MySQL, PostgreSQL and H2.
- Added opt-in background cleanup of expired records, configured with `idempotency.cleanup.enabled`, `idempotency.cleanup.interval` (default `10m`) and `idempotency.cleanup.batch-size` (default `500`).
- Added `IdempotencyStore.deleteExpired(int batchSize)` as a default method returning `0`, so existing custom stores keep compiling without changes.
- Added batched expired-record deletion to the JDBC and in-memory stores.

### Changed
- The cleanup task is not created for the Redis store, because Redis expires keys natively through TTL. `RedisIdempotencyStore.deleteExpired` returns `0`.

### Fixed
- Expired records for keys that were never requested again are now removed by the cleanup task instead of accumulating in the JDBC table and the in-memory map.

## [0.0.3]

### Added
- Added Redis-based storage support for idempotency management.

## [0.0.2]

### Fixed
- Fixed missing `META-INF` configuration required for Spring Boot auto-configuration discovery.