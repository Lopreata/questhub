# QuestHub — Instalação em outra máquina

Sistema de missões e recompensas com dois microsserviços Quarkus, dois bancos PostgreSQL e um frontend estático.

| Parte | Porta | Observação |
|---|---|---|
| Frontend | 3000 | HTML/JS puro, servido por qualquer servidor estático |
| `usuarios` | 8081 | Cadastro, login (JWT), perfil, pontuação e ranking |
| `missoes` | 8082 | CRUD de missões, conclusão e histórico |
| PostgreSQL de usuários | 5433 | Container Docker, banco `questhub_usuarios` |
| PostgreSQL de missões | 5434 | Container Docker, banco `questhub_missoes` |

## 1. Pré-requisitos

| Item | Versão | Como conferir |
|---|---|---|
| JDK (não basta o JRE) | 21 ou superior | `java -version` e `javac -version` |
| Docker com Compose | qualquer atual | `docker compose version` |
| Python 3 | 3.8 ou superior | `python3 --version` (só para servir o frontend) |
| Internet | — | O primeiro build baixa o Maven e as dependências (algumas centenas de MB) |

O Maven **não** precisa ser instalado: cada serviço traz o Maven Wrapper (`mvnw`).

Instalação no Ubuntu/Debian:

```bash
sudo apt install -y openjdk-21-jdk python3
```

Para o Docker, siga https://docs.docker.com/engine/install/ (ou instale o Docker Desktop).

## 2. Extrair o projeto

```bash
unzip questhub.zip -d ~/Documentos
cd ~/Documentos/questhub
```

Se o `unzip` não preservar a permissão de execução:

```bash
chmod +x run.sh usuarios/mvnw missoes/mvnw
```

## 3. Subir os bancos de dados

Abra o Docker (no Docker Desktop, deixe-o iniciado) e rode:

```bash
docker compose up -d
docker compose ps
```

Os dois containers (`questhub-usuarios-db` e `questhub-missoes-db`) devem aparecer como `running`.

## 3.1. Chave JWT (obrigatório se você clonou do Git)

A chave privada (`usuarios/src/main/resources/privateKey.pem`) **não é versionada**. Se o arquivo não existir, gere o par de chaves antes de compilar. Este passo é desnecessário se você usou o `.zip`, que já traz a chave.

```bash
ls usuarios/src/main/resources/privateKey.pem || {
  openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out usuarios/src/main/resources/privateKey.pem
  openssl rsa -pubout -in usuarios/src/main/resources/privateKey.pem -out usuarios/src/main/resources/publicKey.pem
  cp usuarios/src/main/resources/publicKey.pem missoes/src/main/resources/publicKey.pem
}
```

Sem a chave privada, o `usuarios` não sobe ou não consegue gerar o token no login. As chaves públicas dos dois serviços precisam ser idênticas.

## 4. Compilar os serviços

```bash
cd usuarios && ./mvnw clean package -DskipTests && cd ..
cd missoes  && ./mvnw clean package -DskipTests && cd ..
```

O primeiro build demora alguns minutos. O final esperado é `BUILD SUCCESS` em cada um.

## 5. Executar

### Opção A: tudo de uma vez (Linux/macOS)

```bash
./run.sh
```

Sobe os bancos, os dois serviços em modo dev e o frontend. Ctrl+C encerra tudo. Em modo dev o Hibernate **recria as tabelas do zero** a cada início, então os dados não persistem.

### Opção B: manual, em 3 terminais (mantém os dados)

```bash
cd usuarios && java -jar target/quarkus-app/quarkus-run.jar
```

```bash
cd missoes && java -jar target/quarkus-app/quarkus-run.jar
```

```bash
cd frontend && python3 -m http.server 3000
```

No Windows, use `mvnw.cmd` no lugar de `./mvnw` e rode a opção B no PowerShell ou no CMD.

## 6. Testar

1. Abra http://localhost:3000, clique em **Criar conta** e cadastre um usuário.
2. Crie uma missão em **+ Nova missão** e clique em **Concluir**. Os pontos aparecem no painel e no ranking.
3. Concluir a mesma missão de novo é bloqueado (erro 409).

Verificação rápida pela linha de comando:

```bash
curl localhost:8081/q/health/ready
curl localhost:8082/q/health/ready
```

Os dois devem responder `"status": "UP"`. As métricas ficam em `/q/metrics` de cada serviço, e o Swagger (apenas em modo dev) em `/q/swagger-ui`.

## 7. Configuração

Arquivos: `usuarios/src/main/resources/application.properties` e `missoes/src/main/resources/application.properties`.

| Variável | Padrão | Função |
|---|---|---|
| `INTERNAL_KEY` | `dev-internal-key` | Chave compartilhada nas chamadas de `missoes` para `usuarios`. Use o mesmo valor nos dois serviços |
| `USUARIOS_URL` | `http://localhost:8081` | Endereço do MS Usuários visto pelo MS Missões |

Para rodar em outro host, ajuste também as URLs de banco (`quarkus.datasource.jdbc.url`), a origem liberada no CORS (`quarkus.http.cors.origins`) e as constantes `USUARIOS` e `MISSOES` no início de `frontend/app.js`.

## 8. Problemas comuns

| Sintoma | Causa e solução |
|---|---|
| `release version 21 not supported` no build | Só o JRE está instalado. Instale o `openjdk-21-jdk` |
| `Cannot connect to the Docker daemon` | O Docker não está rodando. Inicie o Docker (ou o Docker Desktop) e repita o passo 3 |
| `Port 8081 seems to be in use` | Já existe um serviço nessa porta. Feche-o com `ss -ltnp \| grep 8081` para achar o processo |
| `Address already in use` no frontend | Outro servidor está na porta 3000. Feche-o ou use outra porta e ajuste o CORS |
| Tela mostra "Serviço indisponível" | Os backends não estão rodando ou ainda estão subindo. Confira os `/q/health/ready` |
| 503 ao concluir missão | O MS Usuários está fora do ar. Suba-o e tente de novo; a conclusão é desfeita automaticamente |

## 9. Encerrar

Pare os processos `java` e o `python3` (Ctrl+C em cada terminal) e rode:

```bash
docker compose down
```

Os dados ficam nos volumes do Docker. Para apagá-los também, use `docker compose down -v`.

## 10. Segurança

O projeto inclui um par de chaves JWT de desenvolvimento (`usuarios/src/main/resources/privateKey.pem` e `publicKey.pem`, esta última copiada para `missoes`). Para qualquer uso fora de testes, gere um novo par, troque `INTERNAL_KEY` e as senhas dos bancos, e não publique a chave privada em repositório público:

```bash
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out usuarios/src/main/resources/privateKey.pem
openssl rsa -pubout -in usuarios/src/main/resources/privateKey.pem -out usuarios/src/main/resources/publicKey.pem
cp usuarios/src/main/resources/publicKey.pem missoes/src/main/resources/publicKey.pem
```

Depois de trocar as chaves, recompile os dois serviços.

## 11. Tecnologias

Java 21, Quarkus 3.40, PostgreSQL 16, Hibernate ORM com Panache, RESTEasy Reactive, SmallRye JWT, REST Client, SmallRye Fault Tolerance, SmallRye Health, Micrometer (Prometheus) e Lombok.
