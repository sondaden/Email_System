#!/bin/bash

echo "=========================================="
echo "   📧 Email System - Starting All Services"
echo "=========================================="

# Check if Docker is running
if ! docker info > /dev/null 2>&1; then
    echo "❌ Docker is not running. Please start Docker first."
    exit 1
fi

# Build and start all services
echo ""
echo "🔨 Building and starting services..."
docker-compose up --build -d

# Wait for services to be ready
echo ""
echo "⏳ Waiting for services to start..."
sleep 10

# Check service status
echo ""
echo "📊 Service Status:"
echo "----------------------------------------"
docker-compose ps

echo ""
echo "=========================================="
echo "   ✅ Email System Started Successfully!"
echo "=========================================="
echo ""
echo "🌐 Access the application:"
echo "   - Frontend:  http://localhost:5173"
echo "   - Backend:   http://localhost:8080/api"
echo "   - AI Service: http://localhost:8000"
echo "   - Swagger UI: http://localhost:8080/api/swagger-ui.html"
echo ""
echo "📝 Test Accounts:"
echo "   - john@example.com / password123"
echo "   - jane@example.com / password123"
echo ""
echo "🛑 To stop: docker-compose down"
echo "📋 To view logs: docker-compose logs -f"
echo ""
