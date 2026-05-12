# Explicación detallada del ejercicio

Este ejercicio implementa un sistema domótico básico con tres piezas principales:

- Un servidor Node.js que sirve páginas web y coordina todo el sistema.
- Socket.IO para comunicación en tiempo real entre navegador y servidor.
- Telegram como canal alternativo para consultar estado, recibir avisos y enviar órdenes.

La idea general es que todos los cambios del sistema pasen por un único núcleo de estado compartido. Ese núcleo se actualiza cuando llegan medidas de sensores, cuando el agente decide actuar automáticamente o cuando un usuario envía una orden manual.

## 1. Objetivo funcional

El sistema simula una vivienda con:

- Sensores de luminosidad, temperatura, humedad exterior y calidad del aire.
- Actuadores como persiana, aire acondicionado, calefacción, ventanas, toldo y purificador.
- Un agente automático que reacciona a las medidas y genera alarmas o acciones correctivas.
- Una interfaz web para ver el estado y actuar manualmente.
- Un bot de Telegram para consultar el sistema y controlar actuadores.

Cada evento relevante se guarda en MongoDB para conservar un histórico.

## 2. Estructura general del proyecto

Los ficheros más importantes son:

- [servidor.js](servidor.js): punto de entrada principal.
- [src/server.js](src/server.js): arranque del servidor HTTP, Socket.IO, MongoDB y Telegram.
- [src/routes/rutas.js](src/routes/rutas.js): servidor de páginas estáticas.
- [src/sockets/sockets.js](src/sockets/sockets.js): lógica de eventos Socket.IO.
- [src/core/estado.js](src/core/estado.js): estado compartido del sistema y reglas base.
- [src/core/eventos.js](src/core/eventos.js): persistencia y difusión de eventos.
- [src/core/agente.js](src/core/agente.js): comportamiento automático del sistema.
- [src/integrations/telegram.js](src/integrations/telegram.js): integración con Telegram.
- [src/db/db.js](src/db/db.js): conexión a MongoDB.
- [public/usuario.html](public/usuario.html): panel de usuario.
- [public/sensores.html](public/sensores.html): simulador de sensores.

## 3. Arranque del servidor

El arranque real empieza en [servidor.js](servidor.js), que simplemente importa [src/server.js](src/server.js). Eso hace que Node ejecute toda la inicialización del sistema.

En [src/server.js](src/server.js) ocurre lo siguiente:

1. Se cargan las variables de entorno con `dotenv`.
2. Se crea un servidor HTTP con `http.createServer(manejarRutas)`.
3. Se conecta a MongoDB mediante `conectarDB()`.
4. Cuando la conexión está lista, se crea el servidor Socket.IO.
5. Se construye el puente de Telegram con `crearTelegramBridge({ eventos, io })`.
6. Se registran los manejadores de Socket.IO con `configurarSockets(io, eventos, telegram)`.
7. Se abre el puerto HTTP.
8. Se inicia el bot de Telegram con `telegram.iniciar()`.

Esto significa que el servidor no solo sirve páginas: también coordina la comunicación en tiempo real y la automatización.

## 4. Servidor HTTP y páginas estáticas

La función [manejarRutas](src/routes/rutas.js) sirve los archivos HTML, CSS y otros recursos del directorio `public`.

El comportamiento es simple:

- `/` y `/usuario.html` abren el panel de usuario.
- `/sensores.html` abre la página de simulación de sensores.
- El resto de rutas se resuelven como archivos estáticos dentro de `public`.

Este servidor HTTP no expone una API REST tradicional. Su función principal es entregar la interfaz web; la interacción dinámica se hace con Socket.IO.

## 5. Socket.IO: el canal en tiempo real

Socket.IO es el mecanismo central de interacción entre navegador y servidor.

### 5.1 Conexión inicial

En [src/sockets/sockets.js](src/sockets/sockets.js), el servidor escucha nuevas conexiones con `io.on('connection', ...)`.

Cuando un cliente entra:

- Se consulta el histórico reciente de eventos en MongoDB.
- Se envía ese histórico al cliente con el evento `historico`.
- Se envía el estado actual del sistema con el evento `estado`.

Esto hace que cualquier cliente nuevo vea inmediatamente el sistema tal como está en ese momento, sin tener que reconstruirlo desde cero.

### 5.2 Medidas de sensores

La página [public/sensores.html](public/sensores.html) representa el panel de simulación. Cuando el usuario rellena los campos y pulsa enviar, el navegador emite varios eventos `nueva-medida` con el tipo de sensor y el valor.

En el servidor, [src/sockets/sockets.js](src/sockets/sockets.js) escucha ese evento y hace tres pasos:

1. Registra la medida en el estado compartido con `registrarSensor(tipo, valor)`.
2. Persiste el evento en MongoDB.
3. Difunde la medida a todos los clientes con `io.emit('nueva-medida', evento)`.

Después de eso llama al agente automático, que decide si hay que reaccionar a la medida.

### 5.3 Control manual de actuadores

La página [public/usuario.html](public/usuario.html) permite controlar actuadores desde botones tipo toggle. Cuando el usuario pulsa uno, el navegador emite `actuar` con el actuador y la acción deseada.

El servidor recibe esa orden y llama a `procesarAccionManual(...)`, que:

- Valida si la acción es posible.
- Cambia el estado si procede.
- Genera eventos de actuador y notificación si hay efectos secundarios.
- Guarda todo en MongoDB.
- Difunde los cambios por Socket.IO.
- Recalcula el modo global del sistema.

### 5.4 Eventos que recibe el navegador

El panel de usuario escucha varios eventos:

- `estado`: refresca sensores, actuadores y el modo global.
- `historico`: rellena el histórico inicial.
- `nueva-medida`: añade una medida nueva al log.
- `evento`: añade cambios de actuadores al histórico.
- `alarma`: muestra alarmas en el panel correspondiente.
- `notificacion`: muestra avisos o mensajes informativos.

## 6. Estado compartido del sistema

El archivo [src/core/estado.js](src/core/estado.js) define el estado central del sistema.

### 6.1 Qué guarda el estado

El objeto `estado` contiene:

- `sensores`: valores actuales de luminosidad, temperatura, humedad exterior y calidad del aire.
- `actuadores`: estado actual de persiana, A/A, calefacción, ventanas, toldo y purificador.
- `sistema`: modo global, motivo del estado, tiempos y bloqueos temporales.
- `historicoSensores`: lista de mediciones recientes por sensor.
- `consecutivos`: contadores, por ejemplo para detectar humedad alta seguida.

### 6.2 Umbrales

También se definen umbrales de comportamiento:

- Luminosidad baja o alta.
- Temperatura baja o alta.
- Humedad exterior alta.
- Calidad del aire baja.

Estos umbrales son los que usa el agente para decidir si el sistema debe reaccionar.

### 6.3 Bloqueos temporales

El estado también mantiene dos restricciones temporales importantes:

- Bloqueo de ventanas cuando hay lluvia.
- Pausa del A/A cuando aparece un conflicto con ventanas abiertas.

Estas restricciones evitan que el sistema entre en estados incoherentes o peligrosos.

## 7. Lógica automática del agente

El comportamiento inteligente está en [src/core/agente.js](src/core/agente.js).

La función `agente(tipo, valor, io, eventos, telegram)` se ejecuta cada vez que llega una nueva medida de sensor. Su trabajo es analizar la medida y generar los eventos necesarios.

### 7.1 Luminosidad

Si la luminosidad cae por debajo del mínimo:

- Se abre la persiana.
- Se genera una alarma de luminosidad insuficiente.
- Se registra el cambio de actuador.

Si supera el máximo:

- Se cierra la persiana.
- Se extiende el toldo.
- Se genera una alarma de protección solar.

### 7.2 Temperatura

Si la temperatura baja demasiado:

- Se enciende la calefacción.
- Si el A/A estaba encendido, se apaga para evitar conflicto.

Si la temperatura sube demasiado:

- Se enciende el A/A.
- Si la calefacción estaba encendida, se apaga.
- Si hay ventanas abiertas, el sistema intenta cerrarlas.
- Si las ventanas están bloqueadas por lluvia, el A/A se pausa temporalmente.

### 7.3 Calidad del aire

Cuando la media reciente de calidad del aire cae por debajo del mínimo:

- Se activa el purificador.
- Si la climatología lo permite, el sistema puede abrir ventanas para ventilación natural.

Si además hay conflicto entre ventanas abiertas y A/A encendido, el sistema pausa el A/A para mantener coherencia.

### 7.4 Humedad exterior

Si la humedad exterior se mantiene alta durante varias mediciones consecutivas:

- Se activa el modo lluvia.
- Se cierran ventanas.
- Se recoge el toldo.
- Se bloquea temporalmente la apertura de ventanas.

### 7.5 Recalcular el modo global

Tras procesar cada medida, el agente recalcula el modo global del sistema con `recalcularModoGlobal()`.

Ese modo puede pasar a estados como:

- `NORMAL`
- `LLUVIA`
- `ALERTA_CLIMA`
- `ALERTA_AIRE`
- `CONFLICTO`

Ese valor se envía al frontend para mostrar el estado general del sistema.

## 8. Persistencia en MongoDB

La conexión a base de datos está en [src/db/db.js](src/db/db.js).

Se usa MongoDB para guardar eventos porque el sistema necesita histórico. La colección principal es `eventos`.

Se almacenan distintos tipos de evento:

- Medidas de sensores.
- Alarmas generadas por el agente.
- Notificaciones informativas.
- Cambios manuales o automáticos en actuadores.

Cuando un cliente entra al sistema, el servidor lee los últimos eventos y los manda para reconstruir la vista inicial.

## 9. Integración con Telegram

Telegram no sustituye a Socket.IO. Es un canal paralelo para control y avisos.

### 9.1 Creación del puente

La integración se define en [src/integrations/telegram.js](src/integrations/telegram.js).

`crearTelegramBridge({ eventos, io })` construye un objeto que sabe:

- Enviar mensajes a chats autorizados.
- Traducir eventos internos a texto legible.
- Leer mensajes del bot mediante long polling.
- Ejecutar órdenes sobre el sistema.

### 9.2 Arranque del bot

En `iniciar()`:

- Se comprueba que exista `TELEGRAM_BOT_TOKEN`.
- Se elimina el webhook si existía.
- Se obtiene información del bot con `getMe`.
- Se arranca el bucle de polling con `getUpdates`.

Eso significa que el bot se conecta por consulta periódica, no por webhooks.

### 9.3 Envío de mensajes

Cuando el sistema genera una alarma o una notificación, Telegram recibe una versión textual del evento.

La función `enviarCanal(canal, evento)` solo actúa en canales relevantes:

- `alarma`
- `notificacion`

Así, Telegram recibe avisos de cambios importantes sin duplicar todo el ruido del sistema.

### 9.4 Comandos disponibles

El bot acepta comandos como:

- `/start`
- `/help`
- `/ayuda`
- `/id`
- `/estado`
- `/sensores`
- `/historial`
- `/actuador persiana abrir`
- `/actuador aa encender`

También acepta un formato corto, por ejemplo `persiana abrir`.

### 9.5 Seguridad básica

Si existe la variable `TELEGRAM_CHAT_IDS`, solo pueden usar el bot los chats incluidos en esa lista.

Si no hay lista configurada, el primer chat que habla con el bot queda autorizado automáticamente.

## 10. Interfaz web del usuario

La página [public/usuario.html](public/usuario.html) es el panel principal para visualizar el sistema.

Muestra:

- Estado global.
- Motivo del estado.
- Lecturas actuales de sensores.
- Estado de actuadores.
- Histórico de eventos.
- Alarmas y notificaciones.

Además, convierte cada botón en un toggle inteligente. Es decir, no manda una orden fija, sino que calcula la próxima acción según el estado actual del actuador.

Eso permite que el mismo botón sirva para abrir/cerrar o encender/apagar según corresponda.

## 11. Interfaz de simulación de sensores

La página [public/sensores.html](public/sensores.html) permite introducir medidas manualmente.

Su función es simular sensores reales para probar el sistema.

Antes de enviar, la página muestra una vista previa de cada dato. Cuando el usuario pulsa enviar:

- Se emiten una o varias medidas por Socket.IO.
- Se añade un pequeño registro visual de lo enviado.
- El servidor procesa cada medida de forma inmediata.

## 12. Flujo completo de una medida

Este es el recorrido real de un dato de sensor:

1. El usuario introduce un valor en la página de sensores.
2. El navegador emite `nueva-medida` por Socket.IO.
3. El servidor registra la medida en el estado global.
4. La medida se guarda en MongoDB.
5. La medida se difunde a todos los clientes.
6. El agente revisa la medida.
7. Si hay alarma o reacción automática, se generan nuevos eventos.
8. Esos eventos también se guardan y se difunden.
9. El servidor vuelve a emitir el estado actualizado.

## 13. Flujo completo de una acción manual

Este es el recorrido cuando un usuario actúa sobre un actuador:

1. El usuario pulsa un botón en el panel web o envía una orden por Telegram.
2. El cliente emite `actuar` o el bot transforma el mensaje en una orden interna.
3. El servidor aplica la acción si es válida.
4. Se crea un evento de actuador.
5. Se guarda el evento en MongoDB.
6. Se difunde por Socket.IO y, si corresponde, también por Telegram.
7. Se recalcula el modo global.
8. El estado final se reenvía a todos los clientes.

## 14. Idea clave del diseño

La arquitectura está pensada para que haya una única fuente de verdad: el objeto `estado`.

Eso simplifica mucho el sistema:

- El frontend no decide por su cuenta.
- Socket.IO solo transporta eventos.
- MongoDB guarda el histórico.
- Telegram actúa como canal adicional.
- El agente concentra la lógica automática.

Por eso el proyecto es fácil de entender si se sigue esta regla: todo cambio real pasa por el servidor, se actualiza el estado, se persiste y se difunde.

## 15. Arquitectura alternativa: Agente como cliente Socket.IO

Se ha refactorizado el sistema para que el agente sea un cliente Socket.IO separado, no un componente integrado en el servidor.

### 15.1 Cómo funciona la nueva arquitectura

El flujo cambió de esta forma:

**Antes:**
1. Nueva medida llega al servidor.
2. Servidor llama directamente a `agente()`.
3. Agente genera eventos y modifica estado.
4. Servidor persiste y difunde.

**Ahora:**
1. Nueva medida llega al servidor.
2. Servidor emite `nueva-medida-para-agente` por Socket.IO.
3. El agente (como cliente Socket.IO) escucha ese evento.
4. Agente procesa la medida, modifica estado local y emite `evento-agente` y `estado-actualizado`.
5. Servidor escucha esos eventos y los persiste/difunde.

### 15.2 Ventajas de esta arquitectura

- **Desacoplamiento**: El agente no está hardcoded en el servidor, es un componente independiente.
- **Escalabilidad**: Si quisieras múltiples agentes o un agente en otro proceso/máquina, es más fácil.
- **Claridad**: La comunicación es explícita con eventos, no con llamadas de función.
- **Testabilidad**: Es más fácil testear un cliente Socket.IO que código integrado en el servidor.

### 15.3 Archivos involucrados en la refactorización

- [src/core/agente-cliente.js](src/core/agente-cliente.js): Nuevo módulo del agente como cliente Socket.IO.
- [src/server.js](src/server.js): Inicia el agente tras arrancar el servidor.
- [src/sockets/sockets.js](src/sockets/sockets.js): Emite eventos al agente e escucha sus respuestas.
- [package.json](../../package.json): Añadida dependencia `socket.io-client`.

### 15.4 Configuración

El agente se conecta a la URL especificada en `AGENTE_SOCKET_URL`. Si no está definida, usa `http://localhost:8080` por defecto.

Para usar un agente en otra máquina:
```bash
export AGENTE_SOCKET_URL=http://otra-maquina:8080
node src/core/agente-cliente.js
```

## 16. Resumen corto

En una frase, el ejercicio es un servidor domótico en Node.js donde:

- Socket.IO mantiene la comunicación en tiempo real entre clientes, servidor y agente.
- MongoDB conserva el histórico.
- El agente automático (como cliente Socket.IO) toma decisiones sobre los actuadores.
- Telegram permite consultar y controlar el sistema desde fuera de la web.

Si quieres estudiar el proyecto, el mejor orden es:

1. [servidor.js](servidor.js)
2. [src/server.js](src/server.js)
3. [src/sockets/sockets.js](src/sockets/sockets.js)
4. [src/core/agente-cliente.js](src/core/agente-cliente.js)
5. [src/core/estado.js](src/core/estado.js)
6. [src/integrations/telegram.js](src/integrations/telegram.js)
7. [public/usuario.html](public/usuario.html)
8. [public/sensores.html](public/sensores.html)