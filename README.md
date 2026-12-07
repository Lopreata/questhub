# QuestHub — Sistema de Missões e Recompensas

Dois microsserviços Quarkus (Java 21) que se comunicam via REST Client, mais um frontend estático.

| Parte | Porta | Banco |
|---|---|---|
| frontend | 3000 | — |
| usuarios | 8081 | localhost:5433 |
| missoes | 8082 | localhost:5434 |

Passo a passo completo de instalação: [INSTALACAO.md](INSTALACAO.md).

## Rodar

Pré-requisitos: JDK 21, Docker e Python 3. O Maven não precisa ser instalado (cada serviço traz o `mvnw`).

A chave privada JWT não é versionada. Se `usuarios/src/main/resources/privateKey.pem` não existir, gere o par de chaves (passo 3.1 do [INSTALACAO.md](INSTALACAO.md)).

Tudo de uma vez (Linux/macOS):

```bash
./run.sh
```

Ou manualmente, cada comando em um terminal:

```bash
docker compose up -d
```

```bash
cd usuarios && ./mvnw quarkus:dev
```

```bash
cd missoes && ./mvnw quarkus:dev
```

```bash
cd frontend && python3 -m http.server 3000
```

Depois abra http://localhost:3000.

## Fluxo de teste pela API

```bash
curl -X POST localhost:8081/usuarios -H 'Content-Type: application/json' -d '{"nome":"Ana","email":"ana@x.com","senha":"123456"}'
TOKEN=$(curl -s -X POST localhost:8081/auth/login -H 'Content-Type: application/json' -d '{"email":"ana@x.com","senha":"123456"}' | jq -r .token)
curl -X POST localhost:8082/missoes -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{"titulo":"Estudar 1h","descricao":"Foco","recompensa":50}'
curl -X POST localhost:8082/missoes/1/concluir -H "Authorization: Bearer $TOKEN"
curl localhost:8081/ranking -H "Authorization: Bearer $TOKEN"
```

Health: `/q/health` · Métricas: `/q/metrics` (`questhub_acessos_total`, `questhub_missoes_concluidas_total`, `questhub_logins_total`) · Swagger (dev): `/q/swagger-ui`
