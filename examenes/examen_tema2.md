# Examen - Tema 2: Comunicación y Sincronización de Procesos

## 1. Pregunta corta (RPC y comunicación)
Explica brevemente qué es el **marshalling** en una invocación remota y por qué se utiliza **XDR**.

Incluye en tu respuesta:
- Qué significa "poner en plano" los datos.
- Qué problema resuelve usar una representación externa estándar.
- En qué fases de una llamada RPC aparece este proceso.

## 2. Pregunta corta (semántica y fallos)
En un protocolo petición/respuesta, compara las semánticas de invocación:
- Quizás
- Al menos una vez
- Exactamente una vez

Indica para cada una:
- Si hay reintento de operación.
- Si se filtran duplicados.
- Qué papel juega que una operación sea idempotente.

## 3. Ejercicio de Ada (instrucciones guardadas)
Se tiene un puente por el que solo puede circular un coche a la vez, con dos accesos: norte y sur.

Diseña una solución en Ada usando una tarea servidora con entradas para:
- entrar_norte
- entrar_sur
- salir

Requisitos:
- No puede haber más de un coche simultáneamente en el puente.
- Cuando el puente esté libre, se debe permitir entrar por norte o por sur de forma no determinista.
- La salida solo puede aceptarse cuando haya un coche pasando.
- Usa guardas (`when`) y aceptación de entradas (`accept`) en un bucle de servicio.

Entrega:
- Declaración de la tarea.
- Cuerpo de la tarea completo.
- Una breve explicación (3-5 líneas) de por qué garantiza exclusión mutua en el puente.

