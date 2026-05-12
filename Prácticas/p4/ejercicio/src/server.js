import 'dotenv/config';
import http from 'node:http';
import { Server } from 'socket.io';
import { manejarRutas } from './routes/rutas.js';
import { conectarDB } from './db/db.js';
import { configurarSockets } from './sockets/sockets.js';
import { crearTelegramBridge } from './integrations/telegram.js';
import { iniciarAgente } from './core/agente-cliente.js';

const PORT = Number(process.env.PORT || 8080);

const httpServer = http.createServer(manejarRutas);

conectarDB().then(({ eventos }) => {
  const io = new Server(httpServer);
  const telegram = crearTelegramBridge({ eventos, io });
  configurarSockets(io, eventos, telegram);
  httpServer.listen(PORT);
  console.log('Servidor domótico en puerto', PORT);
  telegram.iniciar();
  
  // Iniciar el agente como cliente Socket.IO
  iniciarAgente();
}).catch(console.error);
