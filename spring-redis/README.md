# Spring Redis Learning Project

Educational project focused on Redis features with Spring Boot 3.3.4 and Java 21.

## Learning Path
1. Basic CRUD with RedisTemplate
2. Caching Layer
3. Spring Session
4. Redisson Advanced Features
5. Leaderboards + Geo
6. Observability

## How to Run

```bash
docker compose up -d
mvn spring-boot:run
```

Access:
- App: http://localhost:8080
- RedisInsight: http://localhost:5544
- Grafana: http://localhost:3000
- Prometheus: http://localhost:9090
- pgAdmin: http://localhost:8085
```

http://localhost:5540   ← Main RedisInsight
http://localhost:3000   ← Grafana (already works)
http://localhost:8085   ← pgAdmin
- Prometheus: http://localhost:9090