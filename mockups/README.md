# Cine Tres Tintas: diseño original del frontend

> **Estado:** este diseño se aprobó y ya está construido en [services/showcase](../services/showcase). Para usar la página real, sigue la [primera ejecución](../README.md#32-primera-ejecución) y abre <http://localhost:9494>. Aquí se conserva la propuesta original: sus capturas y su prototipo usan datos simulados.

Propuesta de diseño para que cualquiera compre una entrada desde el navegador y vea cómo tres servicios se coordinan con una saga coreografiada.

**Para ver el prototipo:** abre [index.html](index.html) en el navegador. Es un prototipo navegable con datos simulados: no llama a los servicios ni necesita instalar nada. Las tipografías se cargan de Google Fonts; sin conexión se usan las del sistema.

## 1. La idea

El Technicolor clásico filmaba tres tiras de película a la vez, una por color. La imagen solo existía cuando las tres encajaban.

Aquí cada servicio imprime una tinta de tu entrada:

| Servicio | Tinta | Qué significa que imprima |
|---|---|---|
| Reservas (`booking-service`) | Cian | Tu pedido quedó anotado |
| Inventario (`seat-inventory-service`) | Magenta | Tus butacas están apartadas o vendidas |
| Pagos (`payment-service`) | Amarillo | El importe está cobrado |

La entrada muestra el estado de la saga sin explicarlo:

1. **Trama de puntos:** el paso es provisional (`PENDING`, `LOCKED`).
2. **Tinta plena:** el paso es definitivo.
3. **Tinta que desaparece:** compensación. Si el pago se rechaza, Inventario retira el magenta.
4. **Solo cian al final:** la reserva falló, pero queda constancia, igual que en la base de datos.

## 2. Pantallas

### 2.1 Cartelera

Los carteles están fuera de registro. Al señalar uno, sus tres tintas encajan.

![Cartelera](pantallas/1-cartelera.png)

### 2.2 Butacas

Usa las butacas de demostración del proyecto. El visitante elige asientos o, directamente, el final que quiere ver.

![Elección de butacas](pantallas/2-butacas.png)

### 2.3 La saga

Una tira por servicio y el tiempo de izquierda a derecha. Los avisos saltan de una tira a otra y la entrada se imprime a la vez. *Detalles técnicos* muestra u oculta el evento, su topic y su contenido.

![Saga en marcha](pantallas/3-saga-en-marcha.png)

La compensación, cuando el pago se rechaza:

![Compensación](pantallas/4-saga-compensacion.png)

El vencimiento, cuando Pagos no responde:

![Plazo vencido](pantallas/5-saga-plazo-vencido.png)

### 2.4 Resultado

![Entrada confirmada](pantallas/6-entrada-confirmada.png)

![Entrada fallida](pantallas/7-entrada-fallida.png)

### 2.5 Móvil

Las tiras se convierten en una escalera vertical y la entrada queda arriba.

![Versión móvil](pantallas/8-movil.png)

## 3. Los cuatro finales

| Final | Cómo se provoca | Recorrido |
|---|---|---|
| Sale bien | Una o dos butacas (hasta 2000 créditos) | `PENDING`, `LOCKED`, `COMPLETED`, `CONFIRMED` |
| El pago se rechaza | Tres butacas (3000 créditos) | `PENDING`, `LOCKED`, `DECLINED`, `RELEASED`, `FAILED` |
| La butaca está ocupada | Una butaca ya vendida | `PENDING`, `REJECTED`, `FAILED` |
| Pagos no responde | Servicio parado durante dos minutos | `PENDING`, `LOCKED`, `RELEASED`, `FAILED` |

Los estados, eventos, topics, butacas y el límite de 2000 son los del proyecto. Los títulos de las películas, el precio de 1000 créditos por butaca y el nombre del cine son inventados.

## 4. Sistema visual

| Color | Valor | Uso |
|---|---|---|
| Cian | `#00a0dc` | Reservas |
| Magenta | `#e4186e` | Inventario y butaca elegida |
| Amarillo | `#ffd000` | Pagos |
| Sobreimpresión | `#0b1457` | Textos y botones. Se acerca al azul que dan cian y magenta superpuestos |
| Papel | `#ffffff` | Fondo |
| Mesa de luz | `#e9eef7` | Zonas secundarias |

- **Tipografía:** la familia Sofia Sans en tres anchos. *Extra Condensed* para titulares, *Condensed* para datos y la normal para leer.
- **Accesibilidad:** los textos tienen un contraste de 4,5 a 1 o superior, los estados siempre llevan texto además de color, y todo se maneja con teclado. Con *movimiento reducido*, la saga avanza solo a mano.
- **Movimiento:** solo se mueven las tintas.

Los diagramas y las etiquetas del [README principal](../README.md) usan estos mismos colores para identificar cada servicio. Los estados conservan verde, ámbar y rojo.

## 5. Qué faltaba en el backend

> **Estado:** los cinco puntos están resueltos. [services/showcase](../services/showcase) lleva este diseño a plantillas de Thymeleaf y [services/seat-inventory](../services/seat-inventory) permite consultar las butacas y repone las de demostración. Las dos decisiones se tomaron como se proponía. El texto siguiente es la propuesta original.

Hoy la API solo permite crear una reserva y consultar si está `PENDING`, `CONFIRMED` o `FAILED`. Para que las pantallas funcionen con datos reales hace falta:

| # | Necesidad | Motivo |
|:---:|---|---|
| 1 | Contar la saga paso a paso | Ningún endpoint muestra los pasos intermedios |
| 2 | Consultar las butacas | `seat-inventory-service` no tiene API de negocio |
| 3 | Guardar las credenciales fuera del navegador | La API usa HTTP Basic, y en una página pública la contraseña quedaría a la vista |
| 4 | Fijar el precio en el servidor | La API acepta el importe que envía el cliente |
| 5 | Reponer butacas | Solo hay tres libres por función: se agotarían con pocas visitas |

**Propuesta:** un cuarto servicio, `showcase`, que sirva el frontend y haga de intermediario.

1. Escucha los tres topics con su propio grupo de Kafka y envía los pasos al navegador con *Server-Sent Events*.
2. Llama a `booking-service` con las credenciales y fija el precio.
3. No cambia la saga: los servicios actuales no sabrían que existe.

Las butacas necesitan además un endpoint de consulta en `seat-inventory-service`, para respetar la regla de no leer tablas ajenas, y una forma de reponerlas.

Dos decisiones quedan abiertas:

- **Velocidad:** la saga real dura unos dos segundos. La propuesta es recibir los eventos reales y mostrarlos a cámara lenta.
- **Pagos parado:** un visitante no debería poder parar un servicio compartido. Ese final puede quedar como simulación, indicándolo en pantalla.

## 6. Archivos

| Archivo | Contenido |
|---|---|
| [index.html](index.html) | Página del prototipo |
| [estilos.css](estilos.css) | Sistema visual |
| [carteles.js](carteles.js) | Carteles dibujados en tres separaciones de color |
| [datos.js](datos.js) | Funciones, butacas y guion de cada final |
| [app.js](app.js) | Pantallas y navegación |
| [pantallas/](pantallas/) | Capturas para revisar sin abrir el prototipo |
