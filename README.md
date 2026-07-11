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

### 1. Iniciar banco de dados

```bash
docker-compose up -d
```

### 2. Iniciar o simulador (em outro terminal)

```bash
docker run -d --network="host" cfontes0estapar/garage-sim:1.0.0
```

### 3. Build e execução

```bash
./gradlew bootRun
```

A API estará disponível em `http://localhost:8080`.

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

```bash
./gradlew test
```
