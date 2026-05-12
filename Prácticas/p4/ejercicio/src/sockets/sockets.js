// Gestión de eventos socket.io
import {
  estado,
  registrarSensor,
  recalcularModoGlobal,
  limpiarBloqueos
} from '../core/estado.js';
import { procesarAccionManual } from '../core/eventos.js';
import { emitirConPersistencia } from '../core/eventos.js';

export function configurarSockets(io, eventos, telegram) {
  io.on('connection', (client) => {
    // Al conectarse, enviar estado y eventos históricos
    eventos.find({}).sort({ timestamp: -1 }).limit(30).toArray().then(hist => {
      client.emit('historico', hist.reverse());
      client.emit('estado', estado);
    });

    // Medidas de sensores
    client.on('nueva-medida', async ({ tipo, valor }) => {
      if (!registrarSensor(tipo, valor)) return;

      const evento = { tipo: 'medida', sensor: tipo, valor, timestamp: new Date() };
      await eventos.insertOne(evento);
      io.emit('nueva-medida', evento);

      // Emitir al agente por Socket.IO para que procese la medida
      io.emit('nueva-medida-para-agente', { tipo, valor });

      limpiarBloqueos();
      recalcularModoGlobal();
      io.emit('estado', estado);
    });

    // Control manual de actuadores
    client.on('actuar', async ({ actuador, accion }) => {
      await procesarAccionManual({ actuador, accion, io, eventos, telegram });
    });
  });

  // Escuchar eventos emitidos por el agente
  io.on('evento-agente', async (msg) => {
    const { canal, evento } = msg;
    await emitirConPersistencia({
      eventos,
      io,
      telegram,
      canal,
      evento
    });
  });

  // Escuchar actualización de estado desde el agente
  io.on('estado-actualizado', (estadoActualizado) => {
    // El estado ya fue actualizado por el agente, solo difundir
    io.emit('estado', estadoActualizado);
  });
}
