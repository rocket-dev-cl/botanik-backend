# Changelog

Registro de cambios relevantes de la API de Botanik.
Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).

## [3.0.0] — Entrega 3

Primera versión de la API.

### Agregado
- Proyecto Spring Boot 4.1 con Java 21, MySQL 8 y `docker-compose.yml` para
  levantar la base.
- Modelo de datos: usuario, boleta, detalle de boleta, producto, categoría,
  subcategoría, etiqueta, región, comuna y token de renovación.
- Carga inicial con los datos que el frontend tenía en la entrega 2.
- CRUD de productos, categorías, usuarios y boletas bajo `/api/v1`.
- Lógica de negocio: stock con bloqueo pesimista, precios congelados en la boleta,
  cupones calculados en el servidor, cancelación que repone stock, protección del
  último administrador.
- Autenticación con Spring Security y JWT: login, registro, renovación con
  rotación y detección de reutilización, cierre de sesión.
- Autorización por rol en dos capas: reglas por ruta y `@PreAuthorize`.
- Validaciones con Bean Validation, incluidas las propias de RUN y correo.
- Manejo global de errores con una respuesta JSON uniforme.
- Documentación con Swagger UI y colección de Postman.
- Pruebas unitarias con JUnit y Mockito, y de integración con MockMvc y H2.
