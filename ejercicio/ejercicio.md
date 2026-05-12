# Ejercicio

El siguiente ejercicio pretende que el estudiante aprenda a diseñar y programar aplicaciones
Clientes-Servidor. Aún siendo un caso sencillo de este tipo de aplicaciones, las interacciones a
resolver entre sus componentes permiten abordar los aspectos más importantes (distribución,
funcionalidad, concurrencia, etc.) a tener en cuenta en el desarrollo de aplicaciones cliente-servidor
de dos etapas.

## Ejercicio Base

El ejercicio consiste en desarrollar en RMI un sistema cliente-servidor teniendo en cuenta los
siguientes requisitos:

1. El servidor será un servidor replicado (con exactamente 2 replicas), cada replica desplegada en una máquina (simulada) diferente, y estará encargado de recibir donaciones de entidades (clientes) para una causa humanitaria.
2. El servidor proporcionará dos operaciones, registro de una entidad interesada (cliente) en la causa, y depósito de una donación a la causa. No es posible realizar un depósito (o más) sin haberse registrado como cliente previamente.
3. Cuando una entidad desea registrarse y contacta con cualquiera de las dos réplicas del servidor, entonces el registro del cliente debe ocurrir realmente y de forma transparente en la réplica con menos entidades registradas. Es decir, el cliente sólo se ha dirigido a una réplica aunque esta no haya sido donde realmente ha quedado registrado, pero a partir de ese momento, el cliente realizará los depósitos en la réplica del servidor donde ha sido registrado.
4. Cada réplica del servidor mantendrá el subtotal de las donaciones realizadas en dicha
replica.
5. Un cliente no podrá registrarse más de una vez, ni siquiera en replicas distintas.
6. Los servidores también ofrecerán dos operaciones de consulta: total donado y listado de donantes. Dichas operaciones sólo podrán llevarse a cabo si el cliente previamente se ha registrado y ha realizado al menos un depósito. Cuando un cliente realice alguna de estas consultas, sólo hará la petición a la réplica donde se encuentra registrado, y ésta será la encargada de devolver el resultado después de solicitar la información oportuna a la otra replica.

## Ejercicio Extra

Para aspirar a la mayor calificación, se han de hacer las siguientes mejoras sobre la implementación anterior:

1. Añadir más operaciones al servidor.
2. Utilizar más de 2 réplicas.
3. Implementar alguno de los algoritmos de exclusión mutua distribuida vistos en teoría (basada en anillo, relojes lógicos, etc.) para garantizar consistencia en la variable replicada del total de donaciones recibidas.