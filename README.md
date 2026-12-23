# MS-Seguros

[![CI](https://github.com/Home-Rent-Solution/MS-Seguros/actions/workflows/ci.yml/badge.svg)](https://github.com/Home-Rent-Solution/MS-Seguros/actions/workflows/ci.yml)

Microservicio de **seguros de estadía** de [Home Rent Solution](https://github.com/Home-Rent-Solution). Un inquilino puede contratar un seguro para una de sus reservas desde "Mis reservas" en el [frontend](https://github.com/HomeRentSolutionII/homerentsolution-web). El precio depende del plan y de las noches de la reserva.

## Planes

| Plan | Cobertura | Precio |
|---|---|---|
| Básico (`basico`) | $500.000 | $3.000 por noche |
| Premium (`premium`) | $1.500.000 | $7.000 por noche |

Los planes están definidos en el servicio (`PlanSeguro`): el cliente solo elige cuál, nunca la cobertura ni el precio.

## Reglas de negocio

- Solo el **inquilino dueño de la reserva** puede asegurarla. MS-Seguros le reenvía a MS-Reservas las cabeceras de la sesión (`X-Usuario-Rol` y `X-Usuario-Correo`), y MS-Reservas responde 403 si la reserva es de otro inquilino.
- Solo se aseguran reservas **Pendientes**: el seguro se paga con Webpay junto con la reserva, porque MS-Pagos suma su precio al cobro.
- **Un seguro por reserva** (restricción única en `id_reserva`).
- **Precio = noches × precio por noche del plan.** Las noches se calculan con las fechas de la reserva en MS-Reservas.

## Endpoints

Base: `/api/v1/seguros`, a través del API Gateway (`http://localhost:8090`).

| Método | Ruta | Quién puede | Qué hace |
|---|---|---|---|
| GET | `/planes` | Cualquiera | Planes con su cobertura y precio por noche |
| POST | `/` | Inquilino | Contrata un plan para una de sus reservas |
| GET | `/mis-seguros` | Inquilino | Seguros de sus reservas |
| GET | `/` | Administrador | Todos los seguros |
| GET | `/{id}` | Administrador | Un seguro por su id |
| GET | `/reserva/{id}` | Administrador | El seguro de una reserva (lista vacía si no tiene) |
| GET | `/tipo/{tipo}` y `/tipo/ordenado/{tipo}` | Administrador | Seguros de un plan (el segundo, ordenados por cobertura) |
| PUT | `/{id}` | Administrador | Cambia el plan y recalcula cobertura y precio |
| DELETE | `/{id}` | Administrador | Elimina un seguro |

También hay una versión con enlaces HATEOAS en `/api/v2/seguros` (listar y buscar por id).

Ejemplo para contratar:

```http
POST /api/v1/seguros
Authorization: Bearer <token de un inquilino>
Content-Type: application/json

{ "idReserva": 1, "tipo": "premium" }
```

Respuesta (201), para una reserva de 31 noches:

```json
{ "idSeguro": 2, "tipo": "premium", "cobertura": 1500000.0, "noches": 31, "precio": 217000.0, "idReserva": 1 }
```

Si no se cumple una regla, responde **400** con el motivo, por ejemplo `{"mensaje": "Esta reserva ya tiene un seguro"}` o `{"mensaje": "Solo puedes asegurar tus propias reservas"}`.

## Modelo de datos

Base `db_seguros`, tabla `seguros`:

| Columna | Tipo | Notas |
|---|---|---|
| `id_seguro` | BIGINT | Clave primaria, autoincremental |
| `tipo` | VARCHAR | `basico` o `premium` |
| `cobertura` | DOUBLE | Monto máximo cubierto, según el plan |
| `noches` | INT | Noches de la reserva al contratar |
| `precio` | DOUBLE | noches × precio por noche del plan |
| `id_reserva` | BIGINT | Id de la reserva en MS-Reservas; único |

## Comunicación con otros servicios (OpenFeign)

| Servicio | Para qué |
|---|---|
| MS-Reservas (:8084) | Validar que la reserva exista, sea del inquilino y esté vigente; obtener sus fechas; listar las reservas del inquilino para "mis seguros" |

## Cómo levantarlo

Requisitos: **Java 25** y **MySQL** (usuario `root` sin contraseña, o la URL en `SPRING_DATASOURCE_URL`).

```powershell
.\mvnw.cmd spring-boot:run
```

- Puerto: **8089**.
- Crea la base `db_seguros` si no existe y la primera vez carga un seguro de ejemplo: Premium para la reserva 2 (41 noches, $287.000).
- Swagger: el de todos los servicios en http://localhost:8090/swagger-ui.html.
- Para el sistema completo, ver el repo [Infraestructura](https://github.com/Home-Rent-Solution/Infraestructura).

## Pruebas

```powershell
.\mvnw.cmd test
```

37 pruebas con JUnit 5, Mockito y MockMvc (servicio, controlador v1 y v2, y arranque de la aplicación), sobre H2 en memoria. Se ejecutan solas en cada push con GitHub Actions.

## Tecnologías

Java 25 · Spring Boot 3.4.5 · Spring Data JPA · MySQL 8 · OpenFeign · Eureka Client · Spring HATEOAS · springdoc-openapi (Swagger) · Lombok · JUnit 5 · Mockito · H2