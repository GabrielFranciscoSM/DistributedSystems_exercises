# Ejercicio base - RMI replicado

## Objetivo

Esta implementación resuelve la versión base del ejercicio:

- dos réplicas de servidor,
- registro único de entidades,
- depósitos posteriores al alta,
- consultas de total donado y listado de donantes.

## Archivos principales

- `DonacionesService.java`: interfaz remota pública.
- `ReplicaCoordinator.java`: interfaz remota interna entre réplicas.
- `ReplicaDonaciones.java`: lógica del servicio.
- `ServidorReplica.java`: arranque de cada réplica.
- `ClienteDonaciones.java`: cliente de prueba y demostración.
- `macro`: compilación y ejecución de referencia.
- `server.policy`: permisos RMI.

## Cómo funciona

1. El cliente contacta con una réplica cualquiera para registrar una entidad.
2. La réplica decide cuál tiene menos carga y realiza el alta allí.
3. El cliente usa la réplica asignada para depositar y consultar.
4. Cada réplica mantiene su subtotal local y colabora en consultas globales.

## Quick Start

Desde `Prácticas/p3/ejercicio`:

```bash
sh macro
```

Cliente interactivo (menú en consola):

```bash
java -cp . -Djava.security.manager=allow -Djava.security.policy=server.policy ClienteDonaciones
```

Si prefieres hacerlo a mano:

```bash
rmiregistry &
javac *.java
java -cp . -Djava.security.manager=allow -Djava.security.policy=server.policy ServidorReplica ReplicaA ReplicaA ReplicaB localhost 1099 &
java -cp . -Djava.security.manager=allow -Djava.security.policy=server.policy ServidorReplica ReplicaB ReplicaB ReplicaA localhost 1099 &
java -cp . -Djava.security.manager=allow -Djava.security.policy=server.policy ClienteDonaciones demo localhost ReplicaA entidad1 FundacionAzul 100
```

## Nota

Se conserva `SecurityManager` por compatibilidad con la práctica, usando `-Djava.security.manager=allow` en la ejecución.