# Estapar Parking System

Backend para gerenciamento de estacionamento - Teste Técnico Estapar.

## ⚡ Quick Start (Mais Fácil)

### Opção 1: H2 Database (Recomendado - 0 dependências externas)

```bash
# Uma única linha para rodar tudo:
./gradlew bootRun --args='--spring.profiles.active=h2'
```

A app estará em: **http://localhost:3003**

Console H2: **http://localhost:3003/h2-console**
- JDBC URL: `jdbc:h2:mem:parking_db;MODE=MySQL`
- Usuário: `sa`
- Senha: (deixar em branco)

### Opção 2: Docker Compose (MySQL + Docker)

```bash
# Terminal 1: Subir MySQL
docker-compose up

# Terminal 2: Subir app
./gradlew bootRun
```

---

## 📋 Stack

- Java 21
- Spring Boot 3.4
- Spring Data JPA
- MySQL 8.0 ou H2 Database (em memória)
- Gradle 8.5

## ⚠️ Windows - Erro de WSL2?

Se aparecer erro como "The system cannot find the file specified" ao rodar `docker-compose`:

**Solução:** Use H2 Database em vez de Docker (Opção 1 acima)

WSL2 requer configuração adicional no Windows. O H2 funciona imediatamente sem dependências externas.

---

## 📚 Endpoints da API

### Webhook (Recebe eventos do simulador)

**POST** `/webhook`

```json
// ENTRY - Entrada do veículo
{
  "license_plate": "ZUL0001",
  "event_type": "ENTRY",
  "entry_time": "2025-01-01T12:00:00.000Z"
}

// PARKED - Veículo estacionado
{
  "license_plate": "ZUL0001",
  "event_type": "PARKED",
  "lat": -23.561684,
  "lng": -46.655981
}

// EXIT - Saída do veículo
{
  "license_plate": "ZUL0001",
  "event_type": "EXIT",
  "exit_time": "2025-01-01T13:00:00.000Z"
}
```

### Faturamento

**GET** `/revenue?date=2025-01-01&sector=A`

Retorna:
```json
{
  "amount": 30.00,
  "currency": "BRL",
  "timestamp": "2025-01-01T12:00:00.000Z"
}
```

---

## 🧪 Testes Automatizados

### Rodar todos os testes
```bash
./gradlew test
```

**Resultado:**
- ✅ 43 testes
- ✅ 90% de cobertura
- ✅ Tudo passando

### Gerar relatório de cobertura
```bash
./gradlew jacocoTestReport
# Relatório em: build/reports/jacoco/test/html/index.html
```

👉 **Veja [`docs/testing/`](docs/testing/) para documentação completa de testes**

---

## 📮 Postman Collection

Arquivo: [`docs/postman/Estapar-API.postman_collection.json`](docs/postman/Estapar-API.postman_collection.json)

**Como importar:**
1. Abra Postman
2. Clique em **Import**
3. Selecione `docs/postman/Estapar-API.postman_collection.json`
4. Endpoints prontos para testar!

Variáveis pré-configuradas:
- `base_url`: http://localhost:3003
- `license_plate`: ZUL0001
- `sector`: A
- Datas, horários, coordenadas GPS

---

## 🏗️ Arquitetura

### Estrutura de Pacotes

```
src/main/java/com/estapar/parking/
├── controller/                    # REST API
│   ├── WebhookController.java     # Recebe eventos ENTRY/PARKED/EXIT
│   ├── RevenueController.java     # Endpoint de faturamento
│   └── response/
│       └── RevenueResponse.java   # DTO de resposta HTTP
├── service/                       # Lógica de Negócio
│   ├── ParkingService.java        # Fluxo de estacionamento
│   ├── PricingService.java        # Cálculo dinâmico de preços
│   └── RevenueService.java        # Agregação de receita
├── domain/                        # Entidades JPA (Banco de Dados)
│   ├── Sector.java                # Setor com capacidade/ocupação
│   ├── ParkingSpot.java           # Vaga individual
│   └── Vehicle.java               # Registro de veículo
├── repository/                    # Data Access Layer
│   ├── SectorRepository.java
│   ├── ParkingSpotRepository.java
│   └── VehicleRepository.java
├── dto/                           # Data Transfer Objects (entrada)
│   ├── WebhookEventDto.java       # Eventos do simulador
│   └── GarageConfigResponse.java  # Configuração da garagem
├── exception/                     # Tratamento de Erros
│   ├── GlobalExceptionHandler.java # @RestControllerAdvice (global)
│   ├── GarageFullException.java    # Garagem 100% cheia
│   ├── InvalidEventException.java  # Evento inválido
│   └── ResourceNotFoundException.java
├── client/                        # Integração Externa
│   └── GarageSimulatorClient.java # Cliente HTTP do simulador
└── config/                        # Configuração da App
    ├── GarageInitializer.java     # Carrega config do simulador
    └── TestDataInitializer.java   # Popula dados (apenas H2)
```

### Fluxo de Dados

```
Simulador (HTTP)
      ↓
WebhookController (POST /webhook)
      ↓
ParkingService (valida + processa)
      ↓
PricingService (calcula preço dinâmico)
      ↓
Repositories (persiste no banco)
      ↓
RevenueService (agrega receita)
      ↓
Client (HTTP 200/400/409)
```

### Responsabilidades por Pacote

| Pacote | Responsabilidade | Exemplo |
|--------|-----------------|---------|
| **controller** | Expõe endpoints HTTP | POST /webhook, GET /revenue |
| **service** | Lógica de negócio | Validar entrada, calcular preço, agregrar receita |
| **domain** | Modelos de banco de dados | Sector, Vehicle, ParkingSpot (JPA entities) |
| **repository** | Acesso aos dados | Queries SQL via Spring Data JPA |
| **dto** | Objetos de entrada | WebhookEventDto (dados do simulador) |
| **exception** | Erros da aplicação | GlobalExceptionHandler, custom exceptions |
| **client** | Integração externa | Busca configuração inicial do simulador |
| **config** | Setup da aplicação | Inicializa dados, carrega configuração |

---

## 📋 Regras de Negócio Implementadas

### Controle de Vagas
- ✅ Marcar vaga como ocupada na entrada
- ✅ Liberar vaga na saída
- ✅ Impedir entrada quando garagem 100% cheia

### Preço Dinâmico (por ocupação no momento da entrada)
- ✅ Lotação < 25%: **-10%** (desconto)
- ✅ Lotação 25-50%: **0%** (normal)
- ✅ Lotação 50-75%: **+10%** (surcharge)
- ✅ Lotação 75-100%: **+25%** (surcharge)

### Cálculo de Cobrança
- ✅ **Primeiros 30 minutos: GRÁTIS**
- ✅ Após 30 min: tarifa por hora
- ✅ Arredondar para cima qualquer fração de hora

### Lotação de Setores
- ✅ Fechar setor quando atingir **100% ocupação**
- ✅ Reabrir setor quando sair um veículo

### Receita
- ✅ Consultar receita total por setor e data
- ✅ Primeiros 30 min grátis não contam na receita

---

## 🔍 Exemplo de Fluxo Completo

```
1. Veículo ZUL0001 entra às 10:00 → ENTRY
   → Registrado no banco

2. Veículo estacionado na vaga A (-23.56, -46.65) → PARKED
   → Ocupação setor A: 5% (desconto -10%)
   → Preço base: R$ 10,00
   → Preço aplicado: R$ 9,00

3. Veículo sai às 11:00 (60 minutos) → EXIT
   → Tempo grátis: 30 min
   → Tempo cobrado: 30 min = 1 hora
   → Cobrança: R$ 9,00

4. Consultar receita:
   GET /revenue?date=2025-01-01&sector=A
   → amount: R$ 9,00
```

---

## 📝 Comentários de Código

Todos os arquivos têm comentários em **português explicando as regras de negócio**:

- `PricingService.java` — Preço dinâmico e cálculo de cobrança
- `ParkingService.java` — Eventos ENTRY, PARKED, EXIT
- `RevenueService.java` — Consulta de receita

---

## 🚀 Deploy

### Local Development
```bash
./gradlew bootRun --args='--spring.profiles.active=h2'
```

### Production (com MySQL)
```bash
docker-compose up
./gradlew bootRun
```

---

## 💾 Banco de Dados

### H2 (Desenvolvimento)
- Em memória
- Reseta a cada restart
- Sem dependências externas

### MySQL (Produção)
- Persistente
- Requer Docker
- URL: `jdbc:mysql://localhost:3306/parking_db`
- Usuário: `root`
- Senha: `password`

---

## 📊 Cobertura de Testes

| Componente | Cobertura |
|-----------|-----------|
| **Services** | 95% |
| **Controllers** | 100% |
| **Domain** | 59% |
| **Overall** | **90%** |

**Total:** 43 testes, todos passando

---

## 🐛 Troubleshooting

### Erro: "WSL não encontrado" (Windows)
**Solução:** Use H2 em vez de Docker
```bash
./gradlew bootRun --args='--spring.profiles.active=h2'
```

### Erro: "Porta 3003 já em uso"
```bash
# Matar processo na porta 3003
netstat -ano | findstr :3003  # Windows
# ou
lsof -i :3003  # Mac/Linux
```

### Erro: "Banco de dados não conecta"
```bash
# Verificar se MySQL está rodando
docker-compose ps

# Se não, iniciar:
docker-compose up -d
```

---

## 📚 Documentação e Recursos

Toda a documentação está organizada por tópico:

| Pasta | Descrição |
|-------|-----------|
| [`docs/postman/`](docs/postman/) | Collection Postman pré-configurada para testar endpoints |
| [`docs/testing/`](docs/testing/) | Guia de testes, cobertura, QA report |
| [`.claude/skills/`](.claude/skills/) | Skills customizadas disponíveis |
| [`DESAFIO.md`](DESAFIO.md) | Especificação original do teste técnico |

## 🚀 Skills Customizadas Disponíveis

Este projeto pode ser expandido com skills customizadas:

- **kotlin-specialist** — Refatoração para Kotlin com coroutines
- **angular-component** — Dashboard frontend em Angular
- **playwright-cli** — Testes E2E automatizados
- **find-skills** — Descobrir mais skills

👉 Veja [`.claude/skills/SKILLS.md`](.claude/skills/SKILLS.md) para detalhes de como usar.

---

## 📚 Desafio Original

Veja o arquivo `DESAFIO.md` para o enunciado completo do teste técnico Estapar.

---

**Status:** ✅ Implementado e testado

**Última atualização:** 2026-07-13
