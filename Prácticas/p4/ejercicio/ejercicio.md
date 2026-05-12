# Sistema domótico básico

Suponga un sistema domótico básico compuesto por:

- **Dos sensores:** luminosidad y temperatura.
- **Dos actuadores:** motor de persiana y sistema de aire acondicionado (A/A).
- **Un servidor:** sirve páginas para mostrar el estado y permite actuar sobre los elementos de la vivienda. Además, incluye un agente capaz de notificar alarmas y tomar decisiones básicas.

El sistema se comporta de la siguiente manera:

## 1. Difusión de medidas de sensores

Los sensores difunden información acerca de las medidas tomadas a través del servidor. Estas medidas serán simuladas mediante un formulario de entrada proporcionado por el servidor para actualizar las mediciones de ambos sensores.

La introducción de una nueva medida en cualquiera de los sensores mediante el formulario conllevará la publicación del correspondiente evento, que incluirá dicha medida. La misma página mostrará los cambios que se produzcan en el estado de los actuadores.

## 2. Funcionalidad del servidor

El servidor proporcionará:

- El formulario/página comentado en el punto anterior.
- La página a la que accederá el usuario (descrita en el punto siguiente).
- La gestión de las suscripciones de los usuarios conectados y del agente a los eventos relacionados con luminosidad y temperatura.
- El almacenamiento de un histórico de los eventos (cambios en las medidas) producidos en el sistema, en una base de datos, con la correspondiente marca de tiempo asociada a cada evento.

## 3. Interfaz de usuario

Cada usuario accederá al estado del sistema a través de la página correspondiente facilitada por el servidor. Dicha página mostrará:

- Las nuevas medidas generadas por los sensores cuando se produzcan.
- El histórico de eventos.
- Las notificaciones recibidas.

Además, el usuario podrá:

- Abrir/cerrar la persiana.
- Encender/apagar el sistema de aire acondicionado en cualquier momento.

## 4. Agente y alarmas

El agente detectará cuando las medidas sobrepasen ciertos umbrales máximos y mínimos, tanto de luminosidad como de temperatura, enviando en tales casos alarmas (eventos con el texto de la alarma producida) a todos los usuarios conectados al sistema.

La detección de determinados eventos producirá cambios automáticos en el estado de los actuadores, según las siguientes reglas:

- **Si la luminosidad sobrepasa el máximo establecido:** se producirá el cierre automático de la persiana.
- **Si la temperatura cae por debajo del mínimo establecido:** se producirá el apagado del aire acondicionado.
- **Si la temperatura excede el máximo establecido:** se encenderá el aire acondicionado.
