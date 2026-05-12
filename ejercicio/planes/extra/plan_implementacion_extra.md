# Plan de implementación extra - Extensión del ejercicio RMI

Este documento parte de los resultados del [plan base](../base/plan_implementacion_base.md) y define las ampliaciones para aspirar a la mayor calificación.

## 1. Objetivo

Extender la solución base para:
- añadir nuevas operaciones al servidor,
- soportar más de 2 réplicas,
- garantizar consistencia de la variable replicada del total de donaciones,
- aplicar un algoritmo de exclusión mutua distribuida.

## 2. Dependencias respecto al plan base

Este plan asume que ya existe una implementación base con:
- registro único,
- asociación de cada cliente a una réplica concreta,
- depósitos funcionales,
- consultas consolidadas,
- estado local por réplica.

Antes de aplicar esta fase conviene revisar la solución base, porque:
- el reparto entre réplicas puede requerir ajuste,
- las estructuras de estado pueden necesitar refactorización,
- la estrategia de sincronización puede cambiar por completo.

## 3. Extensiones funcionales posibles

### Nuevas operaciones

Se pueden añadir, por ejemplo:
- consulta de subtotal local de una réplica,
- consulta de número de donantes,
- baja de entidad,
- historial de donaciones por entidad,
- consulta administrativa del estado de cada réplica.

### Más réplicas

- Generalizar la solución para `N` réplicas.
- Hacer que la asignación de clientes use una política de carga.
- Mantener identificadores de réplica y metadatos de coordinación.

## 4. Consistencia del total donado

El total donado puede dejar de ser una simple suma local si varias réplicas actualizan concurrentemente.

### Estrategias posibles

- **Exclusión mutua distribuida**: serializar actualizaciones del total compartido.
- **Anillo**: pasar el turno de actualización entre réplicas.
- **Relojes lógicos**: ordenar eventos y validar consistencia.
- **Coordinación central**: designar un coordinador temporal o estable.

## 5. Propuesta de evolución técnica

### Fase A: generalizar el número de réplicas

- Sustituir los valores fijos por una colección de réplicas.
- Crear un identificador para cada réplica.
- Adaptar el registro para elegir destino con carga mínima.

### Fase B: añadir coordinación

- Definir mensajes o llamadas remotas entre réplicas.
- Establecer una política para actualizar el total.
- Proteger las escrituras concurrentes.

### Fase C: asegurar consistencia

- Elegir un algoritmo distribuido concreto.
- Implementarlo sobre la solución base.
- Verificar que el total no diverge entre nodos.

## 6. Ajustes que probablemente habrá que rectificar

Este documento debe considerarse evolutivo. Es normal que, al implementar la base, haya que corregir varios puntos antes de aplicar la extensión:
- cambios en las firmas remotas,
- cambios en el modelo de datos,
- cambios en la lógica de reparto,
- cambios en la estrategia de sincronización.

Por eso la fase extra **trabaja sobre** la base y no debe intentarse antes de cerrar el comportamiento mínimo.

## 7. Pruebas de la extensión

- Verificar que el sistema sigue funcionando con 2 réplicas antes de generalizar.
- Comprobar que se registran correctamente varios clientes con `N` réplicas.
- Simular concurrencia alta en depósitos.
- Validar que la variable del total donado permanece consistente.
- Confirmar que el algoritmo distribuido no bloquea indefinidamente.

## 8. Resultado esperado

La fase extra debe dejar el sistema preparado para escalar, coordinarse y mantener consistencia bajo concurrencia distribuida.
