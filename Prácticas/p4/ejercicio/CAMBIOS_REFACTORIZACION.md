# Resumen de Cambios: Refactorización Agente Socket.IO

## ¿Qué se cambió?

El agente del sistema domótico se refactorizó para funcionar como un cliente Socket.IO independiente, en lugar de estar integrado en el servidor.

## Impacto

| Aspecto | Antes | Ahora |
|--------|-------|-------|
| Agente | Integrado en servidor | Cliente Socket.IO separado |
| Comunicación | Llamada de función directa | Eventos Socket.IO |
| Escalabilidad | Difícil agregar agentes | Fácil agregar múltiples agentes |
| Testing | Acoplado al servidor | Independiente |
| Desacoplamiento | Bajo | Alto |

## Cambios de Código

### Archivos Nuevos

- `src/core/agente-cliente.js`: Agente como cliente Socket.IO
  - Conecta al servidor Socket.IO
  - Escucha `nueva-medida-para-agente`
  - Emite `evento-agente` y `estado-actualizado`

- `ARQUITECTURA_AGENTE_SOCKET.md`: Documentación técnica detallada

### Archivos Modificados

- `src/server.js`: Importa e inicia `iniciarAgente()`
- `src/sockets/sockets.js`: Emite `nueva-medida-para-agente` y escucha eventos del agente
- `package.json`: Añade `socket.io-client@^4.8.3`
- `explicacion_detallada.md`: Añade sección sobre la nueva arquitectura

### Archivos Sin Cambios

- `src/core/estado.js`: Mismo interfaz
- `src/core/eventos.js`: Mismo interfaz
- `src/core/agente.js`: Puede ser eliminado en futuro (ahora innecesario)
- Todas las páginas HTML
- Telegram
- MongoDB

## Cómo Usar

### Instalación

```bash
npm install
```

Ya está incluida la dependencia `socket.io-client`.

### Ejecución

```bash
PORT=8080 node src/server.js
```

El agente se inicia automáticamente con el servidor.

### Verificación

Deberías ver en consola:

```
Servidor domótico en puerto 8080
Agente conectado al servidor Socket.IO
Telegram activo como @tubot
```

## Testing

1. Abre http://localhost:8080/sensores.html
2. Introduce valores que generen alarmas
3. Verifica en console del navegador que llegan los eventos
4. Abre http://localhost:8080/usuario.html
5. Comprueba que las alarmas y cambios de actuadores aparecen

## Próximos Pasos (Opcional)

- Eliminar `src/core/agente.js` (ya no se usa)
- Agregar UI para monitorear estado del agente
- Implementar confirmación de procesamiento
- Agregar múltiples agentes con consenso
