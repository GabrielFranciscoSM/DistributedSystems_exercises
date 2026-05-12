// Estado global y utilidades

const HISTORICO_MAXIMO = 10;
const PAUSA_AA_MS = 5 * 60 * 1000;
const BLOQUEO_VENTANAS_MS = 30 * 1000;

export const UMBRALES = {
  luminosidad: { min: 300, max: 700 },
  temperatura: { min: 18, max: 27 },
  humedadExterior: { lluvia: 80 },
  calidadAire: { min: 400 }
};

function crearHistoricoSensores() {
  return {
    luminosidad: [],
    temperatura: [],
    humedadExterior: [],
    calidadAire: []
  };
}

function limitarHistorico(lista) {
  while (lista.length > HISTORICO_MAXIMO) {
    lista.shift();
  }
}

function ahoraISO() {
  return new Date();
}

function limpiarBloqueosExpirados() {
  const ahora = Date.now();
  if (estado.sistema.ventanasBloqueadasHasta && estado.sistema.ventanasBloqueadasHasta.getTime() <= ahora) {
    estado.sistema.ventanasBloqueadasHasta = null;
  }
  if (estado.sistema.aaPausadoHasta && estado.sistema.aaPausadoHasta.getTime() <= ahora) {
    estado.sistema.aaPausadoHasta = null;
  }
}

export let estado = {
  sensores: {
    luminosidad: null,
    temperatura: null,
    humedadExterior: null,
    calidadAire: null
  },
  actuadores: {
    persiana: 'abierta',
    aa: 'apagado',
    calefaccion: 'apagado',
    ventanas: 'cerradas',
    toldo: 'recogido',
    purificador: 'apagado'
  },
  sistema: {
    modoGlobal: 'NORMAL',
    modoGlobalDesde: ahoraISO(),
    modoGlobalUltimoCambio: ahoraISO(),
    tiempoEnEstadoMs: 0,
    motivoEstado: '',
    ventanasBloqueadasHasta: null,
    aaPausadoHasta: null
  },
  historicoSensores: crearHistoricoSensores(),
  consecutivos: {
    humedadAlta: 0
  }
};

export function registrarSensor(tipo, valor) {
  if (!(tipo in estado.sensores)) return false;

  estado.sensores[tipo] = valor;
  if (!(tipo in estado.historicoSensores)) {
    estado.historicoSensores[tipo] = [];
  }

  estado.historicoSensores[tipo].push({ valor, timestamp: ahoraISO() });
  limitarHistorico(estado.historicoSensores[tipo]);

  if (tipo === 'humedadExterior') {
    estado.consecutivos.humedadAlta = valor > UMBRALES.humedadExterior.lluvia ? estado.consecutivos.humedadAlta + 1 : 0;
  }

  limpiarBloqueosExpirados();
  return true;
}

export function obtenerPromedioSensor(tipo, cantidad = 5) {
  const historico = estado.historicoSensores[tipo] ?? [];
  const recientes = historico.slice(-cantidad).map((entrada) => entrada.valor);
  if (!recientes.length) return null;
  return recientes.reduce((acumulado, valor) => acumulado + valor, 0) / recientes.length;
}

export function actualizarActuador(actuador, accion) {
  if (!(actuador in estado.actuadores)) return false;
  estado.actuadores[actuador] = accion;
  limpiarBloqueosExpirados();
  return true;
}

export function bloquearVentanas(ms = BLOQUEO_VENTANAS_MS) {
  estado.sistema.ventanasBloqueadasHasta = new Date(Date.now() + ms);
}

export function pausarAA(ms = PAUSA_AA_MS) {
  estado.sistema.aaPausadoHasta = new Date(Date.now() + ms);
}

export function limpiarBloqueos() {
  limpiarBloqueosExpirados();
}

export function tieneBloqueoVentanas() {
  limpiarBloqueosExpirados();
  return Boolean(estado.sistema.ventanasBloqueadasHasta);
}

export function tienePausaAA() {
  limpiarBloqueosExpirados();
  return Boolean(estado.sistema.aaPausadoHasta);
}

export function tiempoRestanteBloqueoVentanas() {
  if (!estado.sistema.ventanasBloqueadasHasta) return 0;
  return Math.max(0, estado.sistema.ventanasBloqueadasHasta.getTime() - Date.now());
}

export function tiempoRestantePausaAA() {
  if (!estado.sistema.aaPausadoHasta) return 0;
  return Math.max(0, estado.sistema.aaPausadoHasta.getTime() - Date.now());
}

export function cambiarModoGlobal(modo, motivo = '') {
  const anterior = estado.sistema.modoGlobal;
  const ahora = ahoraISO();
  if (anterior !== modo) {
    estado.sistema.tiempoEnEstadoMs += ahora.getTime() - estado.sistema.modoGlobalDesde.getTime();
    estado.sistema.modoGlobalDesde = ahora;
  }
  estado.sistema.modoGlobal = modo;
  estado.sistema.modoGlobalUltimoCambio = ahora;
  estado.sistema.motivoEstado = motivo;
}

export function recalcularModoGlobal() {
  limpiarBloqueosExpirados();

  if (estado.sistema.aaPausadoHasta) {
    cambiarModoGlobal('CONFLICTO', 'A/A pausado por conflicto con ventanas abiertas');
    return estado.sistema.modoGlobal;
  }

  if (estado.consecutivos.humedadAlta >= 3 || estado.sistema.ventanasBloqueadasHasta) {
    cambiarModoGlobal('LLUVIA', 'Protección frente a lluvia activa');
    return estado.sistema.modoGlobal;
  }

  const promedioAire = obtenerPromedioSensor('calidadAire');
  if (promedioAire !== null && promedioAire < UMBRALES.calidadAire.min) {
    cambiarModoGlobal('ALERTA_AIRE', 'Calidad del aire comprometida');
    return estado.sistema.modoGlobal;
  }

  if (
    (estado.sensores.temperatura !== null && (estado.sensores.temperatura < UMBRALES.temperatura.min || estado.sensores.temperatura > UMBRALES.temperatura.max)) ||
    (estado.sensores.humedadExterior !== null && estado.sensores.humedadExterior > UMBRALES.humedadExterior.lluvia)
  ) {
    cambiarModoGlobal('ALERTA_CLIMA', 'Sensores climáticos fuera de rango');
    return estado.sistema.modoGlobal;
  }

  cambiarModoGlobal('NORMAL', '');
  return estado.sistema.modoGlobal;
}

export function aplicarAccionManual(actuador, accion) {
  limpiarBloqueosExpirados();

  if (!(actuador in estado.actuadores)) {
    return { aplicada: false, motivo: 'Actuador no soportado', eventosExtra: [] };
  }

  const ahora = Date.now();
  const eventosExtra = [];

  if (actuador === 'ventanas' && accion === 'abierta' && estado.sistema.ventanasBloqueadasHasta && estado.sistema.ventanasBloqueadasHasta.getTime() > ahora) {
    return {
      aplicada: false,
      motivo: 'Ventanas bloqueadas por lluvia',
      eventosExtra: [{
        tipo: 'notificacion',
        nivel: 'amarillo',
        mensaje: 'Modo lluvia activo: apertura de ventanas bloqueada temporalmente.',
        timestamp: ahoraISO()
      }]
    };
  }

  if (actuador === 'aa' && accion === 'encendido' && estado.sistema.aaPausadoHasta && estado.sistema.aaPausadoHasta.getTime() > ahora) {
    return {
      aplicada: false,
      motivo: 'A/A en pausa por conflicto reciente',
      eventosExtra: [{
        tipo: 'notificacion',
        nivel: 'amarillo',
        mensaje: 'El A/A está pausado temporalmente por un conflicto reciente con ventanas abiertas.',
        timestamp: ahoraISO()
      }]
    };
  }

  actualizarActuador(actuador, accion);

  // Mutual exclusion: A/A and calefacción no deben estar encendidos al mismo tiempo.
  if (actuador === 'aa' && accion === 'encendido' && estado.actuadores.calefaccion === 'encendido') {
    estado.actuadores.calefaccion = 'apagado';
    eventosExtra.push({
      tipo: 'actuador',
      actuador: 'calefaccion',
      accion: 'apagado',
      automatico: true,
      timestamp: ahoraISO()
    });
    eventosExtra.push({
      tipo: 'notificacion',
      nivel: 'amarillo',
      mensaje: 'A/A activado: calefacción apagada automáticamente para evitar conflicto.',
      timestamp: ahoraISO()
    });
  }

  if (actuador === 'calefaccion' && accion === 'encendido' && estado.actuadores.aa === 'encendido') {
    estado.actuadores.aa = 'apagado';
    eventosExtra.push({
      tipo: 'actuador',
      actuador: 'aa',
      accion: 'apagado',
      automatico: true,
      timestamp: ahoraISO()
    });
    eventosExtra.push({
      tipo: 'notificacion',
      nivel: 'amarillo',
      mensaje: 'Calefacción activada: A/A apagado automáticamente para evitar conflicto.',
      timestamp: ahoraISO()
    });
  }

  if (actuador === 'ventanas' && accion === 'abierta' && estado.actuadores.aa === 'encendido') {
    estado.actuadores.aa = 'apagado';
    pausarAA();
    cambiarModoGlobal('CONFLICTO', 'Ventanas abiertas manualmente con A/A encendido');
    eventosExtra.push({
      tipo: 'actuador',
      actuador: 'aa',
      accion: 'apagado',
      automatico: true,
      timestamp: ahoraISO()
    });
    eventosExtra.push({
      tipo: 'notificacion',
      nivel: 'amarillo',
      mensaje: 'Conflicto detectado: ventanas abiertas con A/A encendido. A/A pausado 5 min.',
      timestamp: ahoraISO()
    });
  }

  return { aplicada: true, motivo: '', eventosExtra };
}
