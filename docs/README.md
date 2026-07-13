# 📚 Documentação & Recursos

Esta pasta contém recursos auxiliares para o projeto Estapar Parking System.

## 📋 Conteúdo

### 📮 Postman Collection
- **Pasta:** `postman/`
- **Arquivo:** `Estapar-API.postman_collection.json`
- **Descrição:** Endpoints da API pré-configurados para teste
- **Como usar:** Importar em Postman para testar todos os endpoints

**Endpoints inclusos:**
- `POST /webhook` - Receber eventos ENTRY/PARKED/EXIT
- `GET /revenue` - Consultar faturamento por setor e data

### 🚀 Skills
- **Pasta:** `skills/` (ver também `.claude/skills/`)
- **Descrição:** Documentação de skills customizadas disponíveis
- **Conteúdo:** Guia de invocação e casos de uso

## 🗂️ Estrutura

```
docs/
├── README.md          (este arquivo)
├── postman/
│   └── Estapar-API.postman_collection.json
└── skills/
    └── (referência para .claude/skills/)
```

## 🔗 Referências Rápidas

- **README principal:** Veja `../README.md`
- **Skills:** Veja `../.claude/skills/SKILLS.md`
- **Especificação:** Veja `../DESAFIO.md`
- **Testes:** Veja `../src/test/`
