# Plan de implementación base - Ejercicio RMI

Este documento define la solución mínima y funcional del ejercicio descrito en [ejercicio.md](../../ejercicio.md). La prioridad es obtener un sistema correcto, legible y fácil de extender.

## 1. Alcance

La versión base debe resolver únicamente esto:

- dos réplicas de servidor,
- registro único de entidades interesadas,
- depósitos posteriores al registro,
- consultas de total donado y listado de donantes,
- validación de que no haya registros duplicados ni depósitos sin alta previa.

## 2. Criterios de diseño

La solución debe ser:

- **clara**: las responsabilidades deben estar separadas,
- **elegante**: cada clase debe hacer una sola cosa,
- **predecible**: el cliente siempre debe saber en qué réplica opera,
- **extensible**: la fase extra debe poder apoyarse en esta base sin reescribirla.

## 3. Arquitectura mínima

### Componentes

- **Cliente RMI**: inicia el registro, realiza depósitos y lanza consultas.
- **Réplica A**: atiende peticiones y mantiene estado local.
- **Réplica B**: atiende peticiones y mantiene estado local.
- **Interfaz remota común**: formaliza las operaciones disponibles.
- **Modelo interno**: almacena entidades, donaciones y metadatos de réplica.

### Reglas funcionales

- El cliente puede contactar con cualquiera de las dos réplicas para registrarse.
- La réplica que recibe el alta debe redirigir el registro real a la réplica con menos carga.
- Una vez registrado, el cliente queda asociado a una sola réplica.
- Los depósitos posteriores se hacen únicamente en esa réplica.
- Cada réplica mantiene su subtotal local de donaciones.

## 4. Contrato remoto

La interfaz remota debe cubrir estas operaciones:

- `registrarEntidad(...)`
- `depositarDonacion(...)`
- `consultarTotalDonado(...)`
- `listarDonantes(...)`

La interfaz debe devolver información suficiente para:

- saber si la entidad ya existe,
- indicar la réplica asignada,
- confirmar si la operación ha sido aceptada,
- permitir consultar sin exponer estructuras internas.

## 5. Modelo de datos

### Entidad registrada

Cada entidad debe conservar, como mínimo:

- identificador único,
- nombre o descripción,
- réplica asignada,
- indicador de si ya realizó al menos un depósito,
- historial de importes aportados si se quiere auditar.

### Estado por réplica

Cada réplica debe mantener:

- un mapa de entidades registradas,
- un subtotal local de donaciones,
- una lista de donantes o entidades activas,
- sincronización local para accesos concurrentes.

## 6. Flujo de funcionamiento

### Registro

1. El cliente llama a una de las réplicas.
2. La réplica comprueba si la entidad ya está registrada.
3. Si no existe, selecciona la réplica destino con menor número de entidades.
4. Se guarda el alta en la réplica elegida.
5. Se devuelve al cliente la confirmación con la réplica asignada.

### Depósito

1. El cliente usa la réplica asignada.
2. La réplica valida que la entidad esté registrada.
3. Se incrementa el subtotal local.
4. Se marca que la entidad ya realizó al menos un depósito.

### Consultas

1. El cliente consulta desde la réplica asignada.
2. La réplica valida que la entidad esté registrada y haya depositado antes.
3. Si necesita consolidar información, contacta con la otra réplica.
4. Devuelve el resultado agregado al cliente.

## 7. Orden de implementación

Se recomienda implementar en este orden:

1. Definir interfaz remota y DTOs.
2. Implementar el modelo interno de entidad y réplica.
3. Crear una réplica funcional en memoria.
4. Añadir el reparto de altas entre dos réplicas.
5. Implementar depósitos y actualización de subtotales.
6. Implementar consultas consolidadas.
7. Escribir un cliente de pruebas.
8. Probar los casos válidos e inválidos.

## 8. Validaciones obligatorias

La solución base debe impedir:

- registrar una misma entidad dos veces,
- depositar sin haberse registrado,
- consultar sin haber realizado al menos un depósito,
- operar sobre una réplica distinta de la asignada salvo en el alta inicial.

## 9. Pruebas mínimas

- Registrar una entidad nueva.
- Intentar registrar la misma entidad en otra réplica.
- Depositar sin registro previo.
- Depositar tras registrarse.
- Consultar total sin depósitos previos.
- Consultar total después de depositar.
- Verificar que el reparto se hace con menor carga.

## 10. Riesgos técnicos

- Duplicidad de registros si la decisión de alta no está bien encapsulada.
- Inconsistencias si ambas réplicas modifican estado compartido sin disciplina.
- Bloqueos innecesarios si la sincronización es demasiado amplia.
- Complejidad de pruebas si no se separa bien el estado local del global.

## 11. Resultado esperado

Al finalizar esta base, el sistema debe funcionar con dos réplicas, respetar todas las restricciones funcionales del enunciado y dejar una base limpia para la fase extra.
