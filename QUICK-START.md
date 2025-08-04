# 🚀 Quick Start Guide

Get up and running with AWS Logger in under 5 minutes!

## Prerequisites ✅

- Java 11+ installed
- Docker installed and running (for LocalStack tests)

## 1. Build the Project

```bash
./gradlew build
```

## 2. Run the Hello World Application

```bash
./gradlew run
```

Expected output:
```
Initializing AWS Logger...
Connecting to AWS ElastiCache...
AWS Logger initialization complete
Hello World
Log sent to Redis ElastiCache
```

## 3. Run Unit Tests

### Option A: Quick Tests (Mockito)
```bash
# Fast unit tests with mocked dependencies
./scripts/run-tests.sh mockito
```

### Option B: Realistic Tests (LocalStack)
```bash
# Setup LocalStack environment (one-time)
./scripts/run-tests.sh setup

# Run LocalStack-based unit tests
./scripts/run-tests.sh localstack
```

### Option C: All Tests
```bash
# Run all unit tests
./scripts/run-tests.sh all
```

## 4. Cleanup (Optional)

```bash
# Stop LocalStack containers
./scripts/run-tests.sh cleanup
```

## Troubleshooting 🔧

### Common Issues:

**Permission denied on scripts:**
```bash
chmod +x scripts/*.sh
```

**Docker not running:**
```bash
# Start Docker Desktop or Docker service
sudo systemctl start docker  # Linux
```

**Gradle wrapper not executable:**
```bash
chmod +x gradlew
```

## What's Next? 📚

- Read [SETUP-AND-RUN.md](SETUP-AND-RUN.md) for detailed instructions
- Read [README-tests.md](README-tests.md) for test documentation
- Explore the source code in `src/main/java/com/example/`
- Check test examples in `src/test/java/com/example/`

## Script Reference 📋

| Command | Description |
|---------|-------------|
| `./scripts/run-tests.sh mockito` | Fast unit tests |
| `./scripts/run-tests.sh localstack` | Container-based unit tests |
| `./scripts/run-tests.sh all` | All unit tests |
| `./scripts/run-tests.sh setup` | Setup LocalStack environment |
| `./scripts/run-tests.sh cleanup` | Stop LocalStack containers |

That's it! You're ready to go! 🎉