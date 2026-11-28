# Botanik API

API REST de la tienda Botanik, hecha con **Spring Boot** y **MySQL**. Entrega el
catálogo, gestiona usuarios y boletas, y protege el acceso con **Spring Security y
JWT** según el perfil del usuario.

El frontend en React vive en [`botanik`](https://github.com/rocket-dev-cl/botanik).

## Tecnologías

| | |
|---|---|
| Lenguaje | Java 21 |
| Framework | Spring Boot 4.1 (Web MVC, Data JPA, Security, Validation) |
| Base de datos | MySQL 8 (H2 en memoria solo para las pruebas) |
| Seguridad | Spring Security + JWT firmado con HMAC-SHA256 (jjwt), contraseñas con BCrypt |
| Documentación | springdoc-openapi (Swagger UI) |
| Pruebas | JUnit 5, Mockito, MockMvc |
| Construcción | Maven (incluido como `mvnw`, no hace falta instalarlo) |

## Cómo ejecutarlo

### 1. Base de datos

La API necesita un MySQL en `localhost:3306`. Hay dos opciones.

**Con Docker** (crea el contenedor con usuario `root` y clave `botanik`):

```
docker compose up -d --wait
```

`--wait` espera a que MySQL acepte conexiones: la primera vez tarda unos segundos en
crear la base, y si la API arranca antes falla con «Communications link failure».

**Con un MySQL ya instalado**: no hace falta crear la base, la API la crea sola en
el primer arranque. Solo hay que indicar el usuario y la clave si no son `root` y
`botanik`:

```
set DB_USUARIO=root
set DB_CLAVE=tu-clave
```

### 2. API

```
mvnw spring-boot:run        (en Windows)
./mvnw spring-boot:run      (en macOS o Linux)
```

En el primer arranque, Hibernate crea las tablas y `CargaInicial` las llena con el
catálogo (46 productos), 8 usuarios, 12 boletas y las 16 regiones con sus 346
comunas. En los arranques siguientes no se repite.

| | |
|---|---|
| API | `http://localhost:8080/api/v1` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI (JSON) | `http://localhost:8080/v3/api-docs` |

### Probar la API con Swagger

Swagger está configurado para usarse sin Postman:

1. **Autenticacion → POST /auth/login**: el desplegable *Examples* trae el login del
   administrador, del vendedor, del cliente y uno con contraseña incorrecta. Elegir uno y
   **Execute**.
2. **El token queda aplicado solo.** Un `responseInterceptor` (`config/SwaggerUiConfig`) toma
   el `tokenAcceso` de la respuesta y lo carga en *Authorize*; el candado se cierra y todas
   las solicitudes siguientes van con `Authorization: Bearer`. Sobrevive a recargar la
   página; ejecutar **logout** lo borra.
3. **Cada endpoint trae ejemplos listos**, también los de error (400, 401, 403, 404, 409).
   Los que modifican datos se encadenan: crear `PL-900`, ponerlo en oferta y eliminarlo;
   comprar y luego cambiar el estado de `ORD-1013`.
4. Para ver los permisos, ejecutar el login del vendedor y repetir una consulta: lo que no
   le corresponde responde 403.

### 3. Pruebas

```
mvnw test
```

No necesitan MySQL: usan H2 en memoria.

### Cuentas de prueba

Todas con la contraseña `botanik123`.

| Perfil | Correo |
|---|---|
| Administrador | `camila.rojas@profesor.duoc.cl` |
| Vendedor | `v.cortes@duoc.cl` |
| Cliente | `josefa.navarro@gmail.com` |

### Variables de entorno

| Variable | Por defecto | Para qué |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/botanik?...` | Conexión a MySQL |
| `DB_USUARIO` / `DB_CLAVE` | `root` / `botanik` | Credenciales de MySQL |
| `JWT_SECRETO` | uno de desarrollo | Clave HMAC en Base64 (mínimo 256 bits) |
| `CORS_ORIGENES` | `http://localhost:5173,...` | Orígenes del frontend permitidos |
| `COOKIE_SEGURA` | `false` | `true` en producción, con HTTPS |
| `PUERTO` | `8080` | Puerto de la API |

## Arquitectura

```
src/main/java/cl/botanik/
├── controlador/    Reciben la solicitud HTTP, validan el DTO y responden JSON
├── servicio/       Reglas de negocio y transacciones
├── repositorio/    Acceso a MySQL con Spring Data JPA
├── modelo/         Entidades JPA (= tablas) y enums
├── dto/            Lo que entra y sale por la API, separado de las entidades
├── seguridad/      JWT: generación, verificación y filtro
├── config/         Spring Security, CORS, Swagger y carga inicial de datos
├── excepcion/      Excepciones de negocio y manejador global de errores
└── validacion/     Validaciones propias: RUN con dígito verificador y dominios de correo
```

Cada capa solo conoce a la de abajo. Un controlador nunca usa un repositorio.

### Modelo de datos

Parte de la propuesta del Anexo 1 (`USUARIO`, `BOLETA`, `DETALLE_BOLETA`,
`PRODUCTO`, `CATEGORIA`) y la completa con la taxonomía y la geografía que ya
usaba el frontend.

```
region 1──* comuna 1──* usuario 0..1──* boleta 1──* detalle_boleta *──0..1 producto
                  └───────────────────────────* boleta                       │
categoria 1──* subcategoria 1──* producto *──* etiqueta (producto_etiqueta)  │
categoria 1──* etiqueta                         producto 1──* producto_imagen
usuario 1──* token_renovacion
```

- **La boleta congela sus líneas.** Cada `detalle_boleta` copia código, nombre y precio
  del momento de la venta. Si después se edita o se elimina el producto, la boleta
  sigue mostrando lo que se cobró.
- **La boleta puede no tener usuario** (línea punteada del Anexo 1): se puede comprar
  como invitado. Por eso guarda también el nombre y el correo del cliente.
- **El usuario guarda solo la comuna.** La región se deduce de ella, así no puede
  quedar una combinación imposible.
- **El precio es `DECIMAL(12,2)`** (`BigDecimal` en Java), no `double`: el dinero no
  admite errores de redondeo.

### Endpoints

Todas las rutas están versionadas bajo `/api/v1`. El detalle completo, con ejemplos,
está en Swagger UI.

| Método | Ruta | Acceso |
|---|---|---|
| POST | `/auth/login` · `/auth/registro` · `/auth/renovar` · `/auth/logout` | Público |
| GET | `/auth/yo` | Con sesión |
| GET | `/productos` · `/productos/{codigo}` | Público |
| GET | `/productos/criticos` | Administrador, vendedor |
| POST · PUT · DELETE | `/productos` · `/productos/{codigo}` | Administrador |
| GET | `/categorias` · `/categorias/{id}` · `/etiquetas` · `/regiones` | Público |
| POST · PUT · DELETE | `/categorias` · `/categorias/{id}` | Administrador |
| POST | `/boletas` | Público (con o sin sesión) |
| GET | `/boletas` · `/boletas/{numero}` · `/boletas/estados` | Administrador, vendedor |
| PATCH | `/boletas/{numero}/estado` | Administrador |
| GET · POST | `/usuarios` | Administrador |
| GET · PUT | `/usuarios/{run}` | Administrador o el propio usuario |
| DELETE | `/usuarios/{run}` | Administrador |
| GET | `/usuarios/{run}/boletas` | Administrador o el propio usuario |

### Seguridad

- **Dos tokens.** El de acceso es un JWT de 15 minutos que viaja en la cabecera
  `Authorization: Bearer`. El servidor no lo guarda: lo verifica con la firma. El de
  renovación dura 7 días, viaja en una cookie `httpOnly`, `SameSite=Strict`, limitada
  a `/api/v1/auth`. En la base se guarda solo su hash SHA-256.
- **Rotación.** Cada renovación invalida el token usado y entrega uno nuevo. Si alguien
  presenta uno ya usado, se interpreta como robo y se cierran todas las sesiones del
  usuario. Hay un margen de 10 segundos para dos pestañas que renuevan a la vez.
- **Dos capas de autorización.** En `SeguridadConfig`, por ruta y método HTTP. En los
  controladores, `@PreAuthorize` para las reglas que dependen del dato («el propio
  usuario»).
- **401 y 403 en JSON.** `401` cuando no se sabe quién es (sin token, vencido o
  falso), `403` cuando se sabe pero su perfil no alcanza. Un token inválido se rechaza
  incluso en rutas públicas.
- **Contraseñas con BCrypt.** Nunca salen de la API, ni siquiera el hash. El login
  responde lo mismo si el correo no existe o si la contraseña es incorrecta.
- **El servidor calcula el dinero.** El checkout envía solo código y cantidad; precio,
  descuento y total se calculan con los datos de la base.

### Errores

Todos los errores tienen la misma forma, armada por `ManejadorErrores`
(`@RestControllerAdvice`):

```json
{
  "estado": 400,
  "error": "Bad Request",
  "mensaje": "Revisa los datos ingresados.",
  "errores": { "nombre": "Ingresa el nombre del producto." },
  "ruta": "/api/v1/productos",
  "fecha": "2026-11-12T22:55:41Z"
}
```

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos (Bean Validation) o regla de negocio incumplida |
| 401 | Sin sesión, token vencido o credenciales incorrectas |
| 403 | El perfil no tiene permiso |
| 404 | El recurso no existe |
| 409 | Choca con los datos: código repetido, stock insuficiente, categoría con productos |

## Pruebas

36 pruebas, todas en verde con `mvnw test`.

| Clase | Tipo | Qué cubre |
|---|---|---|
| `ValidadorRunTest` | Unitaria | Dígito verificador, formatos inválidos |
| `CuponTest` | Unitaria | Descuento por porcentaje y por monto con mínimo |
| `JwtServicioTest` | Unitaria | Firma, token alterado, otra clave, vencimiento |
| `BoletaServicioTest` | Unitaria (Mockito) | Precio de oferta congelado, stock, cupón, cancelación |
| `ProductoServicioTest` | Unitaria (Mockito) | Código duplicado, oferta mayor al precio, subcategoría ajena |
| `UsuarioServicioTest` | Unitaria (Mockito) | Registro siempre como cliente, último administrador |
| `SeguridadIntegracionTest` | Integración (MockMvc + H2) | CRUD, 401/403 por rol, rotación del token |

La colección `postman/Botanik API.postman_collection.json` tiene las mismas pruebas
para hacerlas a mano: el login guarda el token en una variable y las demás lo usan.

## Convención de mensajes de commit

[Conventional Commits](https://www.conventionalcommits.org/es/):
`<tipo>(<área>): <qué se hizo>`, con `feat`, `fix`, `refactor`, `test`, `docs` y
`chore`. Ramas `feat/`, `fix/`, `docs/`, `chore/`, integradas por Pull Request.
