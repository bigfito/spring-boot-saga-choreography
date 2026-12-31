<!-- README.en.md es la traducción al inglés de este archivo. Mantén ambos sincronizados. -->

<p align="center">
  <img src="docs/images/banner.svg" alt="saga-choreography: reserva de entradas de cine con una saga coreografiada" width="100%">
</p>

<p align="center">
  <a href="README.en.md"><img src="docs/images/chip-lang-en.svg" alt="Read this in English"></a>
  <a href="https://github.com/bigfito/spring-boot-saga-choreography/actions/workflows/ci.yml"><img src="https://github.com/bigfito/spring-boot-saga-choreography/actions/workflows/ci.yml/badge.svg?branch=main" alt="Estado de las comprobaciones"></a>
</p>

<p align="center">
  <img src="docs/images/tech-java.svg" alt="Java 25">
  <img src="docs/images/tech-spring-boot.svg" alt="Spring Boot 4.2">
  <img src="docs/images/tech-apache-kafka.svg" alt="Apache Kafka 4.3">
  <img src="docs/images/tech-postgresql.svg" alt="PostgreSQL 18">
  <img src="docs/images/tech-thymeleaf.svg" alt="Thymeleaf 3.1">
  <img src="docs/images/tech-maven.svg" alt="Maven 3.9 o posterior">
  <img src="docs/images/tech-docker.svg" alt="Docker Compose">
</p>

<p align="center">
  <b>Tres microservicios reservan, cobran y asignan asientos de cine coordinándose solo con eventos.</b><br>
  Si un paso falla, los demás deshacen su parte. Nadie dirige: por eso es una <i>saga coreografiada</i>.
</p>

<p align="center">
  <a href="#32-primera-ejecución">🚀 Arrancar</a> ·
  <a href="#21-vista-general">🧩 Arquitectura</a> ·
  <a href="#421-endpoints-de-booking-service">🔌 API</a> ·
  <a href="#25-decisiones-de-diseño">🧠 Decisiones</a> ·
  <a href="#6--fiabilidad-y-operación">🔁 Fiabilidad</a>
</p>

---

## 📚 Contenido

1. [Por dónde empezar](#1--por-dónde-empezar)
   - **1.1** [La idea en un minuto](#11-la-idea-en-un-minuto)
   - **1.2** [Elige tu ruta de lectura](#12-elige-tu-ruta-de-lectura)
   - **1.3** [Glosario](#13-glosario)
2. [Arquitectura](#2--arquitectura)
   - **2.1** [Vista general](#21-vista-general)
   - **2.2** [Módulos](#22-módulos)
   - **2.3** [Topics y eventos](#23-topics-y-eventos)
   - **2.4** [Flujo de la saga](#24-flujo-de-la-saga)
   - **2.5** [Decisiones de diseño](#25-decisiones-de-diseño)
3. [Puesta en marcha](#3--puesta-en-marcha)
   - **3.1** [Requisitos](#31-requisitos)
   - **3.2** [Primera ejecución](#32-primera-ejecución)
   - **3.3** [Tu primera reserva](#33-tu-primera-reserva)
   - **3.4** [Desde IntelliJ IDEA](#34-desde-intellij-idea)
   - **3.5** [Parar y borrar los datos](#35-parar-y-borrar-los-datos)
   - **3.6** [Si algo no arranca](#36-si-algo-no-arranca)
   - **3.7** [Actualizar una base con datos](#37-actualizar-una-base-con-datos)
4. [Microservicios](#4--microservicios)
   - **4.1** [Elementos comunes](#41-elementos-comunes)
   - **4.2** [booking-service](#42-booking-service)
   - **4.3** [seat-inventory-service](#43-seat-inventory-service)
   - **4.4** [payment-service](#44-payment-service)
   - **4.5** [showcase-service](#45-showcase-service)
5. [Configuración](#5--configuración)
   - **5.1** [Variables de entorno](#51-variables-de-entorno)
   - **5.2** [Propiedades de la aplicación](#52-propiedades-de-la-aplicación)
6. [Fiabilidad y operación](#6--fiabilidad-y-operación)
   - **6.1** [Garantías](#61-garantías)
   - **6.2** [Reintentos](#62-reintentos)
   - **6.3** [Concurrencia y escalado](#63-concurrencia-y-escalado)
   - **6.4** [Eventos que no caben en Kafka](#64-eventos-que-no-caben-en-kafka)
   - **6.5** [Mensajes en un topic -dlt](#65-mensajes-en-un-topic--dlt)
7. [Pruebas](#7--pruebas)
8. [Límites conocidos](#8--límites-conocidos)
9. [Licencia](#9--licencia)

---

## 1. 🎯 Por dónde empezar

### 1.1 La idea en un minuto

Comprar una entrada parece una sola operación, pero son tres: **registrar** la reserva, **apartar** el asiento y **cobrar**. Aquí cada una vive en un servicio con sus propios datos, así que no hay una transacción única que las cubra a todas.

La solución es una **saga**: una cadena de pasos locales en la que cada servicio avisa al siguiente con un evento.

1. 🎫 Pides un asiento y recibes un código de reserva en estado ![PENDING](docs/images/chip-pending.svg).
2. 💺 Inventario aparta el asiento, o rechaza la reserva si está ocupado.
3. 💳 Pagos intenta el cobro.
   1. Si se aprueba, el asiento se vende y la reserva queda ![CONFIRMED](docs/images/chip-confirmed.svg).
   2. Si se rechaza, el asiento se libera y la reserva queda ![FAILED](docs/images/chip-failed.svg).
4. ⏰ Si el cobro tarda más de dos minutos, la reserva vence: el asiento se libera y se devuelve el dinero si se había cobrado.

### 1.2 Elige tu ruta de lectura

| Si eres… | Quieres… | Sigue este orden |
|---|---|---|
| ![JUNIOR](docs/images/chip-junior.svg) | Entenderlo y verlo funcionar | [1.3 Glosario](#13-glosario) → [2.1 Vista general](#21-vista-general) → [3.2 Primera ejecución](#32-primera-ejecución) → [3.3 Tu primera reserva](#33-tu-primera-reserva) → [4.2 booking-service](#42-booking-service) |
| ![STAFF](docs/images/chip-staff.svg) | Evaluar el diseño y sus riesgos | [2.4 Flujo de la saga](#24-flujo-de-la-saga) → [2.5 Decisiones de diseño](#25-decisiones-de-diseño) → [6 Fiabilidad y operación](#6--fiabilidad-y-operación) → [8 Límites conocidos](#8--límites-conocidos) |

### 1.3 Glosario

| Término | Qué significa aquí |
|---|---|
| 🎭 **Saga coreografiada** | Varios pasos en servicios distintos, sin un director central: cada uno reacciona a los eventos de los demás |
| ↩ **Compensación** | Deshacer un paso ya hecho, como liberar un asiento o devolver un cobro |
| 💺 **Asiento** | Plaza de una función. La página web la llama *butaca* |
| 📨 **Topic** | Canal de Kafka donde se publican los eventos de un tipo |
| 📤 **Outbox** | Tabla donde se guarda un evento antes de enviarlo, para no perderlo si el servicio se cae |
| ♻ **Idempotencia** | Procesar dos veces el mismo evento da el mismo resultado que procesarlo una |
| 📮 **DLT** (*dead letter topic*) | Topic con sufijo `-dlt` donde acaban los mensajes que no se pudieron procesar |

---

## 2. 🧩 Arquitectura

### 2.1 Vista general

<p align="center">
  <img src="docs/images/arquitectura.svg" alt="El cliente llama por HTTP a booking-service o usa la página web, showcase-service, que llama a booking-service y a seat-inventory-service y escucha los tres topics. Los tres servicios de la saga se comunican a través de Kafka y cada uno guarda sus datos en su propio esquema de PostgreSQL" width="100%">
</p>

Dos reglas explican casi todo el diseño:

1. **Los tres servicios de la saga nunca se llaman entre sí.** Solo publican y consumen eventos. La página web sí usa sus API, como cualquier otro cliente.
2. **Ningún servicio lee las tablas de otro.** Comparten la instancia de PostgreSQL, pero cada uno usa su esquema.

**Colores.** Cada servicio tiene el suyo en todo el documento, el mismo que en la [página web](#45-showcase-service): ![booking-service](docs/images/chip-booking.svg) ![seat-inventory-service](docs/images/chip-inventory.svg) ![payment-service](docs/images/chip-payment.svg). Cada topic lleva el color del servicio que publica en él. El verde, el ámbar y el rojo indican si algo va bien, está en espera o falla.

### 2.2 Módulos

| Módulo | Puerto | Responsabilidad | Esquema |
|---|:---:|---|---|
| ![booking-service](docs/images/chip-booking.svg) | 9191 | API de reservas; guarda la reserva y su resultado | `booking` |
| ![seat-inventory-service](docs/images/chip-inventory.svg) | 9292 | Aparta, vende y libera asientos; decide el resultado de la saga | `inventory` |
| ![payment-service](docs/images/chip-payment.svg) | 9393 | Cobra y reembolsa (pasarela simulada) | `payment` |
| ![showcase-service](docs/images/chip-showcase.svg) | 9494 | Página web para reservar y ver la saga paso a paso. No participa en ella | n/a |
| ![movie-booking-commons](docs/images/chip-commons.svg) | n/a | Contratos de eventos, *outbox* y configuración compartida | n/a |

🧰 **También se usa:** Thymeleaf, Spring Kafka, Spring Data JPA, Bean Validation, Spring Security, Actuator, DevTools, Flyway y Testcontainers.

### 2.3 Topics y eventos

| Topic | Publica | Consume | Evento |
|---|---|---|---|
| `movie-booking-events` | ![booking-service](docs/images/chip-booking.svg) | ![seat-inventory-service](docs/images/chip-inventory.svg) | `BookingCreatedEvent` |
| `seat-reserved-topic` | ![seat-inventory-service](docs/images/chip-inventory.svg) | ![booking-service](docs/images/chip-booking.svg) ![payment-service](docs/images/chip-payment.svg) | `SeatReservationEvent` |
| `payment-events` | ![payment-service](docs/images/chip-payment.svg) | ![seat-inventory-service](docs/images/chip-inventory.svg) | `BookingPaymentEvent` |

La clave de cada mensaje es el código de la reserva, así que los eventos de una misma reserva llegan en orden dentro de cada topic. `showcase-service` escucha además los tres topics para mostrar la saga. Cada topic tiene otro con el sufijo `-dlt` para los mensajes que no se pudieron procesar.

### 2.4 Flujo de la saga

Vista general de los tres servicios. En verde, el camino correcto; en rojo, los que terminan sin reserva.

```mermaid
%%{init: {'themeVariables': {'noteBkgColor': '#e9eef7', 'noteTextColor': '#0b1457', 'noteBorderColor': '#a9b4d6'}}}%%
sequenceDiagram
    autonumber
    actor C as 👤 Cliente
    box rgba(0, 160, 220, 0.12)
        participant B as 🎫 booking-service
    end
    box rgba(228, 24, 110, 0.08)
        participant S as 💺 seat-inventory-service
    end
    box rgba(255, 208, 0, 0.13)
        participant P as 💳 payment-service
    end

    C->>B: POST /booking-service/bookSeat
    B-->>C: 202 PENDING
    B->>S: BookingCreatedEvent
    alt Asientos no disponibles o reserva vencida
        rect rgba(239, 68, 68, 0.25)
            S->>B: REJECTED
            Note over B: FAILED
        end
    else Asientos apartados
        S->>P: LOCKED
        alt Pago aprobado a tiempo
            rect rgba(34, 197, 94, 0.28)
                P->>S: BookingPaymentEvent aprobado
                Note over S: Asientos RESERVED
                S->>B: CONFIRMED
                Note over B: CONFIRMED
            end
        else Pago rechazado, o plazo vencido sin respuesta
            rect rgba(239, 68, 68, 0.25)
                opt Pago rechazado
                    P->>S: BookingPaymentEvent rechazado
                end
                Note over S: Asientos AVAILABLE
                S->>B: RELEASED
                S->>P: RELEASED
                Note over B: FAILED
                Note over P: Reembolsa si ya había cobrado
            end
        end
    end
```

| Estado de la reserva | Significado |
|---|---|
| ![PENDING](docs/images/chip-pending.svg) | La saga sigue en curso |
| ![CONFIRMED](docs/images/chip-confirmed.svg) | Pago aprobado y asientos vendidos |
| ![FAILED](docs/images/chip-failed.svg) | No hubo reserva. El motivo es `SEATS_UNAVAILABLE`, `PAYMENT_DECLINED` o `BOOKING_EXPIRED` |

### 2.5 Decisiones de diseño

| # | Decisión | Qué aporta | Qué cuesta | Alternativa y por qué no |
|:---:|---|---|---|---|
| 1 | Coreografía en lugar de orquestador | Servicios desacoplados: ninguno llama a otro ni conoce el flujo completo | El flujo está repartido: ningún servicio de la saga conoce su estado completo | Un orquestador central. Muestra el flujo en un solo sitio, pero todos dependen de él, y este proyecto quiere enseñar la coreografía |
| 2 | Inventario decide el resultado | Una sola fuente de verdad: pago y vencimiento compiten por la misma fila bloqueada y gana uno | `seat-inventory-service` es crítico: sin él ninguna reserva avanza ni vence | Que decida reservas al recibir el pago. No tiene los asientos, así que un pago y un vencimiento simultáneos podrían acabar distinto en cada servicio |
| 3 | *Transactional outbox* con sondeo | Base de datos y evento se guardan juntos o no se guardan, sin infraestructura extra | Hasta 500 ms por salto; una reserva correcta tiene cuatro | Publicar en Kafka después de guardar: si el servicio cae en medio, el evento se pierde. O leer los cambios de la base con Debezium: menos espera, pero más infraestructura |
| 4 | Entrega al menos una vez y consumidores idempotentes | No se pierden eventos y repetirlos es seguro | Cada consumidor debe guardar estado para detectar repetidos | Transacciones de Kafka, con entrega exactamente una vez. Solo cubren Kafka: no incluyen lo que se guarda en PostgreSQL |
| 5 | Bloqueo pesimista de asientos, siempre en el mismo orden | Un asiento no se vende dos veces y no hay interbloqueos entre reservas | Las reservas que piden los mismos asientos esperan su turno | Bloqueo optimista, con un número de versión. Nadie espera, pero quien pierde se entera al final y hay que repetir su trabajo |
| 6 | Respuesta `202` y consulta posterior | La API responde sin esperar al cobro | El cliente tiene que consultar hasta conocer el resultado | Responder cuando la saga termine. Es más cómodo para el cliente, pero la petición podría quedar abierta los dos minutos del plazo |
| 7 | Un esquema por servicio en una sola instancia | Operación local sencilla | La instancia es un punto único de fallo, y los servicios comparten usuario: el aislamiento es una convención | Una instancia por servicio. El aislamiento es real, pero hay que arrancar y mantener tres PostgreSQL en local |
| 8 | Contratos de eventos en un módulo compartido | Todos los servicios compilan contra las mismas clases | Un cambio incompatible obliga a coordinar el despliegue | Copiar las clases en cada servicio: pueden acabar distintas. O un registro de esquemas con Avro o Protobuf: controla los cambios, pero es otro servicio que mantener |
| 9 | Arquitectura hexagonal pragmática, verificada con ArchUnit | Negocio y casos de uso aislados de Kafka, HTTP y contratos compartidos, sin duplicar las entidades JPA | Más clases (puertos, comandos y enums propios) y conversión explícita en los adaptadores | Hexagonal estricta, con entidades de dominio separadas de las de JPA: aísla más, pero duplica clases. O capas tradicionales: menos clases, pero el negocio se mezcla con Kafka y HTTP |
| 10 | La página web es un servicio aparte que no participa en la saga | Se puede ver la saga completa sin añadirle pasos ni eventos, y las credenciales no llegan al navegador | Guarda las sagas en memoria: al reiniciar se olvidan | Que el navegador llame a las API. Tendría las credenciales a la vista y no podría recibir los eventos de Kafka |

Las diez decisiones siguen vigentes a 31 de diciembre de 2026. La última columna las compara con otras opciones habituales: no es un acta de lo que se debatió al tomarlas. La fecha de cada cambio está en el historial de Git.

Cada servicio de la saga organiza su código en tres capas, cuyas dependencias apuntan siempre hacia dentro (`adapter` → `application` → `domain`):

1. **`domain`**: entidades JPA, estados y reglas de negocio, sin conocer los eventos ni la infraestructura.
2. **`application`**: casos de uso, comandos y puertos de salida (`application.port`).
3. **`adapter`**: adaptadores de entrada (`in`: HTTP, consumidores de Kafka y tareas programadas) y de salida (`out`: repositorios Spring Data, publicación en el *outbox* y pasarela de pago), que nunca se llaman entre sí.

`showcase-service` sigue el mismo reparto sin base de datos: su dominio no tiene entidades JPA y sus adaptadores de salida son clientes HTTP, un almacén en memoria y el simulador. La configuración de Spring está en un paquete `config` donde hace falta.

---

## 3. 🚀 Puesta en marcha

### 3.1 Requisitos

1. ☕ JDK 25
2. 📦 Maven 3.9 o posterior
3. 🐳 Docker en marcha

> [!TIP]
> Los ejemplos usan sintaxis de Bash. En Windows, para probar la API es más cómodo Swagger UI, porque PowerShell trata distinto las comillas de `curl`. En Git Bash, ejecuta antes `export MSYS_NO_PATHCONV=1` para los comandos con rutas del contenedor, como `/opt/kafka` o `/tmp`.

### 3.2 Primera ejecución

1. 🔑 **Prepara tus credenciales.**
   1. Copia la plantilla:

      ```bash
      cp .env.example .env
      ```

   2. Abre `.env` y cambia las dos contraseñas. Usa solo letras, números, `-` y `_`: Docker y Spring interpretan de forma distinta símbolos como `$`, `#`, `\` o las comillas. Git ignora este archivo.

2. 🐳 **Levanta PostgreSQL y Kafka.** El stack se llama `saga-choreography-v1`. El comando termina cuando PostgreSQL está listo: la primera vez, alrededor de medio minuto.

   ```bash
   docker compose up -d --wait
   ```

   En Linux sin Docker Desktop, da antes a Kafka permiso sobre su carpeta. Si no, se detiene con `AccessDeniedException`:

   ```bash
   mkdir -p data/kafka && sudo chown 1000:1000 data/kafka
   ```

3. 🔨 **Compila todos los módulos.** Si los servicios están en marcha, páralos antes: en Windows, un JAR en uso no se puede reemplazar.

   ```bash
   mvn clean package -DskipTests
   ```

4. ▶ **Arranca los servicios**, cada uno en su propia terminal y desde la raíz del repositorio. El orden no importa.
   1. Inventario:

      ```bash
      java -jar services/seat-inventory/target/seat-inventory-service-0.0.1-SNAPSHOT.jar
      ```

   2. Pagos:

      ```bash
      java -jar services/payment/target/payment-service-0.0.1-SNAPSHOT.jar
      ```

   3. Reservas:

      ```bash
      java -jar services/booking/target/booking-service-0.0.1-SNAPSHOT.jar
      ```

   4. Página web (opcional):

      ```bash
      java -jar services/showcase/target/showcase-service-0.0.1-SNAPSHOT.jar
      ```

Flyway crea los esquemas y las tablas en el primer arranque, y carga asientos de demostración. Los que se venden vuelven a quedar libres a los dos minutos ([4.3.4](#434-secuencia-y-estados-de-seat-inventory-service)).

### 3.3 Tu primera reserva

> [!TIP]
> Si arrancaste la página web, abre <http://localhost:9494>, elige una película y mira la saga desde el navegador. Los pasos siguientes hacen lo mismo con la API.

1. Abre Swagger UI: <http://localhost:9191/swagger-ui.html>.
2. Pulsa **Authorize** y escribe el usuario y la contraseña de la API que pusiste en `.env`.
3. En `POST /booking-service/bookSeat`, pulsa **Try it out** y envía este cuerpo:

   ```json
   {"showId": "SHOW_202", "seatIds": ["B1"], "userId": "user-1", "amount": 1000}
   ```

4. Copia el `reservationId` de la respuesta. El estado será ![PENDING](docs/images/chip-pending.svg).
5. Consúltalo en `GET /booking-service/bookings/{reservationId}`. En unos segundos pasará a ![CONFIRMED](docs/images/chip-confirmed.svg).
6. Repite la misma reserva antes de dos minutos: ahora terminará en ![FAILED](docs/images/chip-failed.svg) con `SEATS_UNAVAILABLE`, porque el asiento ya está vendido.

En [4.2.1](#421-endpoints-de-booking-service) hay más escenarios para probar.

### 3.4 Desde IntelliJ IDEA

1. Abre la carpeta raíz (la que contiene el `pom.xml` padre) y elige el JDK 25 como SDK del proyecto.
2. Si no aparecen los cinco módulos de [2.2](#22-módulos), pulsa *Reload All Maven Projects* en la ventana de Maven.
3. Ejecuta estas clases. El directorio de trabajo debe ser la raíz del proyecto, que es el valor por defecto, para que encuentren `.env`.
   1. `BookingServiceApplication`
   2. `SeatInventoryServiceApplication`
   3. `PaymentServiceApplication`
   4. `ShowcaseServiceApplication`, si quieres la página web

> [!TIP]
> **Reinicio automático:** con los servicios en marcha desde el IDE, *Build > Build Project* (Ctrl+F9) reinicia en unos segundos los que hayan cambiado, gracias a Spring Boot DevTools. DevTools no se incluye en los JAR ni actúa con `java -jar`.

### 3.5 Parar y borrar los datos

1. **Parar.** Detén cada servicio con Ctrl+C en su terminal y después el stack. Los datos se conservan en `data/postgres` y `data/kafka`.

   ```bash
   docker compose down
   ```

2. **Empezar de cero.** Con el stack parado, vacía esas dos carpetas. La opción `-v` de Docker no las borra.

> [!WARNING]
> Si cambias `DB_PASSWORD` después de la primera subida, tendrás que empezar de cero: PostgreSQL solo aplica la contraseña al crear la base.

### 3.6 Si algo no arranca

| Síntoma | Causa probable | Solución |
|---|---|---|
| Docker pide copiar `.env.example` | Falta `.env` o `DB_PASSWORD` | Paso 1 de [3.2](#32-primera-ejecución) |
| Un servicio falla al conectar con PostgreSQL por la contraseña | No encuentra `.env`, o la contraseña cambió después de crear la base | Arranca desde la raíz del repositorio, o empieza de cero como en [3.5](#35-parar-y-borrar-los-datos) |
| `booking-service` falla por `app.security.password`, o `showcase-service` por `app.booking-api.password` | Falta `BOOKING_API_PASSWORD` | Añádela a `.env` |
| La página web dice «Reservas no contesta» | `booking-service` está parado o usa otras credenciales | Arráncalo con el mismo `.env` |
| La página web dice «Inventario no contesta» | `seat-inventory-service` está parado, o no se cargaron las funciones de demostración | Arráncalo, y deja `db/demo` en `FLYWAY_LOCATIONS` |
| Un puerto ya está en uso | Otro programa usa 5433, 9092, 9191, 9292, 9393 o 9494 | Ciérralo. El de PostgreSQL se cambia con `DB_PORT`; el de Kafka está fijo en `compose.yaml` |
| La API responde `401` | Credenciales ausentes o incorrectas | Usa las de `.env` |
| La reserva se queda en `PENDING` más de dos minutos | Inventario no está en marcha: es quien aplica el plazo | Arráncalo: rechazará las reservas ya vencidas |
| La reserva acaba en `BOOKING_EXPIRED` | Pagos no está en marcha, o inventario arrancó cuando el plazo ya había pasado | Arranca los dos y repite la reserva |

Los servicios escriben su log en la terminal donde se ejecutan. El de PostgreSQL y Kafka se ve con `docker compose logs`.

### 3.7 Actualizar una base con datos

Al arrancar, cada servicio aplica las migraciones que falten. No hay migraciones de vuelta y las versiones anteriores no funcionan con el esquema nuevo, así que guarda una copia si te importan los datos.

1. Detén los servicios, sin parar el stack, y guarda la copia:

   ```bash
   docker compose exec postgres pg_dump -U moviebooking -d moviebooking -Fc -f /tmp/moviebooking.dump
   docker compose cp postgres:/tmp/moviebooking.dump data/moviebooking.dump
   ```

2. Comprueba que `data/moviebooking.dump` existe y no está vacío. Sin esa copia no podrás volver atrás.

3. Compila y arranca la versión nueva de todos los servicios. No mezcles versiones.

Para volver atrás, detén los servicios, restaura la copia y arranca la versión anterior. Ejecuta los comandos de uno en uno y no sigas si el primero falla, porque el segundo borra los datos:

```bash
docker compose cp data/moviebooking.dump postgres:/tmp/moviebooking.dump
docker compose exec postgres psql -U moviebooking -d moviebooking -c "DROP SCHEMA IF EXISTS booking, inventory, payment CASCADE"
docker compose exec postgres pg_restore -U moviebooking -d moviebooking /tmp/moviebooking.dump
```

> [!WARNING]
> Restaurar borra las reservas posteriores a la copia.

---

## 4. 📦 Microservicios

Los tres servicios de la saga se describen con el mismo esquema: endpoints, eventos, validaciones, secuencia y estados, y modelo de datos. `showcase-service` solo la muestra.

### 4.1 Elementos comunes

#### 4.1.1 Modelo de datos

Todo está en la base `moviebooking`, con un esquema por servicio que Flyway crea al arrancar. Entre esquemas no hay claves foráneas: lo que relaciona una reserva en los tres servicios es su código, `booking_id`, un UUID que crea booking-service. Cada esquema tiene además `flyway_schema_history`, el historial de migraciones.

Para explorar las tablas:

```bash
docker compose exec postgres psql -U moviebooking -d moviebooking -c "\dt booking.*" -c "\dt inventory.*" -c "\dt payment.*"
```

#### 4.1.2 Envío de eventos

1. El servicio guarda el cambio y el evento en la misma transacción. El evento va a su tabla `outbox_event`.
2. Cada 500 ms, un proceso envía a Kafka los eventos pendientes, del más antiguo al más nuevo.
3. Cuando Kafka confirma la recepción, la fila se borra.

Los tres esquemas tienen esta tabla, con la misma estructura.

<details>
<summary>📋 <b>Columnas de <code>outbox_event</code></b></summary>

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `id` | bigint, identidad | No | Clave primaria y orden de envío |
| `topic` | varchar(255) | No | Topic de destino |
| `message_key` | varchar(255) | No | Clave del mensaje: código de la reserva |
| `event_type` | varchar(255) | No | Clase del evento |
| `payload` | text | No | Evento en JSON |
| `created_at` | timestamptz | No | Fecha de creación |
| `failed_at` | timestamptz | Sí | Presente si el evento nunca podrá enviarse |

</details>

#### 4.1.3 Validaciones

Los tres servicios usan Bean Validation (`spring-boot-starter-validation`) en cada entrada y antes de guardar:

| Dónde | Qué ocurre si algo no es válido |
|---|---|
| 🌐 Peticiones HTTP | `booking-service` responde `400` con la lista de campos |
| 📨 Eventos de Kafka | No se reintentan: pasan al topic `-dlt` sin cambiar nada |
| 💾 Entidades, antes de guardar | La transacción se deshace |
| 🔧 Configuración | El servicio no arranca |

#### 4.1.4 Actuator

Para exponer más endpoints, cambia `management.endpoints.web.exposure.include`.

> [!CAUTION]
> `seat-inventory-service`, `payment-service` y `showcase-service` no tienen autenticación. Protégelos antes de exponer más endpoints de Actuator.

---

### 4.2 booking-service

![booking-service](docs/images/chip-booking.svg) **Puerto** 9191 · **Esquema** `booking`

🎫 Es la puerta de entrada de la saga: recibe las reservas, inicia la saga y guarda su resultado. Es el único que acepta reservas.

#### 4.2.1 Endpoints de booking-service

| Método | Ruta | Acceso | Uso |
|:---:|---|---|---|
| ![POST](docs/images/chip-post.svg) | `/booking-service/bookSeat` | 🔐 HTTP Basic | Crea una reserva |
| ![GET](docs/images/chip-get.svg) | `/booking-service/bookings/{reservationId}` | 🔐 HTTP Basic | Consulta una reserva |
| ![GET](docs/images/chip-get.svg) | `/swagger-ui.html` | 🌐 Público | Documentación interactiva |
| ![GET](docs/images/chip-get.svg) | `/v3/api-docs` | 🌐 Público | Especificación OpenAPI en JSON |
| ![GET](docs/images/chip-get.svg) | `/actuator/health` | 🌐 Público | Estado del servicio y de su base de datos |
| ![GET](docs/images/chip-get.svg) | `/actuator/health/liveness` | 🌐 Público | Sonda: el proceso está vivo |
| ![GET](docs/images/chip-get.svg) | `/actuator/health/readiness` | 🌐 Público | Sonda: puede recibir tráfico |
| ![GET](docs/images/chip-get.svg) | `/actuator/info` | 🌐 Público | Versión del servicio y de Java |
| ![GET](docs/images/chip-get.svg) | `/actuator` | 🔐 HTTP Basic | Índice de los endpoints de Actuator |

Las credenciales son `BOOKING_API_USERNAME` y `BOOKING_API_PASSWORD`.

**➕ Crear una reserva**

```bash
curl -i -u booking-client:TU_CONTRASEÑA -H "Content-Type: application/json" -d '{"showId":"SHOW_101","seatIds":["A1","A2"],"userId":"user-1","amount":1000}' http://localhost:9191/booking-service/bookSeat
```

Responde ![202](docs/images/chip-http-202.svg) *Accepted*, con la dirección de consulta en la cabecera `Location`:

```json
{"reservationId":"0b7c0c3e-6d6a-4a0e-9a52-0d3f5f6f7a11","status":"PENDING","failureReason":null}
```

> [!IMPORTANT]
> `202` significa que la solicitud se aceptó, **no** que la reserva esté confirmada.

**🔎 Consultar una reserva**

```bash
curl -u booking-client:TU_CONTRASEÑA http://localhost:9191/booking-service/bookings/RESERVATION_ID
```

Responde ![200](docs/images/chip-http-200.svg) *OK*:

```json
{"reservationId":"0b7c0c3e-6d6a-4a0e-9a52-0d3f5f6f7a11","status":"FAILED","failureReason":"PAYMENT_DECLINED"}
```

**🚨 Errores**

Siguen el formato *Problem Details* (RFC 9457), con una propiedad `errorCode`. La excepción es el 401, que usa el formato de error de Spring Boot, sin `errorCode`. Los mensajes de validación siguen el idioma de la cabecera `Accept-Language`.

| Código | `errorCode` | Causa |
|:---:|---|---|
| ![400](docs/images/chip-http-400.svg) | `VALIDATION_FAILED` | Algún campo no cumple sus reglas, o `reservationId` no es un UUID. `errors` indica cuáles |
| ![400](docs/images/chip-http-400.svg) | `MALFORMED_REQUEST` | El cuerpo falta o no es JSON válido, o `amount` falta o no es un número |
| ![401](docs/images/chip-http-401.svg) | n/a | Credenciales ausentes o incorrectas |
| ![404](docs/images/chip-http-404.svg) | `BOOKING_NOT_FOUND` | No existe la reserva |
| ![405](docs/images/chip-http-405.svg) | `METHOD_NOT_ALLOWED` | La ruta no admite ese método |
| Otros | El nombre del estado HTTP | Los que detecta Spring, como `UNSUPPORTED_MEDIA_TYPE` (415) si falta `Content-Type: application/json` |
| ![500](docs/images/chip-http-500.svg) | `INTERNAL_ERROR` | Fallo inesperado: el detalle está en el log |

```json
{"title":"Bad Request","status":400,"detail":"Some fields are not valid","errorCode":"VALIDATION_FAILED","errors":[{"field":"amount","message":"debe ser mayor que 0"}]}
```

**🎬 Escenarios para probar**

| Escenario | Función | Asiento | Importe | Resultado |
|---|---|:---:|:---:|---|
| ✅ Reserva correcta | `SHOW_202` | `B2` | 1000 | ![CONFIRMED](docs/images/chip-confirmed.svg) |
| 💸 Pago rechazado (el límite es 2000) | `SHOW_101` | `A5` | 5000 | ![FAILED](docs/images/chip-failed.svg) `PAYMENT_DECLINED` |
| 🚫 Asiento ocupado | `SHOW_101` | `A4` | 1000 | ![FAILED](docs/images/chip-failed.svg) `SEATS_UNAVAILABLE` |
| ❓ Asiento inexistente | `SHOW_101` | `Z9` | 1000 | ![FAILED](docs/images/chip-failed.svg) `SEATS_UNAVAILABLE` |

#### 4.2.2 Eventos de booking-service

| Sentido | Topic | Evento | Efecto |
|:---:|---|---|---|
| ![PUBLICA](docs/images/chip-publica.svg) | `movie-booking-events` | `BookingCreatedEvent` | Inicia la saga |
| ![CONSUME](docs/images/chip-consume.svg) | `seat-reserved-topic` | `SeatReservationEvent` | Confirma la reserva o la marca como fallida |

#### 4.2.3 Validaciones de booking-service

1. **Cuerpo de `POST /booking-service/bookSeat`**

   | Campo | Tipo | Obligatorio | Reglas |
   |---|---|:---:|---|
   | `showId` | texto | ✅ | Hasta 64 caracteres |
   | `seatIds` | lista de textos | ✅ | De 1 a 10 asientos, de hasta 16 caracteres. Los repetidos se descartan |
   | `userId` | texto | ✅ | Hasta 64 caracteres |
   | `amount` | entero | ✅ | Mayor que 0 |

   El servicio genera el código de la reserva y la fecha. Cualquier otro campo se ignora.

2. **Ruta de `GET /booking-service/bookings/{reservationId}`:** `reservationId` debe ser un UUID en minúsculas, como el que devolvió la creación.

3. **Evento `SeatReservationEvent`**

   | Campo | Obligatorio | Reglas |
   |---|:---:|---|
   | `bookingId` | ✅ | UUID. Si no lo es, el mensaje va directo al topic `-dlt` |
   | `status` | ✅ | `LOCKED`, `REJECTED`, `CONFIRMED` o `RELEASED` |
   | `amount` | ✅ | Mayor que 0 |
   | `reason` | Según `status` | Obligatorio con `REJECTED` o `RELEASED`; no se admite con los demás |

4. **Configuración:** `app.booking.expiration` debe ser de al menos 1 segundo, `app.security.username` y `app.security.password` son obligatorias, y las dos propiedades de `app.kafka` deben ser mayores que 0.

5. **Entidad `Booking`:** antes de guardar comprueba los campos obligatorios, las longitudes de las columnas, que haya algún asiento y que el importe sea mayor que 0.

#### 4.2.4 Secuencia y estados de booking-service

**Crear y consultar una reserva**

```mermaid
%%{init: {'themeVariables': {'noteBkgColor': '#e9eef7', 'noteTextColor': '#0b1457', 'noteBorderColor': '#a9b4d6'}}}%%
sequenceDiagram
    autonumber
    actor C as 👤 Cliente
    box rgba(0, 160, 220, 0.12)
        participant B as 🎫 booking-service
    end
    participant D as 🐘 Esquema booking
    participant K as 📨 Kafka

    C->>B: POST /booking-service/bookSeat
    alt Sin credenciales válidas
        B-->>C: 401
    else Algún campo no es válido
        B-->>C: 400 VALIDATION_FAILED
    else Petición correcta
        B->>D: Guarda booking PENDING, booking_seat y outbox_event
        Note over B,D: Una sola transacción
        B-->>C: 202 PENDING y cabecera Location
        B->>D: Lee outbox_event cada 500 ms
        B->>K: BookingCreatedEvent
        B->>D: Borra el evento enviado
    end

    C->>B: GET /booking-service/bookings/{reservationId}
    B->>D: Busca por booking_id
    alt Existe
        B-->>C: 200 con estado y motivo
    else No existe
        B-->>C: 404 BOOKING_NOT_FOUND
    end
```

**Recibir el resultado de la saga**

```mermaid
%%{init: {'themeVariables': {'noteBkgColor': '#e9eef7', 'noteTextColor': '#0b1457', 'noteBorderColor': '#a9b4d6'}}}%%
sequenceDiagram
    autonumber
    participant K as 📨 Kafka
    box rgba(0, 160, 220, 0.12)
        participant B as 🎫 booking-service
    end
    participant D as 🐘 Esquema booking

    K->>B: SeatReservationEvent
    alt Evento no válido
        B->>K: Lo pasa a seat-reserved-topic-dlt
    else Evento válido
        alt LOCKED
            Note over B: No hace nada, falta el pago
        else CONFIRMED, REJECTED o RELEASED
            B->>D: Busca la reserva
            alt No existe o ya no está PENDING
                Note over B: Ignora el evento
            else CONFIRMED
                B->>D: Estado CONFIRMED
            else REJECTED o RELEASED
                B->>D: Estado FAILED con su motivo
            end
        end
    end
```

**Estados de `booking`.** Una reserva terminada ya no cambia.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDING: solicitud aceptada
    PENDING --> CONFIRMED: evento CONFIRMED
    PENDING --> FAILED: evento REJECTED o RELEASED
    CONFIRMED --> [*]
    FAILED --> [*]
    classDef espera fill:#b45309,color:#fff,stroke:#78350f
    classDef bien fill:#15803d,color:#fff,stroke:#14532d
    classDef mal fill:#b91c1c,color:#fff,stroke:#7f1d1d
    classDef neutro fill:#4b5563,color:#fff,stroke:#1f2937
    classDef devuelto fill:#7e22ce,color:#fff,stroke:#581c87
    class PENDING espera
    class CONFIRMED bien
    class FAILED mal
```

#### 4.2.5 Modelo de datos de booking-service

```mermaid
erDiagram
    booking ||--|{ booking_seat : contiene
    booking {
        uuid booking_id PK
        varchar(64) show_id
        varchar(64) user_id
        bigint amount
        varchar(20) status
        varchar(30) failure_reason
        timestamptz created_at
        timestamptz expires_at
        timestamptz updated_at
        bigint version
    }
    booking_seat {
        uuid booking_id PK, FK
        varchar(16) seat_number PK
    }
    outbox_event {
        bigint id PK
        varchar(255) topic
        varchar(255) message_key
        varchar(255) event_type
        text payload
        timestamptz created_at
        timestamptz failed_at
    }
```

1. **`booking`**: una fila por reserva.
2. **`booking_seat`**: asientos pedidos. Un asiento no se repite dentro de una reserva.
3. **`outbox_event`**: eventos pendientes de enviar, ver [4.1.2](#412-envío-de-eventos).

<details>
<summary>📋 <b>Columnas de <code>booking</code></b></summary>

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `booking_id` | uuid | No | Clave primaria: código de la reserva. Es el `reservationId` de la API |
| `show_id` | varchar(64) | No | Función |
| `user_id` | varchar(64) | No | Usuario que reserva |
| `amount` | bigint | No | Importe en créditos enteros, mayor que 0 |
| `status` | varchar(20) | No | `PENDING`, `CONFIRMED` o `FAILED` |
| `failure_reason` | varchar(30) | Sí | `SEATS_UNAVAILABLE`, `PAYMENT_DECLINED` o `BOOKING_EXPIRED`. Presente solo si el estado es `FAILED` |
| `created_at` | timestamptz | No | Fecha de creación |
| `expires_at` | timestamptz | No | Plazo de la saga |
| `updated_at` | timestamptz | No | Cuándo se confirmó o falló. Hasta entonces, la fecha de creación |
| `version` | bigint | No | Bloqueo optimista |

</details>

<details>
<summary>📋 <b>Columnas de <code>booking_seat</code></b></summary>

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `booking_id` | uuid | No | Clave primaria y foránea a `booking` |
| `seat_number` | varchar(16) | No | Clave primaria: número de asiento |

</details>

---

### 4.3 seat-inventory-service

![seat-inventory-service](docs/images/chip-inventory.svg) **Puerto** 9292 · **Esquema** `inventory`

💺 Aparta, vende y libera asientos, y decide el resultado de la saga. Los asientos cambian con los eventos de Kafka, al vencer una reserva y al reponer la demostración. Su API es solo de consulta.

#### 4.3.1 Endpoints de seat-inventory-service

| Método | Ruta | Acceso | Uso |
|:---:|---|---|---|
| ![GET](docs/images/chip-get.svg) | `/seat-inventory-service/shows/{showId}/seats` | 🌐 Público | Asientos de una función y el estado de cada uno |
| ![GET](docs/images/chip-get.svg) | `/actuator/health` | 🌐 Público | Estado del servicio y de su base de datos |
| ![GET](docs/images/chip-get.svg) | `/actuator/health/liveness` | 🌐 Público | Sonda: el proceso está vivo |
| ![GET](docs/images/chip-get.svg) | `/actuator/health/readiness` | 🌐 Público | Sonda: puede recibir tráfico |
| ![GET](docs/images/chip-get.svg) | `/actuator/info` | 🌐 Público | Versión del servicio y de Java |
| ![GET](docs/images/chip-get.svg) | `/actuator` | 🌐 Público | Índice de los endpoints de Actuator |

```bash
curl http://localhost:9292/seat-inventory-service/shows/SHOW_101/seats
```

La respuesta trae todos los asientos de la función. Este ejemplo está recortado:

```json
{
  "showId": "SHOW_101",
  "seats": [
    { "seatNumber": "A1", "status": "AVAILABLE" },
    { "seatNumber": "A3", "status": "LOCKED" },
    { "seatNumber": "A4", "status": "RESERVED" }
  ]
}
```

1. No dice qué reserva retiene cada asiento.
2. Es una foto del momento: un asiento `AVAILABLE` puede ocuparse justo después. Quien decide es la saga, al apartarlo.
3. Si la función no existe o no tiene asientos responde `404`, con `SHOW_NOT_FOUND` en `errorCode`.

#### 4.3.2 Eventos de seat-inventory-service

| Sentido | Topic | Evento | Efecto |
|:---:|---|---|---|
| ![CONSUME](docs/images/chip-consume.svg) | `movie-booking-events` | `BookingCreatedEvent` | Aparta todos los asientos o ninguno |
| ![CONSUME](docs/images/chip-consume.svg) | `payment-events` | `BookingPaymentEvent` | Vende los asientos o los libera |
| ![PUBLICA](docs/images/chip-publica.svg) | `seat-reserved-topic` | `SeatReservationEvent` | Anuncia cada cambio: ![LOCKED](docs/images/chip-locked.svg) ![REJECTED](docs/images/chip-rejected.svg) ![CONFIRMED](docs/images/chip-confirmed.svg) ![RELEASED](docs/images/chip-released.svg) |

#### 4.3.3 Validaciones de seat-inventory-service

1. **Evento `BookingCreatedEvent`**

   | Campo | Obligatorio | Reglas |
   |---|:---:|---|
   | `bookingId` | ✅ | UUID. Si no lo es, el mensaje va directo al topic `-dlt` |
   | `userId` | ✅ | Hasta 64 caracteres |
   | `showId` | ✅ | Hasta 64 caracteres |
   | `seatIds` | ✅ | Al menos un asiento, de hasta 16 caracteres cada uno |
   | `amount` | ✅ | Mayor que 0 |
   | `expiresAt` | ✅ | Fecha límite de la saga. Si ya pasó, la reserva se rechaza con `BOOKING_EXPIRED` |

2. **Evento `BookingPaymentEvent`**

   | Campo | Obligatorio | Reglas |
   |---|:---:|---|
   | `bookingId` | ✅ | UUID. Si no lo es, el mensaje va directo al topic `-dlt` |
   | `paymentCompleted` | ✅ | `true` si se cobró, `false` si se rechazó |
   | `amount` | ✅ | Mayor que 0 |

3. **Configuración:** las dos propiedades de `app.kafka` deben ser mayores que 0. Las de `app.demo-seats` son obligatorias, aunque la lista de funciones puede estar vacía.

4. **Entidades `Seat` y `SeatReservation`:** antes de guardar comprueban los campos obligatorios y las longitudes de las columnas. `SeatReservation` exige además un importe mayor que 0.

#### 4.3.4 Secuencia y estados de seat-inventory-service

**Apartar los asientos**

```mermaid
%%{init: {'themeVariables': {'noteBkgColor': '#e9eef7', 'noteTextColor': '#0b1457', 'noteBorderColor': '#a9b4d6'}}}%%
sequenceDiagram
    autonumber
    participant K as 📨 Kafka
    box rgba(228, 24, 110, 0.08)
        participant S as 💺 seat-inventory-service
    end
    participant D as 🐘 Esquema inventory

    K->>S: BookingCreatedEvent
    alt Evento no válido
        S->>K: Lo pasa a movie-booking-events-dlt
    else La reserva ya se procesó
        Note over S: Ignora el evento repetido
    else Reserva nueva
        alt Ya venció
            S->>D: seat_reservation REJECTED (BOOKING_EXPIRED)
        else Sigue vigente
            S->>D: Bloquea las filas de los asientos pedidos
            alt Todos están AVAILABLE
                S->>D: Asientos LOCKED y seat_reservation LOCKED
            else Alguno no existe o está ocupado
                S->>D: seat_reservation REJECTED (SEATS_UNAVAILABLE)
            end
        end
        S->>D: Guarda outbox_event en la misma transacción
        S->>K: SeatReservationEvent LOCKED o REJECTED
    end
```

**Cerrar la reserva, por el pago o por vencimiento**

```mermaid
%%{init: {'themeVariables': {'noteBkgColor': '#e9eef7', 'noteTextColor': '#0b1457', 'noteBorderColor': '#a9b4d6'}}}%%
sequenceDiagram
    autonumber
    participant K as 📨 Kafka
    box rgba(228, 24, 110, 0.08)
        participant S as 💺 seat-inventory-service
    end
    participant D as 🐘 Esquema inventory

    K->>S: BookingPaymentEvent
    alt Evento no válido
        S->>K: Lo pasa a payment-events-dlt
    else No existe la reserva o ya no está LOCKED
        Note over S: Ignora el evento
    else Pago aprobado
        S->>D: Asientos RESERVED, reserva CONFIRMED y outbox_event
        S->>K: SeatReservationEvent CONFIRMED
    else Pago rechazado
        S->>D: Asientos AVAILABLE, reserva RELEASED y outbox_event
        S->>K: SeatReservationEvent RELEASED (PAYMENT_DECLINED)
    end

    loop Cada 5 segundos
        S->>D: Busca reservas LOCKED vencidas
        opt Hay alguna, en lotes de 50
            S->>D: Asientos AVAILABLE, reserva RELEASED y outbox_event
            S->>K: SeatReservationEvent RELEASED (BOOKING_EXPIRED)
        end
    end
```

**Estados de `seat_reservation`.** Solo una reserva `LOCKED` puede cambiar, así que el pago y el vencimiento nunca se aplican los dos.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> LOCKED: asientos apartados
    [*] --> REJECTED: no disponibles o vencida
    LOCKED --> CONFIRMED: pago aprobado
    LOCKED --> RELEASED: pago rechazado o vencida
    classDef espera fill:#b45309,color:#fff,stroke:#78350f
    classDef bien fill:#15803d,color:#fff,stroke:#14532d
    classDef mal fill:#b91c1c,color:#fff,stroke:#7f1d1d
    classDef neutro fill:#4b5563,color:#fff,stroke:#1f2937
    classDef devuelto fill:#7e22ce,color:#fff,stroke:#581c87
    class LOCKED espera
    class CONFIRMED bien
    class REJECTED mal
    class RELEASED neutro
```

**Estados de un asiento en `seat_inventory`**

| Estado | Significado |
|---|---|
| ![AVAILABLE](docs/images/chip-available.svg) | Libre |
| ![LOCKED](docs/images/chip-locked.svg) | Apartado mientras se cobra |
| ![RESERVED](docs/images/chip-reserved.svg) | Vendido |

**Reposición de la demostración.** Las tres funciones de demostración solo tienen tres asientos libres cada una. Para que no se agoten, los que compra una reserva vuelven a `AVAILABLE` a los dos minutos, siempre que haya pasado también el plazo de la reserva.

1. La reserva sigue `CONFIRMED` y no se publica ningún evento, porque su saga ya terminó.
2. Solo afecta a las funciones de `app.demo-seats.show-ids`. Los asientos que la demostración carga ya ocupados no cambian.
3. Se desactiva con `DEMO_SHOW_IDS` vacía.

> [!CAUTION]
> Deja `DEMO_SHOW_IDS` vacía si vendes entradas de verdad en funciones con esos identificadores: un asiento repuesto puede venderse otra vez.

#### 4.3.5 Modelo de datos de seat-inventory-service

```mermaid
erDiagram
    show ||--o{ seat_inventory : tiene
    seat_reservation |o--o{ seat_inventory : retiene
    show {
        varchar(64) show_id PK
        varchar(64) theater_id
        varchar(64) screen_id
    }
    seat_reservation {
        uuid booking_id PK
        varchar(64) show_id
        bigint amount
        varchar(16) status
        varchar(32) failure_reason
        timestamptz expires_at
        timestamptz created_at
        timestamptz updated_at
    }
    seat_inventory {
        bigint id PK
        varchar(64) show_id UK, FK
        varchar(16) seat_number UK
        varchar(16) status
        uuid current_booking_id FK
        timestamptz updated_at
    }
    outbox_event {
        bigint id PK
        varchar(255) topic
        varchar(255) message_key
        varchar(255) event_type
        text payload
        timestamptz created_at
        timestamptz failed_at
    }
```

1. **`show`**: cada función, con su cine y su sala.
2. **`seat_inventory`**: una fila por asiento de cada función. La pareja `show_id` y `seat_number` es única.
3. **`seat_reservation`**: resultado de cada reserva, también de las rechazadas. Evita procesar dos veces el mismo evento.
4. **`outbox_event`**: eventos pendientes de enviar, ver [4.1.2](#412-envío-de-eventos).

> [!NOTE]
> Para añadir asientos por SQL, crea antes la función en `show`. Los asientos que la demostración carga ocupados pertenecen a reservas que vencen en el año 9999, así que nunca se liberan.

<details>
<summary>📋 <b>Columnas de <code>show</code></b></summary>

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `show_id` | varchar(64) | No | Clave primaria: función |
| `theater_id` | varchar(64) | No | Cine |
| `screen_id` | varchar(64) | No | Sala |

</details>

<details>
<summary>📋 <b>Columnas de <code>seat_inventory</code></b></summary>

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `id` | bigint, identidad | No | Clave primaria |
| `show_id` | varchar(64) | No | Función. Clave foránea a `show` |
| `seat_number` | varchar(16) | No | Número de asiento |
| `status` | varchar(16) | No | `AVAILABLE`, `LOCKED` (apartado) o `RESERVED` (vendido) |
| `current_booking_id` | uuid | Sí | Reserva que lo retiene. Clave foránea a `seat_reservation`. Nulo solo si está `AVAILABLE` |
| `updated_at` | timestamptz | No | Último cambio |

</details>

<details>
<summary>📋 <b>Columnas de <code>seat_reservation</code></b></summary>

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `booking_id` | uuid | No | Clave primaria: código de la reserva |
| `show_id` | varchar(64) | No | Función pedida. No es clave foránea: también se guarda, rechazada, la reserva de una función que no existe |
| `amount` | bigint | No | Importe en créditos enteros, mayor que 0 |
| `status` | varchar(16) | No | `LOCKED`, `REJECTED`, `CONFIRMED` o `RELEASED` |
| `failure_reason` | varchar(32) | Sí | Presente solo si es `REJECTED` o `RELEASED` |
| `expires_at` | timestamptz | No | Cuándo se liberan los asientos si no se paga |
| `created_at`, `updated_at` | timestamptz | No | Fechas de creación y último cambio |

</details>

Índices adicionales, ambos parciales:

1. `ix_seat_inventory_booking`: asientos retenidos por reserva.
2. `ix_seat_reservation_expiry`: vencimiento de las reservas `LOCKED`.

---

### 4.4 payment-service

![payment-service](docs/images/chip-payment.svg) **Puerto** 9393 · **Esquema** `payment`

💳 Cobra y reembolsa con una pasarela simulada, que rechaza los importes superiores a 2000. No tiene API de negocio: trabaja solo con eventos de Kafka.

#### 4.4.1 Endpoints de payment-service

| Método | Ruta | Acceso | Uso |
|:---:|---|---|---|
| ![GET](docs/images/chip-get.svg) | `/actuator/health` | 🌐 Público | Estado del servicio y de su base de datos |
| ![GET](docs/images/chip-get.svg) | `/actuator/health/liveness` | 🌐 Público | Sonda: el proceso está vivo |
| ![GET](docs/images/chip-get.svg) | `/actuator/health/readiness` | 🌐 Público | Sonda: puede recibir tráfico |
| ![GET](docs/images/chip-get.svg) | `/actuator/info` | 🌐 Público | Versión del servicio y de Java |
| ![GET](docs/images/chip-get.svg) | `/actuator` | 🌐 Público | Índice de los endpoints de Actuator |

```bash
curl http://localhost:9393/actuator/health
```

#### 4.4.2 Eventos de payment-service

| Sentido | Topic | Evento | Efecto |
|:---:|---|---|---|
| ![CONSUME](docs/images/chip-consume.svg) | `seat-reserved-topic` | `SeatReservationEvent` | Cobra con ![LOCKED](docs/images/chip-locked.svg); reembolsa o impide el cobro con ![RELEASED](docs/images/chip-released.svg) |
| ![PUBLICA](docs/images/chip-publica.svg) | `payment-events` | `BookingPaymentEvent` | Anuncia si el cobro se aprobó. El reembolso no se anuncia |

#### 4.4.3 Validaciones de payment-service

1. **Evento `SeatReservationEvent`**

   | Campo | Obligatorio | Reglas |
   |---|:---:|---|
   | `bookingId` | ✅ | UUID. Si no lo es, el mensaje va directo al topic `-dlt` |
   | `status` | ✅ | `LOCKED`, `REJECTED`, `CONFIRMED` o `RELEASED` |
   | `amount` | ✅ | Mayor que 0 |
   | `reason` | Según `status` | Obligatorio con `REJECTED` o `RELEASED`; no se admite con los demás |

2. **Configuración:** las dos propiedades de `app.kafka` deben ser mayores que 0.

3. **Entidad `Payment`:** antes de guardar comprueba los campos obligatorios y que el importe sea mayor que 0.

#### 4.4.4 Secuencia y estados de payment-service

**Cobrar y reembolsar**

```mermaid
%%{init: {'themeVariables': {'noteBkgColor': '#e9eef7', 'noteTextColor': '#0b1457', 'noteBorderColor': '#a9b4d6'}}}%%
sequenceDiagram
    autonumber
    participant K as 📨 Kafka
    box rgba(255, 208, 0, 0.13)
        participant P as 💳 payment-service
    end
    participant D as 🐘 Esquema payment

    K->>P: SeatReservationEvent
    alt Evento no válido
        P->>K: Lo pasa a seat-reserved-topic-dlt
    else LOCKED
        alt La reserva ya tiene un pago
            Note over P: No cobra otra vez
        else Importe de hasta 2000
            P->>D: Guarda payment COMPLETED y outbox_event
            P->>K: BookingPaymentEvent aprobado
        else Importe mayor que 2000
            P->>D: Guarda payment DECLINED y outbox_event
            P->>K: BookingPaymentEvent rechazado
        end
    else RELEASED
        alt El pago está COMPLETED
            P->>D: Estado REFUNDED
        else Todavía no hay pago
            P->>D: Guarda payment CANCELLED, que impide un cobro tardío
        else El pago está en otro estado
            Note over P: No hay nada que reembolsar
        end
    else CONFIRMED o REJECTED
        Note over P: No hace nada
    end
```

**Estados de `payment`**

```mermaid
stateDiagram-v2
    direction LR
    [*] --> COMPLETED: importe hasta 2000
    [*] --> DECLINED: importe mayor que 2000
    [*] --> CANCELLED: liberada antes de cobrar
    COMPLETED --> REFUNDED: reserva liberada
    classDef espera fill:#b45309,color:#fff,stroke:#78350f
    classDef bien fill:#15803d,color:#fff,stroke:#14532d
    classDef mal fill:#b91c1c,color:#fff,stroke:#7f1d1d
    classDef neutro fill:#4b5563,color:#fff,stroke:#1f2937
    classDef devuelto fill:#7e22ce,color:#fff,stroke:#581c87
    class COMPLETED bien
    class DECLINED mal
    class CANCELLED neutro
    class REFUNDED devuelto
```

| Estado | Significado |
|---|---|
| ![COMPLETED](docs/images/chip-completed.svg) | Cobrado |
| ![DECLINED](docs/images/chip-declined.svg) | La pasarela rechazó el importe |
| ![REFUNDED](docs/images/chip-refunded.svg) | Cobrado y devuelto después |
| ![CANCELLED](docs/images/chip-cancelled.svg) | La reserva se liberó antes de cobrar; impide un cobro tardío |

#### 4.4.5 Modelo de datos de payment-service

```mermaid
erDiagram
    payment {
        uuid booking_id PK
        bigint amount
        varchar(20) status
        timestamptz created_at
        timestamptz updated_at
    }
    outbox_event {
        bigint id PK
        varchar(255) topic
        varchar(255) message_key
        varchar(255) event_type
        text payload
        timestamptz created_at
        timestamptz failed_at
    }
```

1. **`payment`**: un pago por reserva como máximo.
2. **`outbox_event`**: eventos pendientes de enviar, ver [4.1.2](#412-envío-de-eventos).

<details>
<summary>📋 <b>Columnas de <code>payment</code></b></summary>

| Columna | Tipo | Nulo | Descripción |
|---|---|---|---|
| `booking_id` | uuid | No | Clave primaria: código de la reserva |
| `amount` | bigint | No | Importe en créditos enteros, mayor que 0 |
| `status` | varchar(20) | No | `COMPLETED`, `DECLINED`, `REFUNDED` o `CANCELLED` (se liberó antes de cobrar) |
| `created_at`, `updated_at` | timestamptz | No | Fechas de creación y último cambio |

</details>

---

### 4.5 showcase-service

![showcase-service](docs/images/chip-showcase.svg) **Puerto** 9494 · **Sin base de datos**

🎨 Página web donde un visitante reserva una butaca y ve la saga paso a paso. Está hecha con plantillas de Thymeleaf y un script pequeño que solo marca el ritmo. El diseño original se explica en [mockups](mockups/README.md).

#### 4.5.1 Endpoints de showcase-service

| Método | Ruta | Uso |
|:---:|---|---|
| ![GET](docs/images/chip-get.svg) | `/` | Cartelera |
| ![GET](docs/images/chip-get.svg) | `/shows/{showId}` | Butacas y elección del final (`?ending=SUCCESS`, `DECLINED`, `TAKEN` u `OUTAGE`) |
| ![POST](docs/images/chip-post.svg) | `/bookings` | Pide la reserva y redirige a su saga |
| ![GET](docs/images/chip-get.svg) | `/bookings/{bookingId}` | La saga. Sin JavaScript, se avanza con los enlaces (`?step=2`) |
| ![GET](docs/images/chip-get.svg) | `/bookings/{bookingId}/steps/{step}` | Fragmento HTML de un paso |
| ![GET](docs/images/chip-get.svg) | `/bookings/{bookingId}/events` | Avisa al navegador de cada paso nuevo (*Server-Sent Events*) |
| ![GET](docs/images/chip-get.svg) | `/bookings/{bookingId}/result` | Resultado y lo que guardó cada servicio. Mientras la saga sigue, redirige a ella |
| ![GET](docs/images/chip-get.svg) | `/actuator/health`, `/actuator/info` | Estado y versión del servicio |

Todas son públicas. Una función o una reserva desconocida responde `404`, unas butacas no válidas `400` y un servicio parado `503`, siempre con una página de error.

#### 4.5.2 Cómo muestra la saga

```mermaid
sequenceDiagram
    autonumber
    actor V as 🧑 Visitante
    participant W as 🎨 showcase-service
    box rgba(228, 24, 110, 0.08)
        participant S as 💺 seat-inventory-service
    end
    box rgba(0, 160, 220, 0.12)
        participant B as 🎫 booking-service
    end
    participant K as 📨 Kafka
    V->>W: Elige una película
    W->>S: GET /seat-inventory-service/shows/{showId}/seats
    S-->>W: Estado de cada butaca
    W-->>V: Plano de la sala
    V->>W: Reserva unas butacas
    W->>S: Comprueba que existen
    S-->>W: Estado de cada butaca
    W->>B: POST /booking-service/bookSeat, con credenciales y precio
    B-->>W: 202 y código de reserva
    W-->>V: Página de la saga
    loop Cada evento de los tres topics
        K-->>W: BookingCreated, SeatReservation o BookingPayment
        W-->>V: Hay un paso nuevo
    end
    W->>B: GET /booking-service/bookings/{id}
    B-->>W: CONFIRMED o FAILED
    W-->>V: Último paso
```

1. **No participa en la saga.** Usa las API de los demás servicios y escucha los eventos, pero no publica en Kafka, y ellos no saben que existe. Si no puede leer un evento, lo registra y sigue: no lo envía a los topics `-dlt`.
2. **Un grupo de Kafka por instancia** (`showcase-` y un identificador al azar), porque cada una necesita todos los eventos. Empieza por los más recientes: no muestra las reservas anteriores a su arranque.
3. **El último paso se consulta**, porque `booking-service` no publica ningún evento cuando cierra la reserva.
4. **A cámara lenta.** La saga real dura unos segundos. La página enseña los eventos reales a un paso cada 2,6 segundos, y se puede pausar o avanzar a mano.
5. **El precio lo fija el servidor**: 1000 créditos por butaca. Del navegador solo llegan la función y las butacas, que se comprueban, y si se eligió el final simulado.
6. **Las butacas son las del inventario.** Se consultan al abrir cada página, así que dos visitantes pueden elegir la misma: la saga decide quién se la queda. Los títulos de las películas son de `showcase-service`.
7. **Sin inventario**, la cartelera se muestra sin el número de butacas libres. El plano de la sala y la reserva responden `503`.

#### 4.5.3 Los cuatro finales

| Final | Qué se pide | ¿Real? |
|---|---|:---:|
| Sale bien | Dos butacas libres, o una si no quedan más: hasta 2000 créditos | ✅ |
| El pago se rechaza | Tres butacas libres: 3000 créditos, por encima del límite de la pasarela | ✅ |
| La butaca está ocupada | Una butaca que ya estaba vendida | ✅ |
| Pagos no responde | Una butaca libre, con `payment-service` parado | 🎭 Simulado |

El último se simula, y la página lo indica, porque un visitante no debe parar un servicio que usan los demás.

Si a una función no le quedan butacas para un final, ese final aparece desactivado hasta que se repongan. La página de resultado propone el siguiente final en una función donde sí sea posible.

---

## 5. 🔧 Configuración

### 5.1 Variables de entorno

Cada servicio las lee del entorno o del archivo `.env`. Las del entorno tienen prioridad.

| Variable | Valor por defecto | Uso |
|---|---|---|
| `DB_PASSWORD` | 🔴 obligatoria | Contraseña de PostgreSQL |
| `BOOKING_API_PASSWORD` | 🔴 obligatoria | Contraseña de la API de reservas |
| `BOOKING_API_USERNAME` | `booking-client` | Usuario de la API de reservas |
| `BOOKING_API_URL` | `http://localhost:9191` | Dirección de `booking-service` para la página web |
| `INVENTORY_API_URL` | `http://localhost:9292` | Dirección de `seat-inventory-service` para la página web |
| `DB_HOST` | `localhost` | Servidor de PostgreSQL |
| `DB_PORT` | `5433` | Puerto de PostgreSQL. No es 5432 para no chocar con una instalación local |
| `DB_NAME` | `moviebooking` | Base de datos |
| `DB_USERNAME` | `moviebooking` | Usuario de PostgreSQL |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Brokers de Kafka |
| `FLYWAY_LOCATIONS` | `classpath:db/migration,classpath:db/demo` | Quita `db/demo` para no cargar asientos de demostración; no borra los ya cargados. La página web necesita esas tres funciones |
| `DEMO_SHOW_IDS` | `SHOW_101,SHOW_202,SHOW_303` | Funciones cuyos asientos vendidos vuelven a quedar libres. Vacía, no se repone ninguno |

### 5.2 Propiedades de la aplicación

| Propiedad | Valor por defecto | Uso |
|---|:---:|---|
| `app.booking.expiration` | `2m` | Plazo de la saga: después se liberan los asientos. Los textos y el final simulado de la página web siempre hablan de dos minutos |
| `app.reservation.expiry-check-interval` | `5s` | Frecuencia con que se buscan reservas vencidas |
| `app.demo-seats.sold-for` | `2m` | Tiempo que un asiento de demostración sigue vendido |
| `app.demo-seats.check-interval` | `10s` | Frecuencia con que se buscan asientos de demostración que reponer |
| `app.outbox.poll-interval` | `500ms` | Frecuencia de envío de eventos a Kafka |
| `app.kafka.partitions` | `3` | Particiones de cada topic |
| `app.kafka.replication-factor` | `1` | Réplicas de cada topic; súbelo fuera de local |
| `app.showcase.seat-price` | `1000` | Precio de cada butaca en la página web |
| `app.showcase.payment-limit` | `2000` | Límite de la pasarela que explica la página web; no cambia el de `payment-service` |
| `app.showcase.outcome-check-interval` | `500ms` | Frecuencia con que la página web consulta el resultado de una saga |

> [!NOTE]
> `showcase-service` tiene toda su configuración en su propio `application.yml`. La configuración común de los demás está en [saga-defaults.yml](shared/movie-booking-commons/src/main/resources/saga-defaults.yml). Sus valores tienen prioridad sobre el `application.yml` de cada servicio, así que cámbialos ahí o con variables de entorno. Cambia `app.kafka` en los dos archivos: todos los servicios declaran los topics, y el primero que arranca fija sus réplicas.

---

## 6. 🔁 Fiabilidad y operación

### 6.1 Garantías

| # | Problema | Solución |
|:---:|---|---|
| 1 | 💥 El servicio se cae entre guardar en la base y publicar en Kafka | *Transactional outbox*: el evento se guarda en la misma transacción que el cambio, y un proceso lo envía después. Si la caída llega justo tras el envío, lo envía otra vez: ver la fila 2 |
| 2 | 👯 Kafka entrega un mensaje dos veces | Los consumidores son idempotentes: cada servicio guarda el estado por reserva e ignora los repetidos |
| 3 | 🏁 Dos personas piden el mismo asiento a la vez | Bloqueo de filas en PostgreSQL y restricción única por función y asiento |
| 4 | ⏰ Pagos no responde y la saga queda a medias | La reserva vence: se liberan los asientos y se reembolsa si se había cobrado. Si quien no responde es inventario, ver [8](#8--límites-conocidos) |
| 5 | 🔌 La base de datos no está disponible | El consumidor reintenta hasta que vuelve, sin perder el mensaje ni el orden |
| 6 | 🧨 Un mensaje no se puede leer, no es válido o no se puede procesar | Pasa al topic `-dlt` y la partición sigue avanzando |

### 6.2 Reintentos

| Error al consumir | Reintentos | Después |
|---|---|---|
| Base de datos no disponible o conflicto de bloqueo | Sin límite, con esperas de 1 a 10 segundos | Continúa por donde iba |
| Mensaje ilegible o que no cumple sus validaciones | Ninguno | Pasa al `-dlt` |
| Cualquier otro | 3, cada segundo | Pasa al `-dlt` |

El primer caso detiene la partición a propósito: seguir con el mensaje siguiente rompería el orden.

### 6.3 Concurrencia y escalado

1. **Consumidores.** Cada servicio de la saga tiene su grupo de Kafka (`movie-booking-group`, `seat-event-group` y `payment-event-group`) y cada topic tres particiones, así que más de tres instancias por servicio no aumentan el paralelismo. No cambies el nombre de un grupo: Kafka le entregaría otra vez todos los eventos guardados.
2. **Outbox.** En cada servicio envía una sola instancia a la vez, gracias a un *advisory lock* de PostgreSQL. Eso conserva el orden y limita el envío: hasta 100 eventos por ciclo, uno tras otro.
3. **Asientos.** Se bloquean siempre ordenados por `id`, lo que evita interbloqueos.
4. **Vencimiento.** Varias instancias pueden ejecutar el proceso a la vez: usa `FOR UPDATE SKIP LOCKED` y lotes de 50 reservas.
5. **Reservas.** `booking` usa bloqueo optimista con la columna `version`.
6. **Página web.** `showcase-service` guarda en memoria las 1000 sagas más recientes. Está pensado para una sola instancia.

### 6.4 Eventos que no caben en Kafka

Un evento del *outbox* que nunca podrá enviarse (por ejemplo, por su tamaño) no bloquea a los demás: se registra con nivel `ERROR` y queda en la tabla `outbox_event` del servicio con la fecha en `failed_at`. Su saga se queda a medias hasta que se envíe.

1. **Búscalo** en el esquema del servicio: `booking`, `inventory` o `payment`.

   ```bash
   docker compose exec postgres psql -U moviebooking -d moviebooking -c "SELECT id, topic, message_key, failed_at FROM booking.outbox_event WHERE failed_at IS NOT NULL"
   ```

2. **Corrige la causa.** El log del servicio la explica, con el mismo `id`.

3. **Vuelve a enviarlo** quitando la fecha. Cambia `ID` por el suyo:

   ```bash
   docker compose exec postgres psql -U moviebooking -d moviebooking -c "UPDATE booking.outbox_event SET failed_at = NULL WHERE id = ID"
   ```

### 6.5 Mensajes en un topic -dlt

> [!WARNING]
> Un mensaje en un `-dlt` indica un error de datos o de programación, y **deja su saga a medias** hasta que se corrija la causa y se vuelva a publicar. Por eso estos topics no caducan. Vigílalos.

| Topic | Evento | Qué queda pendiente |
|---|:---:|---|
| `movie-booking-events-dlt` | cualquiera | La reserva sigue en `PENDING`, sin asientos apartados ni cobro |
| `payment-events-dlt` | cualquiera | Al vencer la reserva se liberan los asientos y se reembolsa |
| `seat-reserved-topic-dlt` | ![LOCKED](docs/images/chip-locked.svg) | Al vencer la reserva se liberan los asientos, sin cobro |
| `seat-reserved-topic-dlt` | ![CONFIRMED](docs/images/chip-confirmed.svg) | La reserva sigue en `PENDING` aunque está cobrada y con asientos vendidos |
| `seat-reserved-topic-dlt` | ![REJECTED](docs/images/chip-rejected.svg) | La reserva sigue en `PENDING`, sin asientos ni cobro |
| `seat-reserved-topic-dlt` | ![RELEASED](docs/images/chip-released.svg) | Falta el reembolso, o la reserva sigue en `PENDING` |

Para recuperar un mensaje:

1. **Míralo**, con su clave y sus cabeceras, que incluyen el error. Sal con Ctrl+C:

   ```bash
   docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic seat-reserved-topic-dlt --from-beginning --formatter-property print.key=true --formatter-property print.headers=true
   ```

2. **Corrige la causa**, en los datos o en el código.

3. **Abre el productor** en el topic original:

   ```bash
   docker compose exec kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic seat-reserved-topic --reader-property parse.headers=true --reader-property parse.key=true --reader-property "headers.delimiter=|" --reader-property "key.separator=|"
   ```

4. **Escribe el mensaje en una línea**, con la cabecera `__TypeId__`, la clave y el contenido originales. Sin esa cabecera no se puede leer. Pulsa Intro para enviarlo y sal con Ctrl+C:

   ```text
   __TypeId__:com.bigfito.events.SeatReservationEvent|CODIGO_DE_RESERVA|{"bookingId":"CODIGO_DE_RESERVA","status":"RELEASED","amount":1000,"reason":"BOOKING_EXPIRED"}
   ```

Repetir un mensaje es seguro: los servicios que ya lo procesaron lo ignoran.

---

## 7. 🧪 Pruebas

```bash
mvn verify
```

Solo hace falta tener Docker en marcha: las pruebas de integración crean su propio PostgreSQL y Kafka con Testcontainers. Detén antes los servicios que hayas arrancado desde sus JAR.

`DatabaseOutageIntegrationTest` para PostgreSQL de verdad para comprobar la garantía 5 de [6.1](#61-garantías). Por eso las pruebas de `payment-service` tardan más y su log muestra errores de conexión: son los esperados.

GitHub Actions repite estas pruebas en Linux con cada subida a `main` y cada *pull request*, según [ci.yml](.github/workflows/ci.yml). También revisa la documentación: enlaces, tablas, imágenes sin uso y que los dos README coincidan. No comprueba los enlaces externos ni que los diagramas se dibujen. Para hacer esa revisión en tu equipo, con Python 3:

```bash
python .github/scripts/check_docs.py
```

---

## 8. 🚧 Límites conocidos

1. 💰 El importe lo envía el cliente de la API y no se contrasta con un precio. La página web sí lo fija en el servidor.
2. 🪪 La API usa una sola credencial técnica: no comprueba que `userId` corresponda a quien llama.
3. 💳 La pasarela de pago es una simulación. Una real necesitaría además una clave de idempotencia en la llamada al proveedor.
4. 📮 Nada vigila los topics `-dlt` automáticamente: una alerta sobre ellos es el siguiente paso natural.
5. 🐘 Los tres servicios comparten instancia y usuario de PostgreSQL. Fuera de local, conviene un usuario por servicio con acceso solo a su esquema.
6. 🧱 El Kafka local no permite borrar topics: con los datos en una carpeta de Windows, hacerlo detiene el broker y ya no arranca.
7. 🏠 Kafka y PostgreSQL se ejecutan en local con un solo nodo y sin cifrado.
8. 🎨 El plano de la sala no se actualiza solo: enseña las butacas como estaban al abrir la página. Si mientras tanto alguien se queda con una butaca libre, o se repone una vendida, la saga termina con un final distinto del elegido.
9. 🌐 La página web no limita cuántas reservas hace un visitante. Conviene añadirlo antes de publicarla en Internet.
10. ⏰ El plazo de una reserva lo aplica `seat-inventory-service`. Si está parado, las reservas nuevas siguen en `PENDING` hasta que vuelve y las rechaza por vencidas.

---

## 9. 📄 Licencia

[MIT](LICENSE) © Adolfo Orozco, salvo los fragmentos que proceden de [saga-choreography](https://github.com/Java-Techie-jt/saga-choreography), de Java Techie, publicado sin licencia.
