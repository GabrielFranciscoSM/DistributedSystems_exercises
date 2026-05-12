// Agente como cliente Socket.IO
// Se conecta al servidor, escucha eventos de sensores y emite decisiones automáticas

import { io } from 'socket.io-client';
import {
  UMBRALES,
  estado,
  bloquearVentanas,
  cambiarModoGlobal,
  limpiarBloqueos,
  obtenerPromedioSensor,
  pausarAA,
  recalcularModoGlobal,
  tieneBloqueoVentanas,
  tienePausaAA
} from './estado.js';

let socket = null;
let conectado = false;

function actualizarClimaDesdeHumedad(valor) {
  const eventosGenerados = [];

  if (estado.consecutivos.humedadAlta >= 3) {
    estado.actuadores.ventanas = 'cerradas';
    estado.actuadores.toldo = 'recogido';
    bloquearVentanas();
    cambiarModoGlobal('LLUVIA', 'Humedad exterior alta durante 3 mediciones consecutivas');
    eventosGenerados.push({
      tipo: 'alarma',
      nivel: 'rojo',
      mensaje: 'Lluvia detectada: protección de lluvia activada',
      timestamp: new Date()
    });
    eventosGenerados.push({
      tipo: 'actuador',
      actuador: 'ventanas',
      accion: 'cerradas',
      automatico: true,
      timestamp: new Date()
    });
    eventosGenerados.push({
      tipo: 'actuador',
      actuador: 'toldo',
      accion: 'recogido',
      automatico: true,
      timestamp: new Date()
    });
  }

  if (valor <= UMBRALES.humedadExterior.lluvia) {
    limpiarBloqueos();
    if (!tieneBloqueoVentanas()) {
      estado.sistema.motivoEstado = '';
    }
  }

  return eventosGenerados;
}

function actualizarEstadoSegunSensor(tipo, valor) {
  const eventosGenerados = [];

  if (tipo === 'luminosidad') {
    if (valor < UMBRALES.luminosidad.min) {
      estado.actuadores.persiana = 'abierta';
      eventosGenerados.push({ tipo: 'alarma', nivel: 'amarillo', mensaje: 'Luminosidad insuficiente: persiana abierta', timestamp: new Date() });
      eventosGenerados.push({ tipo: 'actuador', actuador: 'persiana', accion: 'abierta', automatico: true, timestamp: new Date() });
    }

    if (valor > UMBRALES.luminosidad.max) {
      estado.actuadores.persiana = 'cerrada';
      estado.actuadores.toldo = 'extendido';
      eventosGenerados.push({ tipo: 'alarma', nivel: 'amarillo', mensaje: 'Protección solar: toldo extendido', timestamp: new Date() });
      eventosGenerados.push({ tipo: 'actuador', actuador: 'persiana', accion: 'cerrada', automatico: true, timestamp: new Date() });
      eventosGenerados.push({ tipo: 'actuador', actuador: 'toldo', accion: 'extendido', automatico: true, timestamp: new Date() });
    }
  }

  if (tipo === 'temperatura') {
    if (valor < UMBRALES.temperatura.min) {
      // Low temperature: activate calefacción and ensure A/A is off
      estado.actuadores.calefaccion = 'encendido';
      if (estado.actuadores.aa !== 'apagado') {
        estado.actuadores.aa = 'apagado';
        eventosGenerados.push({ tipo: 'actuador', actuador: 'aa', accion: 'apagado', automatico: true, timestamp: new Date() });
      }
      eventosGenerados.push({ tipo: 'alarma', nivel: 'amarillo', mensaje: 'Temperatura baja: calefacción encendida', timestamp: new Date() });
      eventosGenerados.push({ tipo: 'actuador', actuador: 'calefaccion', accion: 'encendido', automatico: true, timestamp: new Date() });
    } else if (valor > UMBRALES.temperatura.max) {
      // High temperature: turn on A/A and ensure calefacción is off
      estado.actuadores.aa = 'encendido';
      if (estado.actuadores.calefaccion !== 'apagado') {
        estado.actuadores.calefaccion = 'apagado';
        eventosGenerados.push({ tipo: 'actuador', actuador: 'calefaccion', accion: 'apagado', automatico: true, timestamp: new Date() });
      }
      eventosGenerados.push({ tipo: 'alarma', nivel: 'amarillo', mensaje: 'Temperatura alta: A/A encendido', timestamp: new Date() });
      eventosGenerados.push({ tipo: 'actuador', actuador: 'aa', accion: 'encendido', automatico: true, timestamp: new Date() });

      // If A/A turned on and windows are open, try to close them
      if (estado.actuadores.ventanas === 'abiertas' && !tieneBloqueoVentanas()) {
        estado.actuadores.ventanas = 'cerradas';
        eventosGenerados.push({ tipo: 'notificacion', nivel: 'amarillo', mensaje: 'A/A encendido: cerrando ventanas abiertas automáticamente', timestamp: new Date() });
        eventosGenerados.push({ tipo: 'actuador', actuador: 'ventanas', accion: 'cerradas', automatico: true, timestamp: new Date() });
      } else if (estado.actuadores.ventanas === 'abiertas' && tieneBloqueoVentanas()) {
        pausarAA();
        estado.actuadores.aa = 'apagado';
        eventosGenerados.push({ tipo: 'notificacion', nivel: 'amarillo', mensaje: 'A/A no puede encenderse: ventanas bloqueadas por lluvia. A/A pausado temporalmente.', timestamp: new Date() });
        eventosGenerados.push({ tipo: 'actuador', actuador: 'aa', accion: 'apagado', automatico: true, timestamp: new Date() });
      }
    }
  }

  if (tipo === 'calidadAire') {
    const promedio = obtenerPromedioSensor('calidadAire');
    if (promedio !== null && promedio < UMBRALES.calidadAire.min) {
      estado.actuadores.purificador = 'encendido';
      eventosGenerados.push({ tipo: 'alarma', nivel: 'rojo', mensaje: 'Calidad del aire baja: purificador activado', timestamp: new Date() });
      eventosGenerados.push({ tipo: 'actuador', actuador: 'purificador', accion: 'encendido', automatico: true, timestamp: new Date() });

      if (estado.actuadores.ventanas === 'cerradas' && estado.actuadores.toldo === 'recogido' && estado.sensores.humedadExterior !== null && estado.sensores.humedadExterior <= UMBRALES.humedadExterior.lluvia && !tieneBloqueoVentanas()) {
        estado.actuadores.ventanas = 'abiertas';
        eventosGenerados.push({ tipo: 'notificacion', nivel: 'verde', mensaje: 'Ventilación natural activada: mejorando calidad del aire', timestamp: new Date() });
        eventosGenerados.push({ tipo: 'actuador', actuador: 'ventanas', accion: 'abiertas', automatico: true, timestamp: new Date() });
      }
    }

    if (estado.actuadores.aa === 'encendido' && estado.actuadores.ventanas === 'abiertas') {
      pausarAA();
      estado.actuadores.aa = 'apagado';
      eventosGenerados.push({ tipo: 'notificacion', nivel: 'amarillo', mensaje: 'Conflicto detectado: ventanas abiertas con A/A encendido. A/A pausado 5 min.', timestamp: new Date() });
      eventosGenerados.push({ tipo: 'actuador', actuador: 'aa', accion: 'apagado', automatico: true, timestamp: new Date() });
      cambiarModoGlobal('CONFLICTO', 'Ventanas abiertas con A/A encendido');
    }
  }

  if (tipo === 'humedadExterior') {
    eventosGenerados.push(...actualizarClimaDesdeHumedad(valor));
  }

  if (tipo === 'luminosidad' || tipo === 'temperatura' || tipo === 'humedadExterior' || tipo === 'calidadAire') {
    recalcularModoGlobal();
  }

  return eventosGenerados;
}

function procesarMedida(tipo, valor) {
  limpiarBloqueos();

  const eventosGenerados = actualizarEstadoSegunSensor(tipo, valor);

  // Emitir cada evento de vuelta al servidor
  for (const evento of eventosGenerados) {
    if (evento.tipo === 'alarma') {
      socket.emit('evento-agente', { canal: 'alarma', evento });
      continue;
    }

    if (evento.tipo === 'notificacion') {
      socket.emit('evento-agente', { canal: 'notificacion', evento });
      continue;
    }

    if (evento.tipo === 'actuador') {
      socket.emit('evento-agente', { canal: 'evento', evento });
    }
  }

  // Emitir el estado actualizado
  socket.emit('estado-actualizado', estado);
}

export function iniciarAgente() {
  if (socket) {
    console.log('Agente ya iniciado');
    return;
  }

  const url = process.env.AGENTE_SOCKET_URL || 'http://localhost:8080';
  socket = io(url, {
    reconnection: true,
    reconnectionDelay: 1000,
    reconnectionDelayMax: 5000,
    reconnectionAttempts: Infinity
  });

  socket.on('connect', () => {
    conectado = true;
    console.log('Agente conectado al servidor Socket.IO');
  });

  socket.on('disconnect', () => {
    conectado = false;
    console.log('Agente desconectado del servidor Socket.IO');
  });

  // Escuchar medidas de sensores
  socket.on('nueva-medida-para-agente', ({ tipo, valor }) => {
    console.log(`Agente: medida ${tipo}=${valor}`);
    procesarMedida(tipo, valor);
  });

  socket.on('error', (error) => {
    console.error('Error en agente Socket.IO:', error);
  });
}

export function estaConectado() {
  return conectado && socket?.connected;
}

export function detenerAgente() {
  if (socket) {
    socket.disconnect();
    socket = null;
    conectado = false;
    console.log('Agente detenido');
  }
}
