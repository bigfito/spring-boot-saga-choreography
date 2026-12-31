// Carteles dibujados en tres separaciones de color. Cada capa se multiplica sobre las otras, como en una imprenta.
// El blanco dentro de una capa significa «aquí esta tinta no imprime».
const CARTELES = {
  SHOW_101: {
    c: `<path d="M0 0H400V265C340 310 270 320 210 290C150 260 80 250 0 300Z"/>
        <circle cx="272" cy="142" r="98" fill="#fff"/>
        <g fill="#fff"><circle cx="48" cy="52" r="4"/><circle cx="118" cy="104" r="3"/><circle cx="84" cy="182" r="5"/><circle cx="150" cy="34" r="3"/><circle cx="374" cy="30" r="4"/><circle cx="26" cy="128" r="3"/></g>
        <path d="M0 362C110 306 250 396 400 330V420H0Z" fill-opacity=".85"/>
        <path d="M40 262h92v50H40zM140 262h92v50h-92zM240 262h64q46 6 54 50H240z"/><rect y="314" width="400" height="6"/>
        <g fill="#fff"><path d="M52 272h18v18H52zM78 272h18v18H78zM104 272h18v18h-18zM152 272h18v18h-18zM178 272h18v18h-18zM204 272h18v18h-18zM254 272h18v18h-18zM282 272h26l12 18h-38z"/></g>`,
    m: `<path fill-opacity=".62" d="M0 0H400V265C340 310 270 320 210 290C150 260 80 250 0 300Z"/>
        <circle cx="272" cy="142" r="98" fill="#fff"/><circle cx="272" cy="142" r="98" fill-opacity=".6"/>
        <circle cx="238" cy="108" r="20"/><circle cx="306" cy="172" r="28"/><circle cx="306" cy="92" r="10"/><circle cx="232" cy="188" r="12"/>
        <g fill="#fff"><circle cx="48" cy="52" r="4"/><circle cx="118" cy="104" r="3"/><circle cx="84" cy="182" r="5"/><circle cx="150" cy="34" r="3"/><circle cx="374" cy="30" r="4"/><circle cx="26" cy="128" r="3"/></g>
        <path fill-opacity=".85" d="M0 300C80 250 150 260 210 290C270 320 340 310 400 265V420H0Z"/>
        <path d="M0 362C110 306 250 396 400 330V420H0Z"/>
        <path d="M40 262h92v50H40zM140 262h92v50h-92zM240 262h64q46 6 54 50H240z"/><rect y="314" width="400" height="6"/>
        <g fill="#fff"><path d="M52 272h18v18H52zM78 272h18v18H78zM104 272h18v18h-18zM152 272h18v18h-18zM178 272h18v18h-18zM204 272h18v18h-18zM254 272h18v18h-18zM282 272h26l12 18h-38z"/></g>`,
    y: `<circle cx="272" cy="142" r="98"/>
        <path d="M0 300C80 250 150 260 210 290C270 320 340 310 400 265V362C250 396 110 306 0 362Z"/>
        <path d="M40 262h92v50H40zM140 262h92v50h-92zM240 262h64q46 6 54 50H240z"/>`
  },
  SHOW_202: {
    c: `<rect width="400" height="264" fill-opacity=".22"/><path d="M262 50L0 6V104L262 74z" fill="#fff"/>
        <circle cx="120" cy="170" r="74" fill="#fff"/>
        <path d="M0 250Q50 226 100 250T200 250T300 250T400 250V420H0Z"/>
        <path d="M0 304q50-24 100 0t100 0t100 0t100 0M0 356q50-24 100 0t100 0t100 0t100 0" fill="none" stroke="#fff" stroke-width="9"/>
        <path d="M268 80h44l16 190h-76z" fill="#fff"/><path d="M262 44h56v36h-56z" fill="#fff"/>
        <path d="M256 44l34-30 34 30zM254 78h72v10h-72z"/>
        <path d="M206 420q14-96 60-150h56q56 60 78 96v54z"/>`,
    m: `<rect width="400" height="120" fill-opacity=".72"/><rect y="120" width="400" height="66" fill-opacity=".46"/><rect y="186" width="400" height="78" fill-opacity=".22"/><path d="M262 50L0 6V104L262 74z" fill="#fff"/>
        <circle cx="120" cy="170" r="74" fill="#fff"/><circle cx="120" cy="170" r="74" fill-opacity=".38"/>
        <path d="M0 250Q50 226 100 250T200 250T300 250T400 250V420H0Z" fill="#fff"/>
        <path d="M0 330q50-24 100 0t100 0t100 0t100 0V420H0Z" fill-opacity=".6"/>
        <path d="M0 356q50-24 100 0t100 0t100 0t100 0" fill="none" stroke="#fff" stroke-width="9"/>
        <path d="M268 80h44l16 190h-76z" fill="#fff"/><path d="M262 44h56v36h-56z" fill="#fff"/>
        <path d="M265.500 110h49l3.300 40h-55.600zM259 190h62l3.300 40h-68.600z"/>
        <path d="M256 44l34-30 34 30zM254 78h72v10h-72z"/>
        <path d="M206 420q14-96 60-150h56q56 60 78 96v54z"/>`,
    y: `<rect y="70" width="400" height="194" fill-opacity=".55"/>
        <circle cx="120" cy="170" r="74"/><path d="M0 250Q50 226 100 250T200 250T300 250T400 250V420H0Z" fill="#fff"/>
        <path d="M268 80h44l16 190h-76z" fill="#fff"/>
        <path d="M262 50L0 6V104L262 74zM262 44h56v36h-56z"/>
        <path d="M265.500 110h49l3.300 40h-55.600zM259 190h62l3.300 40h-68.600z"/>
        <path d="M206 420q14-96 60-150h56q56 60 78 96v54z" fill-opacity=".7"/>`
  },
  SHOW_303: {
    c: `<circle cx="200" cy="176" r="146"/><circle cx="200" cy="176" r="124" fill="#fff"/>
        <g stroke="currentColor" stroke-width="12"><path d="M200 66v26M200 260v26M90 176h26M284 176h26"/></g>
        <path d="M194 188L188 96l12-20 12 20-6 92zM196 184l70 46 20 2-10-18-68-46z"/><circle cx="200" cy="176" r="17"/>
        <path d="M0 330l70-54 70 54v90H0zM262 340l70-60 68 58v82H262z"/>
        <path d="M28 346h22v30H28zM88 346h22v30H88zM300 352h22v30h-22zM350 352h22v30h-22z" fill="#fff"/>`,
    m: `<rect width="400" height="420" fill-opacity=".5"/>
        <circle cx="200" cy="176" r="146"/><circle cx="200" cy="176" r="124" fill="#fff"/>
        <g stroke="currentColor" stroke-width="12"><path d="M200 66v26M200 260v26M90 176h26M284 176h26"/></g>
        <path d="M194 188L188 96l12-20 12 20-6 92zM196 184l70 46 20 2-10-18-68-46z"/><circle cx="200" cy="176" r="17"/>
        <path d="M120 350l80-58 80 58v70H120z"/>
        <path d="M0 330l70-54 70 54v90H0zM262 340l70-60 68 58v82H262z" fill-opacity=".75"/>
        <path d="M28 346h22v30H28zM88 346h22v30H88zM300 352h22v30h-22zM350 352h22v30h-22zM172 362h22v30h-22zM208 362h22v30h-22z" fill="#fff"/>`,
    y: `<rect width="400" height="420"/>
        <circle cx="200" cy="176" r="124" fill="#fff"/><circle cx="200" cy="176" r="124" fill-opacity=".28"/>
        <path d="M0 330l70-54 70 54v90H0zM262 340l70-60 68 58v82H262z" fill="#fff"/>
        <path d="M28 346h22v30H28zM88 346h22v30H88zM300 352h22v30h-22zM350 352h22v30h-22zM172 362h22v30h-22zM208 362h22v30h-22z"/>`
  }
};

/** Dibuja un cartel. `tintas` dice cómo está cada capa: 'nada', 'trama' (provisional) o 'plena' (definitiva). */
function cartel(funcion, tintas = { c: 'plena', m: 'plena', y: 'plena' }) {
  const capa = t => `<g class="tinta ${t} ${tintas[t]}"${tintas[t] === 'trama' ? ' mask="url(#trama)"' : ''}>${CARTELES[funcion][t]}</g>`;
  return `<svg class="cartel" viewBox="0 0 400 420" aria-hidden="true">${capa('y')}${capa('m')}${capa('c')}</svg>`;
}
