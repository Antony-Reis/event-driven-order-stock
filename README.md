# Event-Driven Order & Stock Microservices

Arquitetura de microsserviços orientada a eventos para gerenciamento de **Pedidos (`orders`)** e **Catálogo/Estoque (`stock`)**, projetada para garantir **consistência eventual confiável**, **leitura desacoplada de baixa latência** e **proteção contra condições de corrida** sem acoplamento HTTP síncrono entre serviços.

---

## Sumário

- [Visão Geral da Arquitetura](#visão-geral-da-arquitetura)
- [Modelagem de Dados e Contratos](#modelagem-de-dados-e-contratos)
- [Padrões e Decisões Arquiteturais](#padrões-e-decisões-arquiteturais)
- [Stack Tecnológica](#stack-tecnológica)
- [Endpoints Principais](#endpoints-principais)
- [Como Executar Localmente](#como-executar-localmente)
- [Testes Automatizados](#testes-automatizados)
- [Estrutura do Repositório](#estrutura-do-repositório)

---

## Visão Geral da Arquitetura

O sistema é composto por dois microsserviços independentes seguindo o padrão **Database per Service**, comunicando-se exclusivamente de forma assíncrona via **Debezium CDC + Apache Kafka**.

### System Design

![Diagrama de Arquitetura - System Design](./docs/v4.png)

### Fluxo Principal

1. **Sincronização de Catálogo (`stock` → `orders`):**
   - Operações de criação, atualização e desativação (soft delete) em produtos e estoques são persistidas no `stock_db` junto a um registro na coleção `outbox` dentro da mesma transação ACID do MongoDB.
   - O **Debezium Connect** captura os eventos da coleção `outbox` via Change Streams (`MongoEventRouter`) e os publica nos tópicos Kafka `product` e `stock` com o tipo de evento no header `eventType`.
   - O serviço `orders` consome esses eventos usando **Factory + Strategy**, atualiza suas réplicas locais (`products_replica` e `stock_replica`) e invalida proativamente o cache no **Redis**.

2. **Ciclo de Vida do Pedido (`orders` → `stock`):**
   - Um pedido nasce como `pending` após validar a disponibilidade na réplica local (sem chamada síncrona ao `stock`).
   - O cliente tem uma **janela de 3 horas** para confirmar o pedido (`PATCH /orders/{id}/confirm`).
   - Na confirmação, o `orders` atualiza o status para `confirmed`, decrementa a réplica local, grava o evento `order_confirmed` na coleção `outbox` (tudo na mesma transação) e invalida o cache no Redis.
   - O Debezium publica o evento no tópico `order`. O serviço `stock` consome o evento, garante **idempotência** via coleção `processed_events` (TTL de 7 dias) e executa um **update atômico condicional** (`quantity >= requested`) no MongoDB para evitar estoque negativo sob concorrência.

---

## Modelagem de Dados e Contratos

### Diagrama de Coleções / Entidades

![Modelagem de Dados](./docs/tables_v5.png)

### Documentação Técnica & Contratos

| Documento | Descrição | Acesso |
| :--- | :--- | :--- |
| **System Design** | Visão macro da arquitetura e fluxo de dados | [`docs/v4.png`](./docs/v4.png) |
| **Modelagem de Dados** | Estrutura das coleções de `orders_db` e `stock_db` | [`docs/tables_v5.png`](./docs/tables_v5.png) |
| **Contrato HTTP — Orders** | Especificação dos endpoints REST do serviço de pedidos | [`docs/contrato-orders.html`](./docs/contrato-orders.html) |
| **Contrato HTTP — Stock** | Especificação dos endpoints REST do serviço de produtos/estoque | [`docs/contrato-stock.html`](./docs/contrato-stock.html) |
| **Contrato de Eventos Kafka** | Tópicos, headers, envelopes Outbox e payloads | [`docs/contrato-kafka.html`](./docs/contrato-kafka.html) |
| **ADR / Notas de Arquitetura** *(opcional)* | Espaço reservado para decisões arquiteturais detalhadas | `docs/adr.md` *(em breve)* |

### Capturas de Tela / Demonstração

<!-- Substitua os caminhos abaixo pelos seus prints (Swagger UI, execução no Insomnia/Postman, logs do Kafka/Debezium) -->
<!--
![Swagger UI - Orders](./docs/prints/swagger-orders.png)
![Fluxo de Eventos no Kafka](./docs/prints/kafka-flow.png)
-->

> **Swagger UI em tempo de execução:**
> - **Orders Service:** `http://localhost:8080/swagger-ui.html`
> - **Stock Service:** `http://localhost:8081/swagger-ui.html`

---

## Padrões e Decisões Arquiteturais

- **Database per Service (MongoDB Replica Set):** `orders_db` e `stock_db` isolados, configurados com `--replSet rs0` para habilitar transações multi-documento (`@Transactional` + `MongoTransactionManager`) e Change Streams.
- **Transactional Outbox + CDC (Debezium):** elimina o problema de *dual write* entre banco de dados e broker de mensageria.
- **CQRS / Local Read Replicas:** consultas de catálogo (`GET /stocks`) e busca full-text em português (`@TextIndexed`) acontecem diretamente no `orders`, desacoplando disponibilidade e latência de leitura.
- **Cache-Aside com Índice Reverso (Redis):** cache de leitura em `stock:{stockId}` (TTL de 5 min) pareado com `product_stock:{productId}` para permitir invalidação precisa quando um produto é alterado ou inativado.
- **Atomic Conditional Update + Idempotência:** baixa de estoque executada atomicamente (`Criteria.where("_id").is(stockId).and("quantity").gte(qty)`) dentro da mesma transação do registro em `processed_events` (índice TTL de 7 dias), impedindo processamento duplicado mesmo em cenário concorrente.
- **Factory + Strategy Patterns:** roteamento extensível de eventos Kafka no `orders` (`EventHandlerFactory` + implementações de `ProductEventHandler` e `StockEventHandler`).

---

## Stack Tecnológica

| Camada | Tecnologia |
| :--- | :--- |
| **Linguagem & Framework** | Java 21, Spring Boot 4.2.0 (WebMVC, Data MongoDB, Data Redis, Kafka) |
| **Bancos de Dados** | MongoDB 7 (Replica Set `rs0`) |
| **Cache** | Redis 7 (Alpine) |
| **Mensageria & CDC** | Apache Kafka 3.8.0 (KRaft — sem ZooKeeper), Debezium Connect 2.7.3 |
| **Documentação de API** | Springdoc OpenAPI / Swagger UI 3.0.0 |
| **Testes** | JUnit 5, Mockito, Spring Boot Test |
| **Infraestrutura** | Docker (multi-stage builds com Eclipse Temurin 21) e Docker Compose |

---

## Endpoints Principais

### Orders Service (`http://localhost:8080`)

| Método | Rota | Descrição |
| :--- | :--- | :--- |
| `POST` | `/orders` | Cria pedido com status `pending` validando réplica local de estoque |
| `GET` | `/orders` | Lista pedidos paginados |
| `GET` | `/orders/{id}` | Busca pedido por ID |
| `PUT` | `/orders/{id}` | Atualiza status do pedido |
| `PATCH` | `/orders/{id}/confirm` | Confirma pedido (janela de 3h) e publica `order_confirmed` via Outbox |
| `PATCH` | `/orders/{id}/cancel` | Cancela pedido ainda não confirmado |
| `DELETE` | `/orders/{id}` | Cancela pedido (atalho semântico) |
| `GET` | `/stocks` | Lista estoques enriquecidos com dados do produto (paginado) |
| `GET` | `/stocks/{id}` | Busca estoque + produto por ID (Cache-Aside no Redis) |
| `GET` | `/stocks/search?name=...` | Busca full-text em português nos produtos replicados |

### Stock Service (`http://localhost:8081`)

| Método | Rota | Descrição |
| :--- | :--- | :--- |
| `POST` / `GET` / `PUT` / `DELETE` | `/products` e `/products/{id}` | CRUD completo de produtos (soft delete + Outbox `product_*`) |
| `POST` / `GET` / `PUT` / `DELETE` | `/stocks` e `/stocks/{id}` | CRUD completo de estoques (1:1 por produto, soft delete + Outbox `stock_*`) |

---

## Como Executar Localmente

### Pré-requisitos

- Docker e Docker Compose
- *(Opcional, para rodar fora do Docker)* JDK 21+

### 1. Configurar variáveis de ambiente

```bash
cp .env-example .env
```

> Caso altere as senhas padrão (`change_me`) no `.env`, atualize também a string de conexão em `orders/debezium-config.json` e `stock/debezium-config.json`.

### 2. Subir a infraestrutura e os microsserviços

```bash
docker compose up --build -d
```

Aguarde os healthchecks dos dois bancos MongoDB (`orders_db` e `stock_db`) iniciarem o Replica Set `rs0` e o Debezium Connect ficar disponível na porta `8083`.

### 3. Registrar os conectores Debezium (CDC)

```bash
curl -X POST http://localhost:8083/connectors \
  -H "Content-Type: application/json" \
  -d @orders/debezium-config.json

curl -X POST http://localhost:8083/connectors \
  -H "Content-Type: application/json" \
  -d @stock/debezium-config.json
```

Verifique se ambos estão ativos (`RUNNING`):

```bash
curl http://localhost:8083/connectors?expand=status
```

---

## Testes Automatizados

Para executar a suíte de testes unitários de cada microsserviço:

```bash
# Serviço Orders
cd orders && ./mvnw test

# Serviço Stock
cd stock && ./mvnw test
```

---

## Estrutura do Repositório

```text
event-driven-order-stock/
├── docker-compose.yaml          # Orquestração completa (MongoDB x2, Redis, Kafka, Debezium, APIs)
├── .env-example                 # Modelo de variáveis de ambiente
├── docs/                        # Diagramas de System Design, modelagem e contratos HTML
│   ├── v4.png
│   ├── tables_v5.png
│   ├── contrato-orders.html
│   ├── contrato-stock.html
│   └── contrato-kafka.html
├── orders/                      # Microsserviço de Pedidos e Consultas (porta 8080)
│   ├── Dockerfile
│   ├── debezium-config.json
│   └── src/
└── stock/                       # Microsserviço de Produtos e Estoque (porta 8081)
    ├── Dockerfile
    ├── debezium-config.json
    └── src/
```
