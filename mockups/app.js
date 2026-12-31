// Prototipo navegable. La dirección guarda el estado, así que cada pantalla se puede enlazar:
//   #cartelera   #butacas/SHOW_101/pago   #saga/SHOW_101/pago/4   #resultado/SHOW_101/pago
const pantalla = document.getElementById('pantalla');
const sinMovimiento = matchMedia('(prefers-reduced-motion: reduce)').matches;
const RITMO = 2600; // La saga real tarda unos 2 s; aquí se ve a cámara lenta.

let elegidas = [];
let reloj = null;
let detalles = true;

const TINTAS = ['c', 'm', 'y'];
const tintasDe = ([c, m, y]) => ({ c, m, y });
const ir = (...partes) => { location.hash = partes.join('/'); };
const total = () => elegidas.length * PRECIO;

/* ---------- Piezas ---------- */

function entrada(funcion, butacas, tintas, sello, clase = '') {
  const f = FUNCIONES[funcion];
  return `<article class="entrada ${clase}">
    <div class="impresion">${cartel(funcion, tintas)}</div>
    <div class="talon">
      <h2>${f.titulo}</h2>
      <dl>
        <div><dt>Sala</dt><dd>${f.sala.replace('Sala ', '')}</dd></div>
        <div><dt>${butacas.length > 1 ? 'Butacas' : 'Butaca'}</dt><dd>${butacas.join(' ') || 'Sin elegir'}</dd></div>
        <div><dt>Créditos</dt><dd>${butacas.length * PRECIO}</dd></div>
      </dl>
      ${sello ? `<p class="sello ${sello.clase}">${sello.texto}</p>` : ''}
    </div>
  </article>`;
}

function butaca(nombre, estado) {
  const marcada = elegidas.includes(nombre);
  const texto = marcada ? 'Elegida' : { libre: 'Libre', apartada: 'Apartada', vendida: 'Vendida' }[estado];
  return `<button class="butaca ${estado}" data-butaca="${nombre}" aria-pressed="${marcada}" ${estado === 'libre' || marcada ? '' : 'disabled'}>
    <svg viewBox="0 0 120 116" aria-hidden="true">
      <path class="respaldo" d="M24 70V26Q24 6 46 6H74Q96 6 96 26V70Z"/>
      <path class="asiento" d="M6 54Q6 44 15 44T24 54V72H96V54Q96 44 105 44T114 54V92Q114 104 102 104H18Q6 104 6 92Z"/>
    </svg>
    <b>${nombre}</b><span>${texto}</span>
  </button>`;
}

/* ---------- Pantallas ---------- */

function cartelera() {
  pantalla.className = 'cartelera';
  pantalla.innerHTML = `
    <div class="entradilla">
      <h1>Una entrada de cine, tres servicios y nadie al mando</h1>
      <p>Compra una entrada y mira cómo se ponen de acuerdo. Cada servicio imprime una tinta: si las tres encajan, tienes butaca. Si el pago falla, Inventario retira la suya y la butaca queda libre.</p>
    </div>
    <ul class="funciones">${Object.entries(FUNCIONES).map(([id, f]) => `
      <li><a href="#butacas/${id}/ok">
        ${cartel(id)}
        <h2>${f.titulo}</h2>
        <p>${f.sala}, ${Object.values(f.butacas).filter(e => e === 'libre').length} butacas libres</p>
        <span class="boton">Elegir butacas</span>
      </a></li>`).join('')}
    </ul>
    <section class="reparto">
      <h2>Quién imprime qué</h2>
      <ul>${TINTAS.map(t => `<li class="${t}"><h3>${SERVICIOS[t].nombre}</h3><p>${SERVICIOS[t].hace}</p><small>${SERVICIOS[t].tecnico}</small></li>`).join('')}</ul>
      <p class="moraleja">Ninguno llama a otro. Cada uno hace su parte, deja un aviso y sigue con lo suyo. A eso se le llama saga coreografiada.</p>
    </section>`;
}

function butacas(funcion, final) {
  const f = FUNCIONES[funcion];
  const pinta = () => {
    const pide = final === 'vencida' ? 'vencida' : elegidas.some(b => f.butacas[b] !== 'libre') ? 'ocupada' : total() > LIMITE ? 'pago' : 'ok';
    pantalla.innerHTML = `
      <section class="sala">
        <a class="volver" href="#cartelera">Volver a la cartelera</a>
        <h1>${f.titulo}</h1>
        <div class="telon" aria-hidden="true">Pantalla</div>
        <div class="fila" role="group" aria-label="Butacas">${Object.entries(f.butacas).map(([b, e]) => butaca(b, e)).join('')}</div>
        <fieldset class="finales">
          <legend>¿Qué final quieres ver?</legend>
          ${Object.entries(FINALES).map(([id, nombre]) => `<button data-final="${id}" aria-pressed="${id === pide}">${nombre}</button>`).join('')}
          <p>${{
            ok: `Hasta ${LIMITE} créditos, el pago se aprueba.`,
            pago: `Tres butacas suman ${3 * PRECIO} créditos y la pasarela simulada rechaza más de ${LIMITE}.`,
            ocupada: `Pedimos ${elegidas.join(' ')} a propósito, aunque ya está vendida.`,
            vencida: 'Paramos el servicio de pagos para ver qué pasa cuando se acaba el plazo.'
          }[pide]}</p>
        </fieldset>
      </section>
      <aside class="pedido">
        ${entrada(funcion, elegidas, { c: 'nada', m: 'nada', y: 'nada' }, null)}
        <button class="boton grande" data-reservar="${pide}" ${elegidas.length ? '' : 'disabled'}>${elegidas.length ? `Reservar por ${total()} créditos` : 'Elige una butaca'}</button>
      </aside>`;
  };
  pantalla.className = 'butacas';
  elegidas = butacasPara(funcion, final);
  pinta();
  pantalla.onclick = ({ target }) => {
    const boton = target.closest('button');
    if (!boton) return;
    const { butaca: b, final: otro, reservar } = boton.dataset;
    if (reservar) return ir('saga', funcion, reservar, 1);
    if (otro) return ir('butacas', funcion, otro);
    if (final === 'vencida' || elegidas.some(x => f.butacas[x] !== 'libre')) { final = 'ok'; elegidas = elegidas.filter(x => f.butacas[x] === 'libre'); }
    elegidas = elegidas.includes(b) ? elegidas.filter(x => x !== b) : [...elegidas, b].sort();
    pinta();
    pantalla.querySelector(`[data-butaca="${b}"]`).focus();
  };
}

/** Tres tiras de película sincronizadas: una por servicio, con el tiempo de izquierda a derecha. */
function tiras(pasos, n) {
  const fotograma = (p, i) => `<div class="fotograma ${p.en} ${p.deshace ? 'deshace' : ''} ${p.falla ? 'falla' : ''} ${i + 1 === n ? 'actual' : ''}" style="--col:${i}">
      <b>${p.hace}</b><span>${p.estado}</span></div>`;
  const aviso = (p, i) => {
    if (!p.aviso && !p.espera) return '';
    const siguiente = pasos[i + 1].en, baja = 'cmy'.indexOf(siguiente) > 'cmy'.indexOf(p.en);
    const hueco = [p.en, siguiente].includes('c') ? 0 : 1;
    return `<div class="salto ${baja ? 'baja' : 'sube'} ${p.espera ? 'espera' : ''} ${i + 2 === n ? 'actual' : ''}" style="--col:${i};--hueco:${hueco}">
      <b>${p.aviso ? p.aviso.nombre : p.espera}</b><span>${p.aviso ? p.aviso.evento : 'sin aviso'}</span></div>`;
  };
  return `<div class="mesa" style="--pasos:5">
    ${TINTAS.map((t, i) => `<div class="tira ${t}" style="--fila:${i}"><p><b>${SERVICIOS[t].nombre}</b><small>${SERVICIOS[t].tecnico}</small></p></div>`).join('')}
    ${pasos.slice(0, n).map(fotograma).join('')}
    ${pasos.slice(0, n - 1).map(aviso).join('')}
  </div>`;
}

/** La misma historia para pantallas estrechas: un paso debajo de otro. */
function escalera(pasos, n) {
  return `<ol class="escalera">${pasos.slice(0, n).map((p, i) => `
    <li class="${p.en} ${p.deshace ? 'deshace' : ''} ${i + 1 === n ? 'actual' : ''}">
      <div><small>${SERVICIOS[p.en].nombre}</small><b>${p.hace}</b><span>${p.estado}</span></div>
      ${i + 1 < n ? `<p>${p.aviso ? p.aviso.nombre : `Pasan ${p.espera}`}</p>` : ''}
    </li>`).join('')}</ol>`;
}

function mensaje(p) {
  if (!p.aviso) return `<section class="mensaje vacio"><h2>${p.espera ? 'Nadie publica nada' : 'La saga ha terminado'}</h2><p>${p.espera ? 'El último aviso sigue guardado en su topic.' : 'No quedan avisos por enviar.'}</p></section>`;
  return `<section class="mensaje"><h2>Aviso publicado: ${p.aviso.nombre.toLowerCase()}</h2>
    <p>${p.aviso.evento} en ${p.aviso.topic}</p>
    <dl>${Object.entries(p.aviso.datos).filter(([, v]) => v !== null).map(([k, v]) => `<div><dt>${k}</dt><dd>${k === 'bookingId' ? '0b7c0c3e…7a11' : Array.isArray(v) ? v.join(', ') : v}</dd></div>`).join('')}</dl></section>`;
}

function saga(funcion, final, paso, parada) {
  const pide = elegidas.length ? elegidas : butacasPara(funcion, final);
  elegidas = pide;
  const pasos = pasosDe(final, funcion, pide);
  const n = Math.min(Math.max(+paso || 1, 1), pasos.length), p = pasos[n - 1], fin = n === pasos.length;
  const quieta = parada === 'pausa' || sinMovimiento;
  pantalla.className = `saga ${detalles ? 'con-detalles' : ''}`;
  pantalla.innerHTML = `
    <div class="relato" aria-live="polite"><h1>${p.titulo}</h1><p>${p.texto}</p></div>
    <div class="pelicula">${tiras(pasos, n)}${escalera(pasos, n)}
      <div class="mandos">
        <button data-a="${n - 1}" ${n === 1 ? 'disabled' : ''}>Anterior</button>
        ${fin ? '' : `<button data-pausa>${quieta ? 'Reproducir' : 'Pausar'}</button>`}
        ${fin ? `<button class="boton" data-resultado>Ver mi entrada</button>` : `<button data-a="${n + 1}">Siguiente</button>`}
        <label><input type="checkbox" data-detalles ${detalles ? 'checked' : ''}> Detalles técnicos</label>
        <p>Paso ${n} de ${pasos.length}, a cámara lenta</p>
      </div>
      ${mensaje(p)}
    </div>
    ${entrada(funcion, pide, tintasDe(p.tintas), {
      texto: fin ? (final === 'ok' ? 'Confirmada' : 'Fallida') : 'Pendiente', clase: fin ? (final === 'ok' ? 'bien' : 'mal') : ''
    })}`;
  pantalla.onclick = ({ target }) => {
    const b = target.closest('button, input');
    if (!b) return;
    if ('detalles' in b.dataset) { detalles = b.checked; return pantalla.classList.toggle('con-detalles', detalles); }
    if ('resultado' in b.dataset) return ir('resultado', funcion, final);
    if ('pausa' in b.dataset) return quieta ? ir('saga', funcion, final, n + 1) : ir('saga', funcion, final, n, 'pausa');
    ir('saga', funcion, final, b.dataset.a, 'pausa');
  };
  if (!quieta && !fin) reloj = setTimeout(() => ir('saga', funcion, final, n + 1), RITMO);
}

function resultado(funcion, final) {
  const pide = elegidas.length ? elegidas : butacasPara(funcion, final);
  const r = resultadoDe(final, pide), bien = final === 'ok';
  const otro = Object.keys(FINALES)[(Object.keys(FINALES).indexOf(final) + 1) % 4];
  pantalla.className = 'resultado';
  pantalla.innerHTML = `
    ${entrada(funcion, pide, tintasDe(pasosDe(final, funcion, pide).at(-1).tintas), { texto: bien ? 'Confirmada' : 'Fallida', clase: bien ? 'bien' : 'mal' }, 'ancha')}
    <section class="desenlace">
      <h1>${r.titulo}</h1>
      <p>${r.texto}</p>
      <h2>Lo que guardó cada servicio</h2>
      <ul>${TINTAS.map(t => `<li class="${t}"><b>${SERVICIOS[t].nombre}</b><span>${r.queda[t][1]}</span><small>${r.queda[t][0]}</small></li>`).join('')}</ul>
      <p class="acciones">
        <a class="boton" href="#butacas/${funcion}/${otro}">Probar otro final: ${FINALES[otro].toLowerCase()}</a>
        <a href="#saga/${funcion}/${final}/1">Ver la repetición</a>
      </p>
    </section>`;
}

/* ---------- Navegación ---------- */

let anterior = '';
function muestra() {
  clearTimeout(reloj);
  pantalla.onclick = null;
  const [nombre, funcion, final, ...resto] = location.hash.slice(1).split('/');
  const valida = FUNCIONES[funcion] && FINALES[final];
  if (valida && nombre === 'butacas') butacas(funcion, final);
  else if (valida && nombre === 'saga') {
    if (anterior !== 'butacas' && anterior !== 'saga' && anterior !== 'resultado') elegidas = [];
    saga(funcion, final, ...resto);
  } else if (valida && nombre === 'resultado') resultado(funcion, final);
  else cartelera();
  if (nombre !== anterior) { scrollTo(0, 0); if (anterior) pantalla.focus({ preventScroll: true }); }
  anterior = nombre;
}
addEventListener('hashchange', muestra);
muestra();
