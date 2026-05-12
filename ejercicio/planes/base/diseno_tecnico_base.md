# Diseño técnico base - Ejercicio RMI

Este documento concreta la solución mínima del ejercicio y traduce el plan base en decisiones de diseño, clases y responsabilidades.

## 1. Objetivo técnico

Construir una aplicación RMI con dos réplicas que permita:

- registrar entidades de forma única,
- aceptar donaciones después del alta,
- consultar total donado y listado de donantes,
- mantener una réplica asignada por entidad,
- preservar un diseño limpio para futuras ampliaciones.

## 2. Estructura recomendada de paquetes

Para una práctica pequeña puede mantenerse el default package, pero la versión limpia debería organizarse así:

- `common/`: interfaces remotas y DTOs.
- `server/`: implementación del servicio y gestión de estado.
- `client/`: cliente de prueba.
- `model/`: entidades de dominio y clases de apoyo.

## 3. Contrato remoto

### Interfaz principal

Definir una interfaz remota, por ejemplo `DonacionesService`, con estas operaciones:

- `RegistroResult registrarEntidad(EntidadRequest request)`
- `OperacionResult depositarDonacion(String idEntidad, double cantidad)`
- `ConsultaResult consultarTotalDonado(String idEntidad)`
- `ListaDonantesResult listarDonantes(String idEntidad)`

### Principio de diseño

La interfaz no debe exponer estructuras internas. Los resultados deben llegar encapsulados en DTOs simples y estables.

## 4. DTOs recomendados

### `EntidadRequest`

Contiene los datos necesarios para registrar una entidad:

- `idEntidad`
- `nombre`
- datos opcionales de contacto o descripción

### `RegistroResult`

Devuelve:

- confirmación de registro,
- réplica asignada,
- mensaje descriptivo,
- indicador de si ya existía.

### `OperacionResult`

Devuelve:

- éxito o error,
- mensaje de validación,
- subtotal local actualizado si procede.

### `ConsultaResult`

Devuelve:

- total agregado,
- validación de acceso,
- mensaje explicativo.

### `ListaDonantesResult`

Devuelve:

- lista consolidada de donantes,
- validación de acceso,
- mensaje descriptivo.

## 5. Modelo de dominio

### `EntidadRegistrada`

Entidad de dominio con estos campos mínimos:

- `idEntidad`
- `nombre`
- `replicaAsignada`
- `haDepositado`
- `totalDonadoPorEntidad`

### `ReplicaEstado`

Estado local de cada réplica:

- `Map<String, EntidadRegistrada>` para búsquedas rápidas,
- `List<String>` o conjunto para donantes,
- `double subtotalLocal`,
- referencias a la otra réplica para consultas consolidadas.

## 6. Clases principales

### `ReplicaDonaciones`

Implementa la interfaz remota y concentra la lógica funcional.

Responsabilidades:

- registrar entidades,
- validar depósitos,
- actualizar subtotales,
- responder consultas,
- coordinarse con la réplica hermana cuando sea necesario.

### `ServidorReplica`

Clase de arranque.

Responsabilidades:

- crear o enlazar el registry,
- exportar el objeto remoto,
- publicar el nombre lógico del servicio,
- dejar la réplica lista para aceptar peticiones.

### `ClienteDonaciones`

Cliente de prueba o demostración.

Responsabilidades:

- obtener la referencia RMI,
- registrar una entidad,
- realizar depósitos,
- consultar total y donantes.

### `ReplicaInfo`

Clase auxiliar para manejar referencias entre réplicas.

Puede incluir:

- nombre lógico,
- host,
- referencia remota,
- carga actual de registros.

## 7. Lógica de negocio

### Registro

1. El cliente llama a una réplica cualquiera.
2. La réplica comprueba si la entidad existe.
3. Si no existe, calcula qué réplica tiene menos carga.
4. Se registra la entidad en la réplica destino.
5. Se devuelve la réplica asignada al cliente.

### Depósito

1. El cliente llama a la réplica asignada.
2. La réplica valida que la entidad exista.
3. Se incrementa el subtotal local.
4. Se marca que la entidad ya depositó.
5. Se registra el importe en el historial local.

### Consultas

1. El cliente consulta desde su réplica asignada.
2. La réplica valida que el cliente esté registrado y haya depositado al menos una vez.
3. Si hace falta, consulta a la otra réplica.
4. Devuelve el total o la lista consolidada.

## 8. Sincronización mínima

La base no necesita exclusión mutua distribuida. Basta con:

- `synchronized` en los métodos que mutan estado,
- protección del mapa de entidades,
- protección de subtotales y listas,
- lógica determinista para desempatar réplicas.

## 9. Criterios de calidad

El código de la base debe ser:

- corto pero expresivo,
- con nombres claros,
- con una clase por responsabilidad,
- fácil de probar con el cliente,
- suficientemente modular para que la extensión no rompa la base.

## 10. Secuencia recomendada de implementación

1. Definir interfaz y DTOs.
2. Implementar `EntidadRegistrada` y `ReplicaEstado`.
3. Programar `ReplicaDonaciones` con registros en memoria.
4. Añadir reparto entre dos réplicas.
5. Añadir depósitos.
6. Implementar consultas consolidadas.
7. Crear `ServidorReplica` y `ClienteDonaciones`.
8. Probar casos válidos e inválidos.

## 11. Casos de prueba

- Alta correcta de una entidad nueva.
- Rechazo de alta duplicada.
- Rechazo de depósito sin alta.
- Depósito correcto tras alta.
- Consulta bloqueada si aún no hay depósitos.
- Consulta correcta tras depósito.
- Asociación estable a una sola réplica.

## 12. Resultado esperado

La base debe dejar un sistema RMI limpio, legible y funcional con dos réplicas, listo para que la fase extra amplíe el modelo sin reescribir el núcleo.
