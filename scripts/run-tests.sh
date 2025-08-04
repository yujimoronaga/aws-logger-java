#!/bin/bash

# Test Runner Script for AWS Logger
# This script provides easy commands to run different types of tests

set -e  # Exit on any error

# Colors for output
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

show_help() {
    echo "AWS Logger Test Runner"
    echo ""
    echo "Usage: $0 [OPTION]"
    echo ""
    echo "Options:"
    echo "  mockito     Run Mockito-based unit tests (fast)"
    echo "  localstack  Run LocalStack-based unit tests (slow, requires Docker)"
    echo "  all         Run all unit tests"
    echo "  setup       Setup LocalStack environment"
    echo "  cleanup     Stop LocalStack environment"
    echo "  help        Show this help message"
    echo ""
    echo "Examples:"
    echo "  $0 mockito              # Quick unit tests"
    echo "  $0 localstack           # Container-based unit tests"
    echo "  $0 all                  # All tests"
    echo "  $0 setup && $0 all      # Setup environment and run all tests"
}

run_mockito_tests() {
    echo -e "${BLUE}🧪 Running Mockito-based unit tests...${NC}"
    echo "   These tests use in-memory mocks and run quickly"
    echo ""
    
    ./gradlew test --tests "AwsLoggerLocalTest" --console=plain
    
    if [ $? -eq 0 ]; then
        echo -e "${GREEN}✅ Mockito tests passed!${NC}"
    else
        echo -e "${RED}❌ Mockito tests failed!${NC}"
        exit 1
    fi
}

run_localstack_tests() {
    echo -e "${BLUE}🐳 Running LocalStack-based unit tests...${NC}"
    echo "   These tests use containerized mocks (LocalStack + Redis)"
    echo ""
    
    # Check if Docker is running
    if ! docker info &> /dev/null; then
        echo -e "${RED}❌ Docker is not running. Please start Docker first.${NC}"
        echo "   Or run: $0 setup"
        exit 1
    fi
    
    ./gradlew test --tests "AwsLoggerLocalStackUnitTest" --console=plain
    
    if [ $? -eq 0 ]; then
        echo -e "${GREEN}✅ LocalStack tests passed!${NC}"
    else
        echo -e "${RED}❌ LocalStack tests failed!${NC}"
        echo ""
        echo "Troubleshooting tips:"
        echo "1. Check if containers are running: docker-compose -f docker-compose.test.yml ps"
        echo "2. View container logs: docker-compose -f docker-compose.test.yml logs"
        echo "3. Restart environment: $0 cleanup && $0 setup"
        exit 1
    fi
}

run_all_tests() {
    echo -e "${BLUE}🧪 Running all unit tests...${NC}"
    echo ""
    
    echo -e "${YELLOW}📝 Test Plan:${NC}"
    echo "   1. Mockito-based unit tests (fast)"
    echo "   2. LocalStack-based unit tests (slow)"
    echo ""
    
    # Run Mockito tests first (they're faster)
    run_mockito_tests
    echo ""
    
    # Run LocalStack tests
    run_localstack_tests
    echo ""
    
    echo -e "${GREEN}🎉 All tests passed successfully!${NC}"
}

setup_environment() {
    echo -e "${BLUE}🚀 Setting up LocalStack environment...${NC}"
    ./scripts/setup-localstack.sh
}

cleanup_environment() {
    echo -e "${BLUE}🛑 Cleaning up LocalStack environment...${NC}"
    ./scripts/stop-localstack.sh
}

# Check if gradlew exists and is executable
if [ ! -f "./gradlew" ]; then
    echo -e "${RED}❌ gradlew not found. Are you in the project root directory?${NC}"
    exit 1
fi

if [ ! -x "./gradlew" ]; then
    echo -e "${YELLOW}⚠️  Making gradlew executable...${NC}"
    chmod +x ./gradlew
fi

# Parse command line argument
case "${1:-help}" in
    "mockito")
        run_mockito_tests
        ;;
    "localstack")
        run_localstack_tests
        ;;
    "all")
        run_all_tests
        ;;
    "setup")
        setup_environment
        ;;
    "cleanup")
        cleanup_environment
        ;;
    "help"|*)
        show_help
        ;;
esac