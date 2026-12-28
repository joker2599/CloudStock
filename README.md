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


