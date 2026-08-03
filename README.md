# Real-Time Ad Serving Platform

A miniature Google Ads / JioHotstar Ads backend: advertisers create video/image
campaigns with budget + targeting rules, a Spring Boot ad server picks the
best matching ad in real time (location, age, language, device, budget), and
a Python LangGraph + Gemini microservice re-ranks candidates using content
category, user interests and watch history. Impressions/clicks stream through
Kafka into MySQL, and a React dashboard shows live analytics.

## Architecture

```
React Dashboard  ->  Spring Boot API (Campaign / Targeting / Ad Server / Click / Analytics)
                          |            |
                       Redis        Kafka --> Click Stream Consumer --> MySQL
                          |
              Python FastAPI + LangGraph + Gemini (recommendation re-ranking)
```

## Tech stack

- Backend: Spring Boot 3, Spring Security + JWT, Spring Data JPA, Spring Kafka, Spring Data Redis, spring-retry
- Recommendation engine: Python, FastAPI, LangGraph, Gemini (`google-generativeai`) with a deterministic keyword-overlap fallback when no API key is set
- Frontend: React 18, React Router, Tailwind CSS, Recharts, Vite
- Infra: MySQL 8, Redis 7, Kafka (Confluent images), Docker Compose

## DSA concepts implemented

| Concept | Where | Purpose |
|---|---|---|
| Priority Queue | `datastructures/AdRanker.java` | Max-heap top-K ranking of eligible ad candidates by composite score |
| Trie | `datastructures/Trie.java` | Fast interest/keyword matching between campaign targeting and user profile |
| LRU Cache | `datastructures/LRUCache.java` | Caches recent serve-ad decisions per targeting signature |
| Sliding Window (log) | `datastructures/SlidingWindowRateLimiter.java` | Rate limiting on `/serve-ad` and `/click` |
| Sliding Window (counter) | `datastructures/SlidingWindowCounter.java` | Impression velocity tracking for the budget engine |
| HashMap | Used throughout (Redis-backed counters, in-memory caches, aggregation maps) | O(1) lookups |

## System design concepts

Caching (Redis + LRU), message queue (Kafka, decoupling impression/click writes from analytics aggregation), retry (`spring-retry` on the Kafka consumer), event-driven architecture, async processing (`@EnableAsync`, non-blocking Kafka sends, non-blocking recommendation calls with timeout+fallback), and horizontal scaling (stateless JWT auth, Kafka partitions, Redis for shared state across backend instances).

## Project layout

```
ad-serving-platform/
  backend/                  Spring Boot service (port 8080)
  recommendation-service/   Python FastAPI + LangGraph + Gemini (port 8000)
  frontend/                 React + Tailwind dashboard (port 3000 in Docker, 5173 in dev)
  mysql-init/               MySQL schema bootstrap
  docker-compose.yml
```

## Running it

### Option A: Docker Compose (recommended)

```bash
cp .env.example .env
# optionally set GEMINI_API_KEY in .env to enable real Gemini scoring;
# leave blank to use the built-in heuristic fallback
docker compose up --build
```

- Frontend: http://localhost:3000
- Backend API: http://localhost:8080
- Recommendation service: http://localhost:8000/health

### Option B: Run services individually

**Backend** (needs Java 17, Maven, and MySQL/Redis/Kafka reachable):
```bash
cd backend
mvn spring-boot:run
```

**Recommendation service** (needs Python 3.11):
```bash
cd recommendation-service
pip install -r requirements.txt
export GEMINI_API_KEY=your_key   # optional
uvicorn app.main:app --reload --port 8000
```

**Frontend** (needs Node 20):
```bash
cd frontend
npm install
npm run dev
```

## Core flows

**Create + start a campaign**
1. `POST /api/auth/register` -> JWT
2. `POST /api/campaigns` with budget, CPM, targeting (locations/age/languages/devices/interests)
3. `POST /api/campaigns/{id}/media` (multipart upload of image/video)
4. `POST /api/campaigns/{id}/start` -> seeds the budget into Redis and flips status to `ACTIVE`

**Serve an ad**
`GET /api/serve-ad?location=IN&age=24&language=en&device=mobile&contentCategory=sports&interests=cricket&watchHistory=ipl`
- Rate-limits by client key (sliding window)
- Filters active campaigns by targeting rules + remaining budget
- Scores candidates with the priority-queue `AdRanker`
- Optionally re-ranks the top 5 via the Gemini/LangGraph recommendation service (400ms timeout, falls back silently to the deterministic score if unavailable)
- Deducts 1 CPM unit per 1000 impressions via the Redis-backed Budget Engine; auto-stops the campaign when budget hits zero
- Publishes an impression event to Kafka for the analytics pipeline

**Track a click**
`POST /api/click` with `{campaignId, userRef, device, country, city}` — persists synchronously and publishes to Kafka for aggregate stats.

**View analytics**
`GET /api/analytics/campaign/{id}` — impressions, CTR, revenue spent, budget remaining, hourly time series, top devices, top countries/cities. The dashboard polls this every 5s for a near-real-time view.

## Notes / limitations

This is a functional MVP scaffold, not a production-hardened system:
- CTR is a fixed placeholder (2%) rather than a trained model — swap in real historical CTR per campaign/device/geo when available.
- Media files are stored on local disk (`app.upload.dir`) rather than S3/GCS.
- `JWT_SECRET` in `.env.example` is a placeholder — always replace it before any real deployment.
- No horizontal load balancer is included in docker-compose; in production you'd put Nginx/ALB in front of multiple backend replicas (the app is stateless-JWT + Redis/Kafka-backed so it scales horizontally as-is).
- The recommendation service's Gemini call is best-effort: any failure (no key, timeout, bad response) transparently falls back to a deterministic keyword-overlap score so ad serving never blocks on it.
