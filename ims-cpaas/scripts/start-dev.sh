#!/bin/bash
set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"

echo "================================"
echo " IMS CPaaS - Local Dev Startup"
echo "================================"

# Step 1: Start infrastructure
echo ""
echo "[1/4] Starting infrastructure (PostgreSQL, Redis, Kafka, Eureka)..."
cd "$PROJECT_DIR"
docker compose up -d postgres redis kafka eureka

echo "Waiting for infrastructure to be healthy..."
sleep 5

# Step 2: Build services
echo ""
echo "[2/4] Building services with Maven..."
cd "$PROJECT_DIR"

SERVICES=("api-gateway" "auth" "ims-adapter" "sms" "voice" "number")

for svc in "${SERVICES[@]}"; do
  echo "  Building $svc..."
  cd "$PROJECT_DIR/services/$svc"
  mvn package -DskipTests -q -T 4
done

# Step 3: Start services
echo ""
echo "[3/4] Starting services..."

# Create logs directory
mkdir -p "$PROJECT_DIR/services/ims-adapter/logs"

# Auth Service (port 8081)
echo "  Starting auth-service on port 8081..."
cd "$PROJECT_DIR/services/auth"
SPRING_PROFILES_ACTIVE=dev \
DB_URL=jdbc:postgresql://localhost:5432/imscpaas_auth \
DB_USERNAME=postgres \
DB_PASSWORD=postgres \
EUREKA_ENABLED=false \
nohup java -jar target/auth-1.0.0-SNAPSHOT.jar > "$PROJECT_DIR/logs/auth.log" 2>&1 &
echo $! > "$PROJECT_DIR/.pid-auth"
echo "    PID: $(cat "$PROJECT_DIR/.pid-auth")"

# IMS Adapter (port 8082)
echo "  Starting ims-adapter on port 8082..."
cd "$PROJECT_DIR/services/ims-adapter"
SERVER_PORT=8082 \
SPRING_PROFILES_ACTIVE=dev \
EUREKA_URL= \
NO_HSS=true \
nohup java -jar target/ims-adapter-1.0.0.jar \
  --server.port=8082 \
  --eureka.client.enabled=false \
  --ims.network.discovery.type=static \
  > "$PROJECT_DIR/logs/ims-adapter.log" 2>&1 &
echo $! > "$PROJECT_DIR/.pid-ims-adapter"
echo "    PID: $(cat "$PROJECT_DIR/.pid-ims-adapter")"

# SMS Service (port 8083)
echo "  Starting sms-service on port 8083..."
cd "$PROJECT_DIR/services/sms"
SPRING_PROFILES_ACTIVE=dev \
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/sms_service \
SPRING_DATASOURCE_USERNAME=sms_user \
SPRING_DATASOURCE_PASSWORD=sms_pass \
EUREKA_SERVER_URL= \
SERVER_PORT=8083 \
nohup java -jar target/sms-1.0.0-SNAPSHOT.jar \
  --server.port=8083 \
  --eureka.client.enabled=false \
  > "$PROJECT_DIR/logs/sms.log" 2>&1 &
echo $! > "$PROJECT_DIR/.pid-sms"
echo "    PID: $(cat "$PROJECT_DIR/.pid-sms")"

# Voice Service (port 8085)
# Number Management Service (port 8084)
echo "  Starting number-service on port 8084..."
cd "$PROJECT_DIR/services/number"
SPRING_PROFILES_ACTIVE=dev \
DB_URL=jdbc:h2:mem:number_service \
EUREKA_ENABLED=false \
SERVER_PORT=8084 \
nohup java -jar target/number-service-1.0.0-SNAPSHOT.jar \
  --server.port=8084 \
  --eureka.client.enabled=false \
  > "$PROJECT_DIR/logs/number.log" 2>&1 &
echo $! > "$PROJECT_DIR/.pid-number"
echo "    PID: $(cat "$PROJECT_DIR/.pid-number")"

echo "  Starting voice-service on port 8085..."
cd "$PROJECT_DIR/services/voice"
SPRING_PROFILES_ACTIVE=local \
DATASOURCE_URL=jdbc:postgresql://localhost:5432/tcpaas_voice \
DATASOURCE_USERNAME=tcpaas \
DATASOURCE_PASSWORD=tcpaas123 \
EUREKA_SERVER_URL= \
SERVER_PORT=8085 \
nohup java -jar target/voice-1.0.0-SNAPSHOT.jar \
  --server.port=8085 \
  --eureka.client.enabled=false \
  > "$PROJECT_DIR/logs/voice.log" 2>&1 &
echo $! > "$PROJECT_DIR/.pid-voice"
echo "    PID: $(cat "$PROJECT_DIR/.pid-voice")"

# API Gateway (port 8080)
echo "  Starting api-gateway on port 8080..."
cd "$PROJECT_DIR/services/api-gateway"
SPRING_PROFILES_ACTIVE=dev \
EUREKA_SERVER_URL= \
SERVER_PORT=8080 \
nohup java -jar target/api-gateway-1.0.0-SNAPSHOT.jar \
  --server.port=8080 \
  --eureka.client.enabled=false \
  --eureka.client.register-with-eureka=false \
  --eureka.client.fetch-registry=false \
  > "$PROJECT_DIR/logs/api-gateway.log" 2>&1 &
echo $! > "$PROJECT_DIR/.pid-api-gateway"
echo "    PID: $(cat "$PROJECT_DIR/.pid-api-gateway")"

# Step 4: Start frontend
echo ""
echo "[4/4] Starting Next.js frontend on port 3000..."
cd "$PROJECT_DIR/frontend"
npm install --silent 2>/dev/null
nohup npm run dev > "$PROJECT_DIR/logs/frontend.log" 2>&1 &
echo $! > "$PROJECT_DIR/.pid-frontend"
echo "    PID: $(cat "$PROJECT_DIR/.pid-frontend")"

echo ""
echo "================================"
echo " Startup Complete!"
echo "================================"
echo ""
echo " Services:"
echo "   API Gateway:  http://localhost:8080"
echo "   Auth:         http://localhost:8081"
echo "   IMS Adapter:  http://localhost:8082"
echo "   SMS:          http://localhost:8083"
echo "   Number:       http://localhost:8084"
echo "   Voice:        http://localhost:8085"
echo "   Frontend:     http://localhost:3000"
echo "   Eureka:       http://localhost:8761"
echo ""
echo " Logs: $PROJECT_DIR/logs/"
echo ""
echo " To stop: pkill -F $PROJECT_DIR/.pid-* 2>/dev/null"
