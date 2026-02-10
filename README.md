# Travel Signals

- This is a project showing a SAM Flight price tracking application with AWS Lambda, DynamoDB, and Redis.

- This project only shows the lambda functions, DynamoDB schema, and Redis key values. 
- To complete it, it requires an EventBridge that triggers the IngestHandler. 

## Prerequisite
- To run the functions locally you will need to have Docker installed

## Project Structure

```
travel-signals/
├── api-service/          # GET /price API (reads from Redis → DynamoDB)
├── ingest-service/       # Ingests prices from EventBridge → DynamoDB + Redis
├── shared-infra/
│   ├── template.yaml     # DynamoDB table definition
│   └── shared-lib/       # Shared Java library (Redis + DynamoDB clients)
└── docker-compose.yaml   # Local Redis for development
```

---


## Local Development Setup

### 1. Start Redis with Docker Compose

```bash
# Start Redis in background
docker compose up -d

# Check if Redis is running
docker compose ps
```

### 2. Stop Redis

```bash
docker compose down
```

---

## Docker Commands Reference

### Docker Compose

```bash
# Start all services (detached)
docker compose up -d

# View running containers
docker compose ps

# View logs
docker compose logs -f redis

# Stop all services
docker compose down

# Stop and remove volumes
docker compose down -v
```

### Docker Exec (access Redis CLI)

```bash
# Open Redis CLI
redis-cli

# in case you don't have redis-cli installed
docker exec -it $(docker ps -qf "ancestor=redis:7") redis-cli

# Check a specific key
docker exec -it $(docker ps -qf "ancestor=redis:7") redis-cli GET "price:JFK:LHR"
```

### Docker Run (standalone Redis)

```bash
# Run Redis without docker-compose
docker run -d --name redis-local -p 6379:6379 redis:7

# Stop and remove
docker stop redis-local && docker rm redis-local
```

---

## Testing Redis Locally

### Connect to Redis CLI

```bash
docker exec -it $(docker ps -qf "ancestor=redis:7") redis-cli
```

### Common Redis Commands

```bash
# Test connection
PING
# → PONG

# Set a test price
SET price:JFK:LHR '{"price":499.99,"currency":"USD","timestamp":1707480000}'

# Get the price
GET price:JFK:LHR

# Set with TTL (1 hour = 3600 seconds)
SETEX price:JFK:LHR 3600 '{"price":499.99,"currency":"USD","timestamp":1707480000}'

# Check TTL remaining
TTL price:JFK:LHR

# List all price keys
KEYS price:*

# Delete a key
DEL price:JFK:LHR

# Clear all keys (use with caution!)
FLUSHALL
```

---

## Testing Lambda Services Locally

### Prerequisites

```bash
# Build shared library first
cd shared-infra/shared-lib && mvn clean install && cd ../..

# Build services
cd api-service && sam build && cd ..
cd ingest-service && sam build && cd ..
```

### Test API Service (GetPriceHandler)

```bash
cd api-service

# Start local API Gateway
sam local start-api --env-vars env.json

# In another terminal, call the API
curl "http://localhost:3000/price?origin=JFK&destination=LHR"
```

Create `api-service/env.json` for local environment variables:
```json
{
  "GetPriceFunction": {
    "REDIS_HOST": "host.docker.internal",
    "REDIS_PORT": "6379",
    "DYNAMODB_TABLE_NAME": "FlightPrices"
  }
}
```

### Test Ingest Service (IngestHandler)

```bash
cd ingest-service

# Invoke with test event
sam local invoke IngestPricesFunction -e events/event_ingest.json --env-vars env.json
```

Create `ingest-service/env.json`:
```json
{
  "IngestPricesFunction": {
    "REDIS_HOST": "host.docker.internal",
    "REDIS_PORT": "6379",
    "DYNAMODB_TABLE_NAME": "FlightPrices"
  }
}
```

### Test Event Files

**api-service/events/event_get_price.json:**
```json
{
  "resource": "/price",
  "path": "/price",
  "httpMethod": "GET",
  "queryStringParameters": {
    "origin": "JFK",
    "destination": "LHR"
  }
}
```

**ingest-service/events/event_ingest.json:**
```json
{
  "version": "0",
  "detail-type": "FlightPriceScraped",
  "source": "travel-signals.scraper",
  "detail": {
    "origin": "JFK",
    "destination": "LHR",
    "price": 512.99,
    "currency": "USD",
    "timestamp": 1707480000
  }
}
```

---

## End-to-End Local Test

1. **Start Redis:**
   ```bash
   docker compose up -d
   ```

2. **Ingest a price:**
   ```bash
   cd ingest-service
   sam local invoke IngestPricesFunction -e events/event_ingest.json --env-vars env.json
   ```

3. **Verify in Redis:**
   ```bash
   docker exec -it $(docker ps -qf "ancestor=redis:7") redis-cli GET "price:JFK:LHR"
   ```

4. **Query via API:**
   ```bash
   cd api-service
   sam local start-api --env-vars env.json
   # In another terminal:
   curl "http://localhost:3000/price?origin=JFK&destination=LHR"
   ```

---

## Troubleshooting

See [TROUBLESHOOTING.md](./TROUBLESHOOTING.md) for common issues and solutions.

