# Arquitectura del Agente como Cliente Socket.IO

Este documento explica la refactorización realizada para convertir el agente en un cliente Socket.IO independiente.

## Cambio de Arquitectura

### Antes (Integrado)

```
Navegador (Sensores)
    ↓ Socket.IO
Servidor HTTP
    ├─ Recibe medida
    ├─ Persiste en MongoDB
    ├─ Llama agente() directamente
    ├─ Agente modifica estado local
    └─ Difunde cambios
```

### Ahora (Desacoplado)

```
Navegador (Sensores)
    ↓ Socket.IO
Servidor HTTP
    ├─ Recibe medida
    ├─ Persiste en MongoDB
    ├─ Emite evento 'nueva-medida-para-agente'
    └─ Difunde cambios
         ↑
Agente (Cliente Socket.IO)
    ├─ Escucha 'nueva-medida-para-agente'
    ├─ Procesa medida
    ├─ Modifica su copia del estado
    └─ Emite 'evento-agente' y 'estado-actualizado'
```

## Cómo Funciona

### 1. Comunicación Servidor → Agente

Cuando llega una medida de sensor, el servidor emite:

```javascript
// En src/sockets/sockets.js
io.emit('nueva-medida-para-agente', { tipo, valor });
```

El agente escucha:

```javascript
// En src/core/agente-cliente.js
socket.on('nueva-medida-para-agente', ({ tipo, valor }) => {
  procesarMedida(tipo, valor);
});
```

### 2. Comunicación Agente → Servidor

Después de procesar, el agente emite eventos:

```javascript
// Alarmas, notificaciones y cambios de actuadores
socket.emit('evento-agente', { canal, evento });

// Actualización de estado
socket.emit('estado-actualizado', estado);
```

El servidor escucha:

```javascript
// En src/sockets/sockets.js
io.on('evento-agente', async (msg) => {
  const { canal, evento } = msg;
  await emitirConPersistencia({ eventos, io, telegram, canal, evento });
});

io.on('estado-actualizado', (estadoActualizado) => {
  io.emit('estado', estadoActualizado);
});
```

### 3. Orden de Ejecución Completo

1. Usuario introduce medida en sensores.html.
2. `socket.emit('nueva-medida', { tipo, valor })` desde navegador.
3. Servidor recibe en `client.on('nueva-medida', ...)`.
4. Servidor registra sensor y persiste evento en MongoDB.
5. Servidor emite a todos los clientes web: `io.emit('nueva-medida', evento)`.
6. **Servidor emite al agente: `io.emit('nueva-medida-para-agente', { tipo, valor })`**.
7. **Agente recibe y procesa: `socket.on('nueva-medida-para-agente', ...)`.
8. **Agente modifica su copia del estado y genera eventos**.
9. **Agente emite: `socket.emit('evento-agente', { canal, evento })`.
10. **Servidor recibe: `io.on('evento-agente', ...)` y persiste el evento**.
11. Servidor recalcula modo global.
12. Servidor emite a todos: `io.emit('estado', estado)`.

## Archivos Modificados

### Nuevos

- **src/core/agente-cliente.js**: Módulo principal del agente como cliente Socket.IO.
  - `iniciarAgente()`: Crea conexión Socket.IO y registra listeners.
  - `procesarMedida(tipo, valor)`: Procesa una medida y emite eventos.
  - `estaConectado()`: Comprueba si el agente está conectado.
  - `detenerAgente()`: Desconecta el agente.

### Modificados

- **src/server.js**:
  - Importa `iniciarAgente`.
  - Llama `iniciarAgente()` después de arrancar el servidor.

- **src/sockets/sockets.js**:
  - Elimina importación de `agente`.
  - Emite `nueva-medida-para-agente` en lugar de llamar `agente()`.
  - Añade listeners para `evento-agente` y `estado-actualizado`.
  - Emite `estado` después de recibir actualización del agente.

- **package.json**:
  - Añade `"socket.io-client": "^4.8.3"`.

### Sin cambios (compatibles)

- **src/core/estado.js**: Mantiene la misma interfaz.
- **src/core/eventos.js**: Mantiene la misma interfaz.
- **src/integrations/telegram.js**: Continúa funcionando igual.
- **public/usuario.html**: Sin cambios.
- **public/sensores.html**: Sin cambios.

## Configuración

### Variable de Entorno

```bash
AGENTE_SOCKET_URL=http://localhost:8080
```

Si no se define, usa `http://localhost:8080` por defecto.

### Para un Agente en Otra Máquina

```bash
# En la máquina A (servidor):
PORT=8080 node src/server.js

# En la máquina B (agente remoto):
AGENTE_SOCKET_URL=http://maquina-a:8080 node src/server.js
```

## Cómo Testear

### 1. Verificar que el Agente se Conecta

Cuando arranques el servidor:

```bash
cd /home/gabriel/clase/dsd/Prácticas/p4/ejercicio
npm install
PORT=8080 node src/server.js
```

Deberías ver en la consola:

```
Servidor domótico en puerto 8080
Agente conectado al servidor Socket.IO
```

### 2. Probar el Flujo Completo

1. Abre http://localhost:8080/sensores.html en el navegador.
2. Introduce valores que crucen umbrales (ej: luminosidad > 700, temperatura < 18).
3. Pulsa "Enviar medidas".
4. Verifica en la consola del servidor que el agente procesa:
   ```
   Agente: medida luminosidad=750
   ```
5. Abre http://localhost:8080/usuario.html y verifica que las alarmas y cambios de actuadores aparecen.

### 3. Verificar Desconexión/Reconexión

Si detiene el agente con Ctrl+C y lo reinicia:

```
Agente desconectado del servidor Socket.IO
(reinicia agente)
Agente conectado al servidor Socket.IO
```

El sistema sigue funcionando, pero sin automatismos hasta que el agente se reconecta.

## Ventajas de Esta Arquitectura

- **Escalabilidad**: Múltiples agentes pueden escuchar el mismo servidor.
- **Separación de Responsabilidades**: El agente solo procesa medidas, el servidor persiste y difunde.
- **Independencia**: El agente puede estar en otro proceso u otra máquina.
- **Monitoreo**: Es fácil saber si el agente está conectado con `estaConectado()`.
- **Testing**: Puedes testear el agente en aislamiento con un mock de Socket.IO.

## Limitaciones Actuales

- El agente mantiene su propia copia del estado. Si hay inconsistencias, puede diverger del servidor.
- No hay validación de que el agente realmente procese las medidas; es confiado.
- Si el agente se desconecta, las medidas se guardan pero no se automatizan.

## Mejoras Futuras

- Añadir un sistema de confirmación: el servidor espera que el agente confirme que procesó una medida.
- Sincronizar el estado del agente con el del servidor periódicamente.
- Permitir múltiples agentes con estrategias de consenso.
- Agregar un UI para monitorear el estado del agente.
