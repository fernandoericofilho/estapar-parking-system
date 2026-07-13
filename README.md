# Estapar Parking System

Backend para gerenciamento de estacionamento - Teste Técnico Estapar.

## Stack

- Java 21
- Spring Boot 3.4
- Spring Data JPA
- MySQL 8.0
- Gradle 8.5

## Requisitos

- Docker e Docker Compose
- JDK 21+
- Gradle 8.5+

## Setup

### Opção 1: Com MySQL + Docker (Produção) 🐳

```bash
# 1. Iniciar banco de dados
docker-compose up -d

# 2. Iniciar o simulador (em outro terminal)
docker run -d --network="host" cfontes0estapar/garage-sim:1.0.0

# 3. Build e execução
./gradlew bootRun
```

### Opção 2: Com H2 Database (Desenvolvimento Local) ✅ SEM DOCKER

**Mais rápido e não requer Docker/WSL2:**

```bash
# 1. Build e execução com H2
./gradlew bootRun --args='--spring.profiles.active=h2'
```

Banco H2 em memória (reseta a cada restart):
- Acesso console: http://localhost:3003/h2-console
- URL JDBC: `jdbc:h2:mem:parking_db;MODE=MySQL`
- User: `sa`
- Password: (deixar em branco)

A API estará disponível em `http://localhost:3003` (a porta 3003 é a esperada pelo simulador para o webhook).

## Endpoints

### Webhook
- `POST /webhook` — Recebe eventos (ENTRY, PARKED, EXIT)

### Faturamento
- `GET /revenue?date=2025-01-01&sector=A` — Receita do setor por data

## Arquitetura

```
src/main/java/com/estapar/parking/
├── controller/      # REST Controllers
├── service/         # Business logic
├── domain/          # JPA Entities
├── repository/      # Data access
├── dto/             # Data transfer objects
└── config/          # Spring configuration
```

## Regras de Negócio Implementadas

- ✅ Controle de vagas disponíveis
- ✅ Entrada/saída de veículos
- ✅ Cálculo de receita (primeiros 30 min grátis)
- ✅ Preço dinâmico baseado em ocupação
- ✅ Fechamento de setor em 100% de lotação

## Testes

### Testes Automatizados

```bash
./gradlew test
```

**Cobertura de testes:**
- 39 testes automatizados (todos passando)
- 70% de cobertura de código
- Serviços: 95% de cobertura
- Controladores: 100% de cobertura

Gerar relatório de cobertura:
```bash
./gradlew jacocoTestReport
```

### Testes Manuais - Postman

Uma collection do Postman está disponível para testar a API manualmente:

**Arquivo:** `Estapar-API.postman_collection.json`

#### Como usar:

1. Abra o [Postman](https://www.postman.com/downloads/)
2. Importe o arquivo `Estapar-API.postman_collection.json`
3. Configure as variáveis conforme necessário (base_url, license_plate, etc.)
4. Teste os endpoints:
   - **Configuração:** `GET /garage` — Busca config do simulador
   - **ENTRY:** `POST /webhook` — Entrada de veículo
   - **PARKED:** `POST /webhook` — Veículo estacionado
   - **EXIT:** `POST /webhook` — Saída de veículo
   - **Revenue:** `GET /revenue?date=2025-01-01&sector=A` — Receita por setor e data

**Variáveis pré-configuradas:**
- `base_url`: http://localhost:3003
- `license_plate`: ZUL0001
- `sector`: A
- `entry_time`: 2025-01-01T12:00:00.000Z
- `exit_time`: 2025-01-01T13:00:00.000Z
- `revenue_date`: 2025-01-01
