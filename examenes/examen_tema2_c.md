# Examen - Tema 2: Comunicación y Sincronización de Procesos (Modelo C)

## 1. Pregunta corta (poll y select)
Compara **poll()** y **select()** como mecanismos de espera sobre múltiples descriptores.

Incluye en tu respuesta:
- Qué problema resuelven en procesos con E/S bloqueante.
- Una diferencia importante en la representación del conjunto de descriptores.
- Qué significa que una llamada devuelva 0, -1 o un número positivo.

## 2. Pregunta corta (RPC asíncrona e idempotencia)
Explica qué ventajas tiene la **RPC asíncrona** frente a la RPC síncrona y relaciona tu respuesta con las operaciones idempotentes.

Indica en tu respuesta:
- Qué puede hacer el cliente mientras espera.
- Qué papel tienen los timeouts y la retransmisión.
- Por qué una operación idempotente facilita la recuperación ante fallos.

## 3. Ejercicio de Ada (instrucciones guardadas)
En una estación de servicio hay un único surtidor de carga rápida para drones. Los drones pueden llegar desde dos colas distintas: `cola_emergencia` y `cola_normal`.

Diseña una tarea servidora en Ada con entradas para:
- entrar_emergencia
- entrar_normal
- terminar_carga

Requisitos:
- Solo un dron puede estar cargando a la vez.
- Si el surtidor está libre, debe poder entrar un dron de emergencia o uno normal de forma no determinista.
- Cuando el surtidor está ocupado, solo se debe aceptar `terminar_carga`.
- Usa guardas (`when`) y sentencias `accept` dentro de un bucle de servicio.

Entrega:
- Declaración de la tarea.
- Cuerpo completo de la tarea.
- Una breve explicación (3-5 líneas) de por qué el diseño evita que dos drones carguen simultáneamente.
