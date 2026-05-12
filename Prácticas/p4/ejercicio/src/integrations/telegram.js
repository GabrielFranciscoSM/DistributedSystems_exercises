import { estado } from '../core/estado.js';
import { procesarAccionManual } from '../core/eventos.js';

function parseChatIds(raw) {
  if (!raw) return [];
  return raw
    .split(',')
    .map((id) => id.trim())
    .filter(Boolean);
}

function formatearFecha(ts) {
  const date = new Date(ts);
  if (Number.isNaN(date.getTime())) return 'ahora';
  return date.toLocaleString('es-ES', { hour12: false });
}

function resumirEstado() {
  const sensores = estado.sensores;
  const actuadores = estado.actuadores;
  const sistema = estado.sistema;

  return [
    `Estado: ${sistema.modoGlobal}`,
    `Motivo: ${sistema.motivoEstado || 'sin incidencias'}`,
    `Sensores: L ${sensores.luminosidad ?? 'n/d'} | T ${sensores.temperatura ?? 'n/d'} | H ${sensores.humedadExterior ?? 'n/d'} | Aire ${sensores.calidadAire ?? 'n/d'}`,
    `Actuadores: P ${actuadores.persiana} | AA ${actuadores.aa} | V ${actuadores.ventanas} | Toldo ${actuadores.toldo} | Purificador ${actuadores.purificador}`
  ].join('\n');
}

function formatearEvento(canal, evento) {
  const prefijo = canal === 'alarma' ? 'ALERTA' : 'AVISO';
  const extra = evento.nivel ? ` (${evento.nivel})` : '';
  return `${prefijo}${extra}: ${evento.mensaje}\n${formatearFecha(evento.timestamp)}\nModo: ${estado.sistema.modoGlobal}`;
}

function normalizarActuador(texto) {
  const actuador = texto?.trim().toLowerCase();
  if (!actuador) return null;
  const permitidos = ['persiana', 'aa', 'ventanas', 'toldo', 'purificador'];
  return permitidos.includes(actuador) ? actuador : null;
}

function normalizarAccion(actuador, texto) {
  const accion = texto?.trim().toLowerCase();
  if (!accion) return null;

  const mapa = {
    persiana: { abrir: 'abierta', cerrar: 'cerrada', abierta: 'abierta', cerrada: 'cerrada' },
    aa: { encender: 'encendido', apagar: 'apagado', encendido: 'encendido', apagado: 'apagado' },
    ventanas: { abrir: 'abiertas', cerrar: 'cerradas', abiertas: 'abiertas', cerradas: 'cerradas' },
    toldo: { extender: 'extendido', recoger: 'recogido', extendido: 'extendido', recogido: 'recogido' },
    purificador: { encender: 'encendido', apagar: 'apagado', encendido: 'encendido', apagado: 'apagado' }
  };

  return mapa[actuador]?.[accion] || null;
}

function ayuda() {
  return [
    'Comandos disponibles:',
    '/id',
    '/estado',
    '/sensores',
    '/historial',
    '/actuador persiana abrir|cerrar',
    '/actuador aa encender|apagar',
    '/actuador ventanas abrir|cerrar',
    '/actuador toldo extender|recoger',
    '/actuador purificador encender|apagar'
  ].join('\n');
}

export function crearTelegramBridge({ eventos, io }) {
  const token = process.env.TELEGRAM_BOT_TOKEN?.trim();
  const chatsAutorizados = new Set(parseChatIds(process.env.TELEGRAM_CHAT_IDS));
  let offset = 0;
  let activo = false;

  async function peticionTelegram(metodo, body) {
    if (!token) return null;
    const response = await fetch(`https://api.telegram.org/bot${token}/${metodo}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    });

    const data = await response.json();
    if (!data.ok) {
      throw new Error(data.description || `Error en ${metodo}`);
    }
    return data.result;
  }

  async function enviarMensaje(chatId, texto) {
    if (!token) return;
    await peticionTelegram('sendMessage', {
      chat_id: chatId,
      text: texto,
      disable_web_page_preview: true
    });
  }

  async function enviarAChats(texto) {
    if (!token) return;

    const destinos = chatsAutorizados.size ? [...chatsAutorizados] : [];
    for (const chatId of destinos) {
      await enviarMensaje(chatId, texto);
    }
  }

  async function enviarCanal(canal, evento) {
    if (canal !== 'alarma' && canal !== 'notificacion') return;
    await enviarAChats(formatearEvento(canal, evento));
  }

  async function enviarResumen(chatId) {
    await enviarMensaje(chatId, resumirEstado());
  }

  async function enviarUltimosEventos(chatId) {
    const ultimos = await eventos.find({}).sort({ timestamp: -1 }).limit(5).toArray();
    const texto = ultimos.length
      ? ['Últimos eventos:', ...ultimos.reverse().map((evento) => `- ${evento.tipo}: ${evento.mensaje || `${evento.sensor || evento.actuador || 'evento'} ${evento.valor ?? evento.accion ?? ''}`}`)].join('\n')
      : 'No hay eventos registrados todavía.';
    await enviarMensaje(chatId, texto);
  }

  async function manejarAccionTelegram(chatId, texto) {
    const partes = texto.trim().split(/\s+/);
    const comando = partes[0].replace(/^\//, '').toLowerCase();

    if (comando === 'start' || comando === 'help' || comando === 'ayuda') {
      await enviarMensaje(chatId, ayuda());
      return;
    }

    if (comando === 'id') {
      await enviarMensaje(chatId, `Chat ID: ${chatId}`);
      return;
    }

    if (comando === 'estado') {
      await enviarResumen(chatId);
      return;
    }

    if (comando === 'sensores') {
      await enviarMensaje(chatId, `Sensores:\n${resumirEstado().split('\n')[2]}`);
      return;
    }

    if (comando === 'historial') {
      await enviarUltimosEventos(chatId);
      return;
    }

    let actuador = null;
    let accion = null;

    if (comando === 'actuador') {
      actuador = normalizarActuador(partes[1]);
      accion = actuador ? normalizarAccion(actuador, partes[2]) : null;
    } else {
      actuador = normalizarActuador(partes[0]);
      accion = actuador ? normalizarAccion(actuador, partes[1]) : null;
    }

    if (!actuador || !accion) {
      await enviarMensaje(chatId, ayuda());
      return;
    }

    const resultado = await procesarAccionManual({ actuador, accion, io, eventos, telegram: { enviarCanal } });
    if (!resultado.aplicada) {
      await enviarMensaje(chatId, `No se pudo aplicar ${actuador} -> ${accion}: ${resultado.motivo}`);
      return;
    }

    await enviarMensaje(chatId, `Aplicado: ${actuador} -> ${accion}\n${resumirEstado()}`);
  }

  async function manejarActualizacion(update) {
    const message = update.message || update.edited_message;
    const text = message?.text?.trim();
    const chatId = String(message?.chat?.id || '');
    if (!text || !chatId) return;

    if (chatsAutorizados.size > 0 && !chatsAutorizados.has(chatId)) {
      await enviarMensaje(chatId, 'Chat no autorizado para este bot.');
      return;
    }

    if (chatsAutorizados.size === 0) {
      chatsAutorizados.add(chatId);
      await enviarMensaje(chatId, 'Chat autorizado.');
    }

    await manejarAccionTelegram(chatId, text);
  }

  async function bucle() {
    while (activo) {
      try {
        const updates = await peticionTelegram('getUpdates', {
          offset,
          timeout: 20,
          allowed_updates: ['message', 'edited_message']
        });

        for (const update of updates || []) {
          offset = update.update_id + 1;
          await manejarActualizacion(update);
        }
      } catch (error) {
        console.error('Telegram:', error.message);
        await new Promise((resolve) => setTimeout(resolve, 1500));
      }
    }
  }

  async function iniciar() {
    if (!token) {
      console.log('Telegram desactivado: falta TELEGRAM_BOT_TOKEN');
      return;
    }

    activo = true;
    try {
      await peticionTelegram('deleteWebhook', { drop_pending_updates: false });
      const info = await peticionTelegram('getMe', {});
      console.log(`Telegram activo como @${info.username}`);
      void bucle();
    } catch (error) {
      activo = false;
      console.error('No se pudo iniciar Telegram:', error.message);
    }
  }

  return {
    iniciar,
    enviarCanal,
    enviarMensaje,
    activo: () => activo
  };
}