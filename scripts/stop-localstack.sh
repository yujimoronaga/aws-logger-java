#!/bin/bash

# Stop LocalStack Environment Script
# This script stops and cleans up LocalStack and Redis containers

set -e  # Exit on any error

echo "🛑 Stopping LocalStack environment..."

# Stop containers
echo "   Stopping containers..."
docker-compose -f docker-compose.test.yml down

# Optional: Remove volumes (uncomment if you want to clean up data)
# echo "   Removing volumes..."
# docker-compose -f docker-compose.test.yml down -v

# Optional: Remove images (uncomment if you want to free up space)
# echo "   Removing images..."
# docker rmi localstack/localstack:2.3 redis:7-alpine 2>/dev/null || true

echo "✅ LocalStack environment stopped"

# Show remaining containers (should be empty for this project)
REMAINING=$(docker-compose -f docker-compose.test.yml ps -q)
if [ -n "$REMAINING" ]; then
    echo "⚠️  Warning: Some containers are still running:"
    docker-compose -f docker-compose.test.yml ps
else
    echo "✅ All containers stopped successfully"
fi

echo ""
echo "📝 Environment cleanup complete!"
echo ""
echo "🔄 To restart LocalStack:"
echo "   ./scripts/setup-localstack.sh"