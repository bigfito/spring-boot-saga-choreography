// Datos del prototipo. Funciones, butacas, estados, topics y eventos son los del proyecto; títulos y precios son inventados.
const PRECIO = 1000;
const LIMITE = 2000; // SimulatedPaymentGateway.MAX_AMOUNT
const CODIGO = '0b7c0c3e-6d6a-4a0e-9a52-0d3f5f6f7a11';

const FUNCIONES = {
  SHOW_101: { titulo: 'Último tren a Marte', sala: 'Sala 1', butacas: { A1: 'libre', A2: 'libre', A3: 'apartada', A4: 'vendida', A5: 'libre' } },
  SHOW_202: { titulo: 'Marea alta', sala: 'Sala 2', butacas: { B1: 'libre', B2: 'libre', B3: 'apartada', B4: 'libre', B5: 'vendida' } },
  SHOW_303: { titulo: 'La relojera de Lisboa', sala: 'Sala 3', butacas: { C1: 'libre', C2: 'apartada', C3: 'libre', C4: 'vendida', C5: 'libre' } }
};

const SERVICIOS = {
  c: { nombre: 'Reservas', tecnico: 'booking-service', tinta: 'cian', hace: 'Anota tu pedido y te da un código.' },
  m: { nombre: 'Inventario', tecnico: 'seat-inventory-service', tinta: 'magenta', hace: 'Aparta tus butacas y las vende si el pago sale bien.' },
  y: { nombre: 'Pagos', tecnico: 'payment-service', tinta: 'amarillo', hace: 'Cobra el importe, o lo devuelve si la reserva no llega a buen fin.' }
};

const FINALES = {
  ok: 'Sale bien',
  pago: 'El pago se rechaza',
  ocupada: 'La butaca está ocupada',
  vencida: 'Pagos no responde'
};

/** Butacas que provocan cada final con las reglas reales del proyecto. */
function butacasPara(funcion, final) {
  const con = estado => Object.entries(FUNCIONES[funcion].butacas).filter(([, e]) => e === estado).map(([b]) => b);
  return { ok: con('libre').slice(0, 2), pago: con('libre'), ocupada: con('vendida'), vencida: con('libre').slice(0, 1) }[final];
}

const lista = b => b.length < 2 ? b.join('') : `${b.slice(0, -1).join(', ')} y ${b.at(-1)}`;

/** Pasos de la saga. Cada paso ocurre en un servicio (c, m, y) y puede publicar un evento que despierta a otro. */
function pasosDe(final, funcion, butacas) {
  const importe = butacas.length * PRECIO, cuales = lista(butacas), varias = butacas.length > 1;
  const reserva = (status, reason = null) => ({ topic: 'seat-reserved-topic', evento: 'SeatReservationEvent', datos: { bookingId: CODIGO, status, amount: importe, reason } });
  const cobro = ok => ({ topic: 'payment-events', evento: 'BookingPaymentEvent', datos: { bookingId: CODIGO, paymentCompleted: ok, amount: importe } });

  const crea = {
    en: 'c', hace: 'Guarda tu reserva', estado: 'PENDING', tintas: ['trama', 'nada', 'nada'],
    titulo: 'Reservas anota tu pedido', texto: 'Ya tienes un código. Reservas deja un aviso y no espera a nadie.',
    aviso: { a: 'm', nombre: 'Reserva creada', topic: 'movie-booking-events', evento: 'BookingCreatedEvent',
      datos: { bookingId: CODIGO, userId: 'visitante', showId: funcion, seatIds: butacas, amount: importe, expiresAt: 'dentro de 2 min' } }
  };
  const aparta = {
    en: 'm', hace: `Aparta ${cuales}`, estado: 'LOCKED', tintas: ['trama', 'trama', 'nada'],
    titulo: `Inventario aparta ${cuales}`, texto: `Nadie más puede ${varias ? 'comprarlas' : 'comprarla'} mientras se cobra. Todavía no ${varias ? 'son tuyas' : 'es tuya'}.`,
    aviso: { a: 'y', nombre: 'Butacas apartadas', ...reserva('LOCKED') }
  };
  const falla = (titulo, texto) => ({
    en: 'c', hace: 'Cierra la reserva', estado: 'FAILED', tintas: ['plena', 'nada', 'nada'], titulo, texto
  });

  return {
    ok: [crea, aparta,
      { en: 'y', hace: `Cobra ${importe}`, estado: 'COMPLETED', tintas: ['trama', 'trama', 'plena'],
        titulo: `Pagos cobra ${importe} créditos`, texto: 'Es el único servicio que sabe de dinero. Avisa del resultado y termina.',
        aviso: { a: 'm', nombre: 'Pago aprobado', ...cobro(true) } },
      { en: 'm', hace: `Vende ${cuales}`, estado: 'CONFIRMED', tintas: ['trama', 'plena', 'plena'],
        titulo: `Inventario vende ${cuales}`, texto: `El pago llegó a tiempo: ${varias ? 'las butacas ya son tuyas' : 'la butaca ya es tuya'}. Inventario decide cómo acaba la reserva.`,
        aviso: { a: 'c', nombre: 'Reserva confirmada', ...reserva('CONFIRMED') } },
      { en: 'c', hace: 'Confirma la reserva', estado: 'CONFIRMED', tintas: ['plena', 'plena', 'plena'],
        titulo: 'Las tres tintas encajan', texto: 'Tres servicios, cuatro avisos y ningún director.' }],
    pago: [crea, aparta,
      { en: 'y', hace: 'Rechaza el cobro', estado: 'DECLINED', falla: true, tintas: ['trama', 'trama', 'nada'],
        titulo: 'Pagos rechaza el cobro', texto: `La pasarela simulada no acepta más de ${LIMITE} créditos y pediste ${importe}.`,
        aviso: { a: 'm', nombre: 'Pago rechazado', ...cobro(false) } },
      { en: 'm', hace: `Libera ${cuales}`, estado: 'RELEASED', deshace: true, tintas: ['trama', 'nada', 'nada'],
        titulo: `Inventario suelta ${cuales}`, texto: 'Esto es la compensación: el servicio deshace lo que ya había hecho y retira su tinta.',
        aviso: { a: 'c', nombre: 'Butacas liberadas', ...reserva('RELEASED', 'PAYMENT_DECLINED') } },
      falla('Reservas cierra el pedido', 'Queda constancia del intento, pero ni butacas ni cobro.')],
    ocupada: [crea,
      { en: 'm', hace: `${cuales} no está libre`, estado: 'REJECTED', falla: true, tintas: ['trama', 'nada', 'nada'],
        titulo: 'Inventario dice que no', texto: `${cuales} ya tiene dueño. No hay nada que deshacer porque no llegó a apartar nada.`,
        aviso: { a: 'c', nombre: 'Reserva rechazada', ...reserva('REJECTED', 'SEATS_UNAVAILABLE') } },
      falla('Reservas cierra el pedido', 'Pagos no hizo nada: nadie apartó butacas que cobrar.')],
    vencida: [crea, aparta,
      { en: 'y', hace: 'Está parado', estado: 'Sin respuesta', falla: true, tintas: ['trama', 'trama', 'nada'], espera: '2 minutos',
        titulo: 'Pagos no contesta', texto: 'El aviso no se pierde: espera en Kafka. Pero la reserva tiene dos minutos para completarse.' },
      { en: 'm', hace: `Libera ${cuales}`, estado: 'RELEASED', deshace: true, tintas: ['trama', 'nada', 'nada'],
        titulo: 'Se acabó el plazo', texto: `Inventario suelta ${cuales} por su cuenta, sin que nadie se lo pida.`,
        aviso: { a: 'c', nombre: 'Plazo vencido', ...reserva('RELEASED', 'BOOKING_EXPIRED') } },
      falla('Reservas cierra el pedido', 'Si Pagos vuelve y llega a cobrar, recibirá también este aviso y devolverá el dinero.')]
  }[final];
}

/** Lo que se cuenta al terminar. */
function resultadoDe(final, butacas) {
  const cuales = lista(butacas), importe = butacas.length * PRECIO;
  return {
    ok: { titulo: 'Tu entrada está confirmada', texto: 'Las tres tintas encajaron. Cada servicio hizo su parte y avisó al siguiente.',
      queda: { c: ['CONFIRMED', 'Reserva confirmada'], m: ['CONFIRMED', `${cuales} ${butacas.length > 1 ? 'vendidas' : 'vendida'}`], y: ['COMPLETED', `${importe} créditos cobrados`] } },
    pago: { titulo: 'No hubo reserva: el pago se rechazó', texto: `No se cobró nada y ${cuales} vuelven a estar libres. Pide una o dos butacas para no pasar de ${LIMITE} créditos.`,
      queda: { c: ['FAILED', 'Reserva fallida, con su motivo'], m: ['RELEASED', `${cuales} libres otra vez`], y: ['DECLINED', 'Cobro rechazado, nada que devolver'] } },
    ocupada: { titulo: `No hubo reserva: ${cuales} está ocupada`, texto: 'No se cobró nada. Elige otra butaca de la misma función.',
      queda: { c: ['FAILED', 'Reserva fallida, con su motivo'], m: ['REJECTED', 'Petición rechazada'], y: ['', 'Nunca participó'] } },
    vencida: { titulo: 'No hubo reserva: se acabó el tiempo', texto: `Pagos no contestó en dos minutos y ${cuales} vuelve a estar libre. Puedes intentarlo de nuevo.`,
      queda: { c: ['FAILED', 'Reserva fallida, con su motivo'], m: ['RELEASED', `${cuales} libre otra vez`], y: ['', 'Al volver, devolverá el cobro si llega a hacerlo'] } }
  }[final];
}
