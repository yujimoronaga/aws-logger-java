# AWS Logger Unit Tests

This project contains two types of **unit tests** for the AWS Logger implementation:

## 1. Unit Tests with Mockito (`AwsLoggerLocalTest`)

**Location**: `src/test/java/com/example/logger/AwsLoggerLocalTest.java`

**Description**: 
- Uses Mockito to mock AWS ElastiCache and Redis dependencies
- Fast execution, no external dependencies required
- Pure unit testing with mocked dependencies

**How to run**:
```bash
./gradlew test --tests "AwsLoggerLocalTest"
```

**What it tests**:
- Logger initialization
- Logging without initialization (error case)
- Logging with proper initialization
- Double initialization prevention
- Resource cleanup (close method)

## 2. Unit Tests with LocalStack Container (`AwsLoggerLocalStackUnitTest`)

**Location**: `src/test/java/com/example/logger/AwsLoggerLocalStackUnitTest.java`

**Description**:
- Uses TestContainers with LocalStack and Redis containers as **mocks**
- LocalStack provides local AWS service mocking (not real AWS)
- Still unit tests since they use containerized mocks, not real infrastructure
- More realistic behavior testing with containerized mock services

**Prerequisites**:
- Docker must be installed and running
- TestContainers will automatically pull required images

**How to run**:
```bash
# Run LocalStack unit tests
./gradlew test --tests "AwsLoggerLocalStackUnitTest"

# Or start containers manually first (optional)
docker-compose -f docker-compose.test.yml up -d
./gradlew test --tests "AwsLoggerLocalStackUnitTest"
docker-compose -f docker-compose.test.yml down
```

**What it tests**:
- Full initialization flow with LocalStack ElastiCache (mocked AWS)
- Redis operations with containerized Redis (mock Redis instance)
- Multiple log entries handling
- Connection failure scenarios
- Container-based mock orchestration

## Running All Unit Tests

```bash
# Run all unit tests
./gradlew test

# Run tests with verbose output
./gradlew test --info

# Run only Mockito-based unit tests (fastest)
./gradlew test --tests "*LocalTest"

# Run only LocalStack-based unit tests (slower but more realistic)
./gradlew test --tests "*LocalStackUnitTest"
```

## Test Configuration

- **Test properties**: `src/test/resources/application-test.properties`
- **Docker compose**: `docker-compose.test.yml`
- **Dependencies**: Defined in `build.gradle`

## Key Dependencies

- **JUnit 5**: Test framework
- **Mockito**: Mocking framework for unit tests
- **TestContainers**: Container integration testing
- **LocalStack**: AWS service mocking
- **Embedded Redis**: Alternative Redis testing (if needed)

## Notes

- **Both are Unit Tests**: Neither test connects to real AWS or external services
- **Mockito tests**: Pure mocks, fastest execution, no external dependencies
- **LocalStack tests**: Containerized mocks, more realistic behavior, requires Docker
- LocalStack tests take longer but provide higher confidence in real-world behavior
- Both test suites are suitable for CI/CD pipelines
- LocalStack provides a more realistic testing environment while still being isolated unit tests