# QuestHub — Sistema de Missões e Recompensas

Dois microsserviços Quarkus (Java 21) que se comunicam via REST Client.

| Serviço | Porta | Banco |
|---|---|---|
| usuarios | 8081 | localhost:5433 |
| missoes  | 8082 | localhost:5434 |

## Rodar
```bash
docker compose up -d                       # dois PostgreSQL (db-usuarios e db-missoes)
cd usuarios && mvn quarkus:dev     # terminal 1
cd missoes  && mvn quarkus:dev     # terminal 2
```

## Fluxo de teste
```bash
curl -X POST localhost:8081/usuarios -H 'Content-Type: application/json' -d '{"nome":"Ana","email":"ana@x.com","senha":"123456"}'
TOKEN=$(curl -s -X POST localhost:8081/auth/login -H 'Content-Type: application/json' -d '{"email":"ana@x.com","senha":"123456"}' | jq -r .token)
curl -X POST localhost:8082/missoes -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{"titulo":"Estudar 1h","descricao":"Foco","recompensa":50}'
curl -X POST localhost:8082/missoes/1/concluir -H "Authorization: Bearer $TOKEN"
curl localhost:8081/ranking -H "Authorization: Bearer $TOKEN"
```

Health: `/q/health` · Métricas: `/q/metrics` (`questhub_acessos_total`, `questhub_missoes_concluidas_total`, `questhub_logins_total`) · Swagger (dev): `/q/swagger-ui`
