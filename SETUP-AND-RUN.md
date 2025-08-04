# AWS Logger Setup and Run Instructions

This guide provides step-by-step instructions to set up and run the AWS Logger application with both types of unit tests.

## Prerequisites

### Required Software
1. **Java 11 or higher**
   ```bash
   java -version
   # Should show Java 11 or higher
   ```

2. **Docker** (for LocalStack unit tests)
   ```bash
   docker --version
   # Should show Docker version
   ```

3. **Docker Compose** (usually included with Docker)
   ```bash
   docker-compose --version
   # Should show docker-compose version
   ```

## Project Setup

### 1. Clone/Navigate to Project Directory
```bash
cd /path/to/your/project
# Ensure you're in the directory containing build.gradle
```

### 2. Verify Project Structure
```bash
ls -la
# Should see: build.gradle, src/, docker-compose.test.yml, etc.
```

### 3. Build the Project
```bash
# Make gradlew executable (if needed)
chmod +x gradlew

# Build the project
./gradlew build
```

## Running the Main Application

### 1. Run Hello World Application
```bash
./gradlew run
```

**Expected Output:**
```
Initializing AWS Logger...
Connecting to AWS ElastiCache...
AWS ElastiCache connection established
Connecting to Redis cluster: my-redis-cluster
Failed to connect to Redis: Connection refused
Using localhost Redis for development
AWS Logger initialization complete
Hello World
Log sent to Redis ElastiCache
```

**Note:** The application will fallback to localhost Redis if AWS ElastiCache is not available.

## Running Unit Tests

### Option 1: Mockito-based Unit Tests (Fastest)

```bash
# Run only Mockito unit tests
./gradlew test --tests "AwsLoggerLocalTest"
```

**Expected Output:**
```
> Task :test

AwsLoggerLocalTest > testConstructor() PASSED
AwsLoggerLocalTest > testInitialization() PASSED
AwsLoggerLocalTest > testLogWithoutInitialization() PASSED
AwsLoggerLocalTest > testLogWithInitialization() PASSED
AwsLoggerLocalTest > testDoubleInitialization() PASSED
AwsLoggerLocalTest > testClose() PASSED

BUILD SUCCESSFUL in 10s
```

### Option 2: LocalStack Container Unit Tests

#### Prerequisites Check
```bash
# Verify Docker is running
docker ps
# Should show running containers or empty list (no errors)

# Check available disk space (LocalStack images are ~500MB)
df -h
```

#### Method A: Using TestContainers (Automatic)
```bash
# Run LocalStack unit tests (TestContainers will handle containers)
./gradlew test --tests "AwsLoggerLocalStackUnitTest"
```

TestContainers will automatically:
- Pull LocalStack and Redis Docker images
- Start containers
- Run tests
- Clean up containers

**Expected Output:**
```
> Task :test

AwsLoggerLocalStackUnitTest > testInitializationWithLocalStackMock() PASSED
AwsLoggerLocalStackUnitTest > testLogToMockedRedisContainer() PASSED
AwsLoggerLocalStackUnitTest > testMultipleLogsWithRedisContainer() PASSED
AwsLoggerLocalStackUnitTest > testRedisConnectionFailure() PASSED

BUILD SUCCESSFUL in 45s
```

#### Method B: Manual Container Management
```bash
# Start containers manually
docker-compose -f docker-compose.test.yml up -d

# Verify containers are running
docker-compose -f docker-compose.test.yml ps

# Run tests
./gradlew test --tests "AwsLoggerLocalStackUnitTest"

# Stop containers
docker-compose -f docker-compose.test.yml down
```

### Option 3: Run All Unit Tests
```bash
# Run all unit tests
./gradlew test

# Run with verbose output
./gradlew test --info

# Run tests and generate report
./gradlew test jacocoTestReport
```

## LocalStack Setup (Manual Setup if Needed)

### 1. Install LocalStack CLI (Optional)
```bash
# Using pip
pip install localstack

# Using npm
npm install -g @localstack/cli

# Verify installation
localstack --version
```

### 2. Start LocalStack Manually (Alternative to docker-compose)
```bash
# Start LocalStack container
docker run --rm -it \
  -p 4566:4566 \
  -p 4510-4559:4510-4559 \
  -e SERVICES=elasticache \
  -e DEBUG=1 \
  -v /tmp/localstack:/tmp/localstack \
  localstack/localstack:2.3
```

### 3. Verify LocalStack is Running
```bash
# Check LocalStack health
curl http://localhost:4566/health

# Expected response:
# {"services": {"elasticache": "available"}, "version": "2.3.0"}
```

### 4. Start Redis Container
```bash
# Start Redis container
docker run --rm -d \
  --name redis-test \
  -p 6379:6379 \
  redis:7-alpine

# Verify Redis is running
docker exec redis-test redis-cli ping
# Expected response: PONG
```

## Troubleshooting

### Common Issues and Solutions

#### 1. Docker Not Running
```bash
# Error: Cannot connect to the Docker daemon
# Solution: Start Docker Desktop or Docker service
sudo systemctl start docker  # Linux
# Or start Docker Desktop application
```

#### 2. Port Already in Use
```bash
# Error: Port 4566 or 6379 already in use
# Solution: Stop conflicting services
docker ps  # Find conflicting containers
docker stop <container-id>

# Or use different ports in docker-compose.test.yml
```

#### 3. Gradle Permission Denied
```bash
# Error: Permission denied: ./gradlew
# Solution: Make gradlew executable
chmod +x gradlew
```

#### 4. LocalStack Image Pull Fails
```bash
# Error: Unable to pull image
# Solution: Check internet connection and Docker Hub access
docker pull localstack/localstack:2.3
docker pull redis:7-alpine
```

#### 5. Tests Timeout
```bash
# Error: Tests timeout waiting for containers
# Solution: Increase Docker resources or test timeout
# Edit build.gradle and add:
test {
    testLogging.showStandardStreams = true
    timeout = Duration.ofMinutes(10)
}
```

### Log Files and Debugging

#### 1. View Test Logs
```bash
# View detailed test output
./gradlew test --info --stacktrace

# View test reports
open build/reports/tests/test/index.html
```

#### 2. View Container Logs
```bash
# LocalStack logs
docker-compose -f docker-compose.test.yml logs localstack

# Redis logs
docker-compose -f docker-compose.test.yml logs redis
```

#### 3. Debug Container Connectivity
```bash
# Check if containers can communicate
docker exec redis-test redis-cli ping
docker exec localstack-test curl localhost:4566/health
```

## Performance Notes

- **Mockito Tests**: ~5-10 seconds
- **LocalStack Tests**: ~30-60 seconds (includes container startup)
- **First Run**: Longer due to Docker image downloads (~500MB total)
- **Subsequent Runs**: Faster as images are cached

## CI/CD Integration

### GitHub Actions Example
```yaml
name: Tests
on: [push, pull_request]
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - uses: actions/setup-java@v3
        with:
          java-version: '11'
          distribution: 'temurin'
      - name: Run Mockito Tests
        run: ./gradlew test --tests "*LocalTest"
      - name: Run LocalStack Tests
        run: ./gradlew test --tests "*LocalStackUnitTest"
```

## Next Steps

1. **Customize Configuration**: Edit `src/test/resources/application-test.properties`
2. **Add More Tests**: Extend test coverage in the test files
3. **Integration with Real AWS**: Create separate integration test profile for real AWS testing
4. **Monitoring**: Add logging and metrics collection
5. **Performance Testing**: Add load tests for high-volume logging scenarios