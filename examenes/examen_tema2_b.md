# Examen - Tema 2: Comunicación y Sincronización de Procesos (Modelo B)

## 1. Pregunta corta (canales y destino de mensajes)
Define qué es un **canal** en sistemas distribuidos y explica la diferencia entre los destinos de mensajes basados en:
- Proceso
- Puerto
- Buzón

Incluye en tu respuesta:
- Qué tipo de relación habilita cada uno (punto a punto, muchos a uno, muchos a muchos).
- Por qué estos mecanismos permiten independencia respecto a la localización.
- El papel de las primitivas `send` y `recive` en este modelo.

## 2. Pregunta corta (binding y localización)
Explica en qué consiste el servicio de **binding** en RPC y compara dos alternativas de localización del servidor.

Indica en tu respuesta:
- Qué acciones forman parte del binding (registrar, retirar y buscar).
- Una ventaja y una desventaja de usar dirección conocida.
- Una ventaja y una desventaja de descubrir el ligador mediante difusión (broadcast).

## 3. Ejercicio de Ada (instrucciones guardadas)
Hay un recurso compartido (impresora de red) que solo puede ser usado por un cliente a la vez. Existen dos tipos de clientes: `normal` y `prioritario`.

Diseña una tarea servidora en Ada con entradas para:
- pedir_normal
- pedir_prioritario
- liberar

Requisitos:
- Solo un cliente puede usar la impresora simultáneamente.
- Si la impresora está libre, puede entrar un cliente normal o prioritario de forma no determinista.
- La operación `liberar` solo puede aceptarse cuando la impresora está ocupada.
- Debes usar guardas (`when`) y sentencias `accept` dentro de un bucle de servicio.

Entrega:
- Declaración de la tarea.
- Cuerpo de la tarea completo.
- Breve justificación (3-5 líneas) de cómo se garantiza exclusión mutua.

task servicio_impresora is
    entry pedir_normal;
    entry pedir_prioritario;
    entry liberar;
end servicio_impresora;

task body servicio_impresora is
...