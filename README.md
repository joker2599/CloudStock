# CloudStock

Sistema de Gestión de Inventario y Pedidos. API REST con Java 21, Spring Boot 3.5, Spring Cloud Gateway, PostgreSQL, JWT, Apache Kafka y Resilience4j.

## Arquitectura

```
Cliente
  -> API Gateway (:8080)
       -> auth-service (:8081)        autenticación JWT
       -> product-service (:8082)     catálogo de productos
       -> inventory-service (:8083)   existencias y reservas
       -> order-service (:8084)       clientes y pedidos
```

Cada servicio tiene su propia base PostgreSQL. Kafka propaga eventos de productos, reservas e inventario. El descuento de stock se hace con una actualización condicional (`quantity >= solicitado`) dentro de una transacción, y cada pedido tiene una reserva idempotente para evitar descuentos duplicados.

## Requisitos

- Java 21
- Maven 3.9+
- Docker y Docker Compose

## Ejecución con Docker Compose

```bash
docker compose up --build
```

La API queda disponible en `http://localhost:18080`. El puerto 18080 evita conflictos si 8080 ya está ocupado en el equipo. Dentro de Docker, el gateway sigue escuchando en 8080.

## Usuarios de prueba

| Usuario | Contraseña | Rol |
|---|---|---|
| admin | Admin123! | ADMIN |
| user | User123! | USER |

## Autenticación

```bash
curl -X POST http://localhost:18080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"admin\",\"password\":\"Admin123!\"}"
```

Use el token en el encabezado `Authorization: Bearer <token>`.

## Endpoints principales

| Método | Endpoint | Rol |
|---|---|---|
| POST | `/api/auth/login` | Público |
| POST | `/api/productos` | ADMIN |
| GET | `/api/productos` | ADMIN, USER |
| GET | `/api/productos/{id}` | ADMIN, USER |
| PUT | `/api/productos/{id}` | ADMIN |
| DELETE | `/api/productos/{id}` | ADMIN |
| POST | `/api/clientes` | ADMIN |
| GET | `/api/clientes/{id}` | ADMIN, USER |
| PUT | `/api/clientes/{id}` | ADMIN |
| GET | `/api/clientes/{id}/pedidos` | ADMIN, USER |
| POST | `/api/pedidos` | ADMIN, USER |
| GET | `/api/pedidos/{id}` | ADMIN, USER |
| GET | `/api/inventario/{productoId}` | ADMIN, USER |

### Crear producto

```json
{
  "sku": "SKU-100",
  "nombre": "Hub USB",
  "descripcion": "Hub 4 puertos",
  "precio": 45900,
  "stockInicial": 12
}
```

### Crear pedido

```json
{
  "clienteId": 1,
  "items": [
    { "productoId": 1, "cantidad": 2 },
    { "productoId": 2, "cantidad": 1 }
  ]
}
```

El pedido calcula el total, valida inventario y descuenta existencias al confirmarse.

## Documentación OpenAPI

- Gateway / productos: `http://localhost:8082/swagger-ui.html`
- Inventario: `http://localhost:8083/swagger-ui.html`
- Pedidos: `http://localhost:8084/swagger-ui.html`
- Auth: `http://localhost:8081/swagger-ui.html`

## Pruebas

```bash
mvn test
```

Incluye pruebas unitarias con JUnit 5 y Mockito, pruebas de concurrencia de inventario y pruebas de integración con Testcontainers. Estas últimas se omiten si Docker no está disponible.

## Ejecución local sin contenedores de aplicación

1. Levante PostgreSQL y Kafka (`docker compose up postgres kafka`).
2. Cree las bases `auth_db`, `product_db`, `inventory_db` y `order_db`.
3. Ejecute cada módulo:

```bash
mvn -pl auth-service spring-boot:run
mvn -pl inventory-service spring-boot:run
mvn -pl product-service spring-boot:run
mvn -pl order-service spring-boot:run
mvn -pl api-gateway spring-boot:run
```
