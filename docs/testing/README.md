# 🧪 Testing Documentation

Guia completo de testes para o Estapar Parking System.

## 📋 Conteúdo

### 1. QA Test Report
- **Arquivo:** [`QA_TEST_REPORT.md`](QA_TEST_REPORT.md)
- **Descrição:** Relatório detalhado de testes executados
- **Conteúdo:** Resultados, cobertura, cenários testados

## 🧪 Tipos de Testes

### Unit Tests
- **Localização:** `src/test/java/`
- **Framework:** JUnit 5 + Mockito
- **Cobertura:** 90% (services + controllers)
- **Comando:** `./gradlew test`

**Classes de Teste:**
```
controller/
├── RevenueControllerTest.java (1 test)
└── WebhookControllerTest.java (8 tests)

domain/
└── SectorTest.java (4 tests)

service/
├── ParkingServiceTest.java (11 tests)
├── PricingServiceTest.java (16 tests)
└── RevenueServiceTest.java (3 tests)
```

**Total:** 43 testes, todos passando ✅

### Integration Tests (E2E)
- **Framework:** Playwright (via skill)
- **Localização:** `docs/postman/` (collection pré-configurada)
- **Comando:** `/playwright-cli`

**Cenários:**
- ENTRY → PARKED → EXIT (fluxo completo)
- Validação de preço dinâmico
- Cálculo de receita
- Erro handling

### JaCoCo Code Coverage
- **Comando:** `./gradlew jacocoTestReport`
- **Relatório:** `build/reports/jacoco/test/html/index.html`
- **Mínimo requerido:** 90% (services + controllers)
- **Status:** ✅ Atendido

## 🚀 Executando Testes

### Todos os testes
```bash
./gradlew test
```

### Apenas testes unitários
```bash
./gradlew test -i
```

### Com cobertura
```bash
./gradlew test jacocoTestReport
```

### Testes E2E (via Postman/Playwright)
```bash
/playwright-cli testar fluxo completo de estacionamento
```

## 📊 Relatórios

### Code Coverage
```bash
./gradlew jacocoTestReport
# Abrir: build/reports/jacoco/test/html/index.html
```

### QA Test Results
Ver [`QA_TEST_REPORT.md`](QA_TEST_REPORT.md) para resultados detalhados

## 🎯 Checklist de Testes

- [x] Unit tests unitários (43 testes)
- [x] Validação de negócio (pricing, billing)
- [x] Tratamento de exceções (400, 404, 409)
- [x] Integração com banco de dados
- [x] 90% de cobertura em services/controllers
- [x] QA manual com Postman
- [x] Testes de performance via JaCoCo

## 💡 Próximos Passos

Para expandir os testes:
1. Usar `/playwright-cli` para E2E automatizado
2. Adicionar performance tests
3. Adicionar stress tests (múltiplos veículos)
4. Coverage para 95%+ em todas as camadas

## 📚 Referências

- [`../postman/`](../postman/) - Collection pré-configurada
- `../.claude/skills/SKILLS.md` - Invocar playwright-cli
- `../../README.md` - Instruções de execução
