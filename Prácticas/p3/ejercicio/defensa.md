# Defensa práctica: Sistema de Donaciones RMI

## Resumen

Este documento contiene el reporte técnico y el guión (script) para la defensa de la práctica implementada en el directorio `Prácticas/p3/ejercicio`.

Se cubren los puntos clave solicitados: uso de `synchronized` y exclusión mutua distribuida (detalles de implementación), comunicación cliente‑servidor y servidor‑servidor vía RMI, definición del servicio y modelos, y la política de seguridad (`server.policy`). Incluye comandos de demo y un guión paso a paso para la exposición.

---

## 1. Objetivos de la práctica
- Diseñar un servicio de gestión de donaciones replicado.
- Mantener consistencia en operaciones críticas (registro, depósito, consulta) entre réplicas.
- Mostrar mecanismos de sincronización local y exclusión mutua distribuida.
- Exponer APIs claras para clientes y coordinación entre réplicas.

---

## 2. Arquitectura y ficheros clave

- Implementación principal: `ReplicaDonaciones` (implementa `DonacionesService`).
- Interfaz de servicio RMI: `DonacionesService`.
- Servidor de réplica: `ServidorReplica`.
- Lanzador del registry: `RegistryLauncher`.
- Cliente interactivo: `ClienteDonaciones`.
- Modelos serializables en `modelos/` (por ejemplo `EntidadRequest`, `EntidadRegistrada`, `RegistroResult`, `OperacionResult`, `ConsultaResult`, `ListaDonantesResult`).
- Política de seguridad: `server.policy` (concede permisos para ejecución RMI en entorno de práctica).
- Scripts: `run_registry.sh`, `run_cliente.sh`, `lanzar_entorno_n_replicas.sh`.

> Nota: durante la defensa referencia rápida a los ficheros para mostrar el código.

---

## 3. Definición del servicio y modelos

- `DonacionesService` define métodos para el cliente: `registrarEntidad`, `depositarDonacion`, `consultarTotalDonado`, `listarDonantes`.
- También define métodos de coordinación entre réplicas: `registrarEntidadInterna`, `getReplicaId`, `contieneEntidad`, `getCargaLocal`, `obtenerSubtotalLocal`, `obtenerDonantesLocales`.
- Métodos para la exclusión mutua distribuida: `requestCS(long timestamp, String replicaSolicitante)` y `replyCS(String replicaQueResponde)`.
- Modelos en `modelos/` son `Serializable` y encapsulan respuestas y peticiones, por ejemplo:
  - `EntidadRequest` (id + nombre)
  - `EntidadRegistrada` (id, réplica asignada, total donado)
  - `RegistroResult`, `OperacionResult`, `ConsultaResult`, `ListaDonantesResult` (resultados con metadatos y mensajes).

---

## 4. Sincronización local (`synchronized`) — por qué y dónde

- En una réplica las llamadas RMI son atendidas concurrentemente en hilos distintos. Para proteger estructuras internas se usan:
  - métodos `synchronized` (ej. `registrarEntidadInterna`, `contieneEntidad`, `getCargaLocal`, `obtenerSubtotalLocal`, `obtenerDonantesLocales`).
  - bloques `synchronized (this)` para lecturas/operaciones puntuales antes de delegar.
- Objetivo: evitar condiciones de carrera sobre `entidades` (Map), `donantes` (Set) y `subtotalLocal`.

Fragmento conceptual:

```java
// protección local para lecturas/escrituras
synchronized (this) {
    entidad = entidades.get(idEntidad);
}

// método sincronizado que modifica el estado
public synchronized RegistroResult registrarEntidadInterna(EntidadRequest request) { ... }
```

---

## 5. Exclusión mutua distribuida — Ricart‑Agrawala (detalles de implementación)

Implementado en `ReplicaDonaciones` con las siguientes piezas de estado:

- `long relojLogico` — reloj lógico de Lamport.
- `boolean enSC` — indica si la réplica está en sección crítica.
- `boolean solicitandoSC` — indica que la réplica ha enviado solicitudes.
- `long timestampSolicitud` — timestamp de la solicitud propia.
- `List<String> colaRespuestasDiferidas` — peers a los que se diferirá reply.
- `int respuestasRecibidas` — contador de replies recibidos.

Flujo resumido:

1. Al entrar a la sección crítica distribuida (ej. `depositarDonacion` cuando la entidad pertenece a esta réplica o se consolida la consulta), la réplica llama a `solicitarSeccionCritica()`:
   - se incrementa `relojLogico`, se marca `solicitandoSC=true`, se guarda `timestampSolicitud` y se reinicia `respuestasRecibidas`.
   - envía `requestCS(miTimestamp, replicaId)` a todos los peers (vía RMI).
   - espera (`wait()`) hasta recibir `replyCS` de todos los peers (`respuestasRecibidas == numeroPeers`).
   - cuando se cumplen las respuestas, `enSC=true` y la réplica entra en la sección crítica.

2. En `requestCS(long timestamp, String replicaSolicitante)` (callback desde un peer):
   - se actualiza el reloj lógico (`actualizarReloj`).
   - se decide si diferir la respuesta: si `enSC` o si `solicitandoSC` y la réplica local gana el desempate (menor timestamp o, en empate, menor `replicaId`), entonces se añade `replicaSolicitante` a `colaRespuestasDiferidas`.
   - si no se difiere, se responde inmediatamente con `replyCS(replicaId)`.

3. En `replyCS(String replicaQueResponde)`:
   - incrementa `respuestasRecibidas` y `notifyAll()` para despertar al hilo que espera.

4. Al salir de la sección crítica (`liberarSeccionCritica()`):
   - marca `enSC=false`, copia y limpia `colaRespuestasDiferidas` y envía `replyCS` a cada réplica en la lista.

Desempate: se concede prioridad a timestamp menor; en empate, comparar `replicaId` lexicográficamente.

Observaciones importantes para la defensa:
- Ricart‑Agrawala evita un coordinador central y garantiza exclusión mutua con número de mensajes O(N).
- Riesgos: si un peer falla sin responder, las réplicas que esperan quedarán bloqueadas; se puede mencionar mejoras (timeouts, heartbeats, detección de fallos) como trabajo futuro.

---

## 6. Comunicación RMI: cliente‑servidor y servidor‑servidor

- El cliente usa `LocateRegistry.getRegistry(host,1099)` y `registry.lookup(binding)` para obtener el stub de la réplica.
- Las réplicas obtienen stubs de sus peers mediante `Naming.lookup("//host:port/binding")` en `getTodosPeers()` y las guardan en `peers`.
- Diferencia funcional:
  - Cliente → replica: operaciones de negocio (registro, donar, consultar, listar).
  - Replica → replica: coordinación y exclusión mutua (`requestCS`/`replyCS`), consultas internas (`obtenerSubtotalLocal`, `contieneEntidad`) y delegación de operaciones.

---

## 7. `server.policy` y SecurityManager

- En los scripts y arrancadores de práctica se establece `-Djava.security.manager=allow` y se carga `-Djava.security.policy=server.policy`.
- `server.policy` actual concede `AllPermission` para facilitar la práctica.
- Justificación en defensa: en un entorno educativo se permite para evitar problemas por permisos; en producción se debe especificar una política mínima con permisos concretos (network, socket, classloading necesarias) y evitar `AllPermission`.

---

## 8. Demo (comandos rápidos)

1) Compilar (desde `Prácticas/p3/ejercicio`):

```sh
javac -d . modelos/*.java *.java
```

2) Lanzar registry y N réplicas (ejemplo N=3):

```sh
./lanzar_entorno_n_replicas.sh 3
# espera a que las réplicas se inicien; los logs se escriben en out_ReplicaX.log
```

3) En otra terminal, iniciar cliente interactivo:

```sh
./run_cliente.sh
```

4) Pruebas a mostrar en la demo:
- Registrar varias entidades y observar réplica asignada.
- Ejecutar varias donaciones concurrentes desde clientes distintos y mostrar logs con tags `[Ricart-Agrawala]` en `out_ReplicaX.log` para evidenciar `Solicitando CS`, `Entrando en CS`, `Saliendo de CS`.

---

## 9. Guion para la defensa (paso a paso — 5–8 minutos)

1. Apertura (20–30s): presentación breve y objetivo del sistema (replicación, consistencia, RMI).

2. Arquitectura (40–60s): mostrar diagrama verbal y ficheros clave (`DonacionesService`, `ReplicaDonaciones`, `ClienteDonaciones`, `modelos`).

3. Servicio y modelos (30–40s): explicar métodos expuestos al cliente y estructuras serializables.

4. Sincronización local (30–40s): explicar por qué usar `synchronized` y mostrar uno o dos snippets: `registrarEntidadInterna` (método sincronizado) y bloques `synchronized (this)`.

5. Exclusión mutua distribuida (90–120s): explicar el algoritmo de Ricart‑Agrawala implementado — variables, flujo de `requestCS`/`replyCS`, criterio de desempate, cómo se usan `wait()`/`notifyAll()` para esperar replies. Mostrar en pantalla fragmentos de código clave (funciones mencionadas).

6. Demo breve (60–90s): ejecutar cliente y provocar concurrencia (donaciones desde dos clientes), abrir `out_ReplicaX.log` y señalar las entradas `[Ricart-Agrawala]` que demuestran exclusión.

7. Seguridad y `server.policy` (20–30s): justificar uso didáctico de `AllPermission` y proponer política mínima en producción.

8. Cierre y preguntas (30s): resumen de garantías y limitaciones; proponer mejoras (timeouts para Ricart‑Agrawala, detección de fallos, replicación de estado completa, persistencia).

---

## 10. Preguntas frecuentes (preparadas) — respuestas breves

- ¿Por qué combinar `synchronized` y un algoritmo distribuido? — `synchronized` protege concurrencia local; Ricart‑Agrawala coordina acceso entre réplicas.
- ¿Qué ocurre si un peer no responde? — actualmente hay reintentos en `getTodosPeers()`; si un peer falla mientras hay solicitudes pendientes, las réplicas pueden quedarse bloqueadas: mejora futura: timeouts y detección de fallos/consenso.
- ¿Por qué usar objetos serializables en vez de tipos primitivos? — permiten transportar estructuras ricas (mensajes con metadatos y mensajes de error) y mantener API limpia.
- ¿Por qué no un coordinador central? — se evita un único punto de fallo; Ricart‑Agrawala distribuye la coordinación.

---

## 11. Checklist rápido antes de la defensa

- [ ] Compilar y ejecutar `lanzar_entorno_n_replicas.sh 3` y comprobar `out_ReplicaX.log`.
- [ ] Abrir `run_cliente.sh` y ejecutar casos concurrentes de `depositarDonacion`.
- [ ] Tener a mano los ficheros para mostrar código: `ReplicaDonaciones.java`, `DonacionesService.java`, `modelos/*`.
- [ ] Preparar una nota sobre limitaciones y mejoras.

---

## 12. Siguientes pasos (opcional)

- Puedo generar ahora una presentación (diapositivas) con estas secciones.
- Puedo preparar un script de demo automatizado que lance clientes concurrentes y recoja logs.

---

Archivo creado para la defensa: `defensa.md` (este fichero).
