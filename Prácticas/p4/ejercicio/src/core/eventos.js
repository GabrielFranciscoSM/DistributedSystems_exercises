import { estado, aplicarAccionManual, recalcularModoGlobal } from './estado.js';

export async function emitirConPersistencia({ eventos, io, telegram, canal, evento }) {
  await eventos.insertOne(evento);
  io.emit(canal, evento);
  if (telegram?.enviarCanal) {
    await telegram.enviarCanal(canal, evento);
  }
}

export async function procesarAccionManual({ actuador, accion, io, eventos, telegram }) {
  const resultado = aplicarAccionManual(actuador, accion);

  if (!resultado.aplicada) {
    for (const eventoExtra of resultado.eventosExtra) {
      await emitirConPersistencia({
        eventos,
        io,
        telegram,
        canal: eventoExtra.tipo === 'notificacion' ? 'notificacion' : 'evento',
        evento: eventoExtra
      });
    }

    io.emit('estado', estado);
    return resultado;
  }

  const eventoPrincipal = { tipo: 'actuador', actuador, accion, timestamp: new Date() };
  await emitirConPersistencia({ eventos, io, telegram, canal: 'evento', evento: eventoPrincipal });

  for (const eventoExtra of resultado.eventosExtra) {
    await emitirConPersistencia({
      eventos,
      io,
      telegram,
      canal: eventoExtra.tipo === 'actuador' ? 'evento' : 'notificacion',
      evento: eventoExtra
    });
  }

  recalcularModoGlobal();
  io.emit('estado', estado);
  return { ...resultado, eventoPrincipal };
}