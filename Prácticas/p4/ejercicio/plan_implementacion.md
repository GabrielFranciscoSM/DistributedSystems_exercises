# Plan de Implementación: Sistema Domótico Básico

## 1. Estructura General

- **Backend Node.js**: Servidor HTTP que sirve páginas web y expone endpoints para sensores y actuadores.
- **Socket.io**: Comunicación en tiempo real entre clientes (usuarios y agente) y el servidor.
- **MongoDB**: Almacenamiento del histórico de eventos (medidas y alarmas) con timestamp.

---

## 2. Componentes

### 2.1. Sensores (Luminosidad y Temperatura)

- Simulados mediante un formulario web.
- Al enviar una nueva medida, se emite un evento vía socket.io al servidor.
- El servidor almacena la medida en MongoDB y la difunde a todos los clientes suscritos.

### 2.2. Actuadores (Persiana y Aire Acondicionado)

- Estado mostrado y controlado desde la web.
- Los usuarios pueden abrir/cerrar la persiana y encender/apagar el A/A manualmente.
- El agente puede modificar el estado automáticamente según las reglas de umbral.

### 2.3. Servidor

- Sirve páginas HTML (formulario de sensores, panel de usuario).
- Gestiona conexiones de usuarios y del agente vía socket.io.
- Mantiene la lista de suscriptores a eventos.
- Almacena eventos en MongoDB con timestamp.
- Difunde cambios de estado y alarmas a todos los clientes conectados.

### 2.4. Agente

- Suscrito a eventos de sensores.
- Detecta si una medida supera umbrales predefinidos.
- Si se detecta una alarma:
  - Envía notificación a todos los usuarios.
  - Modifica el estado de los actuadores según las reglas.
  - Almacena la alarma en MongoDB.

---

## 3. Flujo de Datos

1. **Usuario introduce medida** → Formulario web → socket.io → Servidor.
2. **Servidor**:
   - Almacena la medida en MongoDB.
   - Difunde el evento a todos los clientes y al agente.
3. **Agente**:
   - Evalúa la medida.
   - Si hay alarma, emite evento de alarma y cambia actuadores.
4. **Usuarios**:
   - Reciben actualizaciones de medidas, alarmas y cambios de actuadores en tiempo real.
   - Pueden actuar manualmente sobre los actuadores (socket.io → servidor → difusión y almacenamiento).

---

## 4. Persistencia

- **MongoDB**:
  - Colección `eventos`: medidas de sensores, alarmas, cambios de actuadores, cada uno con timestamp y tipo.
  - Consultas para mostrar el histórico en la web.

---

## 5. Interfaz Web

- **Página de usuario**:
  - Visualiza estado actual de sensores y actuadores.
  - Visualiza histórico de eventos y alarmas.
  - Permite actuar sobre persiana y A/A.
- **Página de simulación de sensores**:
  - Formulario para introducir nuevas medidas.

---

## 6. Ejemplo de tecnologías y patrones

- **Servidor**: Basado en los ejemplos de connections.js y mongo-test.js (servidor HTTP + socket.io + MongoDB).
- **Frontend**: HTML + JS, similar a connections.html y mongo-test.html, usando socket.io-client.
- **Comunicación**: Eventos socket.io para medidas, alarmas, cambios de estado y notificaciones.
- **Persistencia**: Uso de MongoDB como en mongo-test.js.
