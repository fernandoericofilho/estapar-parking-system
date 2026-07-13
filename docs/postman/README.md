# 📮 Postman Collection

Coleção de endpoints pré-configurada para testar a API Estapar Parking System.

## 📥 Como Importar

1. **Abra Postman**
2. Clique em **Import**
3. Selecione o arquivo `Estapar-API.postman_collection.json`
4. Os endpoints estarão prontos para uso

## 🎯 Endpoints Disponíveis

### Webhook (Receber eventos do simulador)
**POST** `/webhook`

**Eventos suportados:**
- `ENTRY` - Veículo entra na garagem
- `PARKED` - Veículo estacionado em uma vaga
- `EXIT` - Veículo sai da garagem

### Faturamento
**GET** `/revenue?date=YYYY-MM-DD&sector=SECTOR`

Retorna a receita total de um setor em uma data específica.

## 🔧 Variáveis Pré-configuradas

- `base_url` → `http://localhost:3003`
- `license_plate` → `ZUL0001`
- `sector` → `A`
- Datas, horários, coordenadas GPS

## 🚀 Exemplo de Teste

1. **Enviar ENTRY:**
   ```json
   {
     "license_plate": "ZUL0001",
     "event_type": "ENTRY",
     "entry_time": "2026-07-13T10:00:00.000Z"
   }
   ```

2. **Enviar PARKED:**
   ```json
   {
     "license_plate": "ZUL0001",
     "event_type": "PARKED",
     "lat": -23.561684,
     "lng": -46.655981
   }
   ```

3. **Enviar EXIT:**
   ```json
   {
     "license_plate": "ZUL0001",
     "event_type": "EXIT",
     "exit_time": "2026-07-13T11:00:00.000Z"
   }
   ```

4. **Consultar Receita:**
   ```
   GET /revenue?date=2026-07-13&sector=A
   ```

## 📊 Respostas Esperadas

### Sucesso (200)
```json
{
  "timestamp": "2026-07-13T12:00:00",
  "status": 200,
  "error": "OK",
  "message": ""
}
```

### Erro - Garagem Cheia (409)
```json
{
  "timestamp": "2026-07-13T12:00:00",
  "status": 409,
  "error": "Conflict",
  "message": "Garage is at full capacity"
}
```

### Erro - Evento Inválido (400)
```json
{
  "timestamp": "2026-07-13T12:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Invalid event type: UNKNOWN"
}
```

## 💡 Dicas

- Sempre manter a aplicação rodando: `./gradlew bootRun --args='--spring.profiles.active=h2'`
- Consultar receita após EXIT para validar a cobrança
- Testar com múltiplos veículos para verificar pricing dinâmico
