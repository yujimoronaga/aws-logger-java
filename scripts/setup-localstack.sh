#!/bin/bash

# LocalStack Setup Script for AWS Logger Testing
# This script sets up LocalStack and Redis containers for unit testing

set -e  # Exit on any error

echo "🚀 Setting up LocalStack environment for AWS Logger testing..."

# Check prerequisites
echo "📋 Checking prerequisites..."

# Check Docker
if ! command -v docker &> /dev/null; then
    echo "❌ Docker is not installed. Please install Docker first."
    echo "   Visit: https://docs.docker.com/get-docker/"
    exit 1
fi

# Check if Docker is running
if ! docker info &> /dev/null; then
    echo "❌ Docker is not running. Please start Docker."
    exit 1
fi

echo "✅ Docker is installed and running"

# Check Docker Compose
if ! command -v docker-compose &> /dev/null; then
    echo "❌ Docker Compose is not installed. Please install Docker Compose."
    exit 1
fi

echo "✅ Docker Compose is available"

# Check available disk space (need at least 1GB)
AVAILABLE_SPACE=$(df . | tail -1 | awk '{print $4}')
if [ "$AVAILABLE_SPACE" -lt 1048576 ]; then  # 1GB in KB
    echo "⚠️  Warning: Less than 1GB disk space available. LocalStack images require ~500MB."
    read -p "Do you want to continue? (y/N): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
fi

# Pull required Docker images
echo "📥 Pulling required Docker images..."
echo "   This may take a few minutes on first run..."

docker pull localstack/localstack:2.3
docker pull redis:7-alpine

echo "✅ Docker images pulled successfully"

# Start containers using docker-compose
echo "🐳 Starting LocalStack and Redis containers..."

docker-compose -f docker-compose.test.yml up -d

# Wait for containers to be ready
echo "⏳ Waiting for containers to be ready..."

# Wait for LocalStack
echo "   Waiting for LocalStack..."
LOCALSTACK_READY=0
for i in {1..30}; do
    if curl -s http://localhost:4566/health | grep -q "elasticache"; then
        LOCALSTACK_READY=1
        break
    fi
    echo "   LocalStack not ready yet... (attempt $i/30)"
    sleep 2
done

if [ $LOCALSTACK_READY -eq 0 ]; then
    echo "❌ LocalStack failed to start within 60 seconds"
    docker-compose -f docker-compose.test.yml logs localstack
    exit 1
fi

echo "✅ LocalStack is ready"

# Wait for Redis
echo "   Waiting for Redis..."
REDIS_READY=0
for i in {1..15}; do
    if docker exec redis-test redis-cli ping 2>/dev/null | grep -q "PONG"; then
        REDIS_READY=1
        break
    fi
    echo "   Redis not ready yet... (attempt $i/15)"
    sleep 1
done

if [ $REDIS_READY -eq 0 ]; then
    echo "❌ Redis failed to start within 15 seconds"
    docker-compose -f docker-compose.test.yml logs redis
    exit 1
fi

echo "✅ Redis is ready"

# Verify setup
echo "🔍 Verifying setup..."

# Check LocalStack health
HEALTH_CHECK=$(curl -s http://localhost:4566/health)
echo "   LocalStack health: $HEALTH_CHECK"

# Check Redis connectivity
REDIS_PING=$(docker exec redis-test redis-cli ping)
echo "   Redis ping: $REDIS_PING"

# Show running containers
echo "📊 Container status:"
docker-compose -f docker-compose.test.yml ps

echo ""
echo "🎉 LocalStack environment is ready!"
echo ""
echo "📝 Next steps:"
echo "   1. Run unit tests: ./gradlew test --tests \"AwsLoggerLocalStackUnitTest\""
echo "   2. Run all tests: ./gradlew test"
echo "   3. Stop containers: ./scripts/stop-localstack.sh"
echo ""
echo "🔗 Useful endpoints:"
echo "   - LocalStack: http://localhost:4566"
echo "   - Redis: localhost:6379"
echo ""
echo "📚 View logs:"
echo "   - LocalStack: docker-compose -f docker-compose.test.yml logs localstack"
echo "   - Redis: docker-compose -f docker-compose.test.yml logs redis"