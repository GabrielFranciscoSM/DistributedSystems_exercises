# Sistema Domótico Extendido: Funcionalidades Avanzadas

## 1. Sensores Adicionales

| Sensor                           | Unidad      | Rango Típico | Descripción                                         |
| -------------------------------- | ----------- | ------------- | ---------------------------------------------------- |
| **Humedad Exterior**       | %           | 0-100         | Detecta lluvia o humedad ambiental exterior          |
| **Calidad del Aire (O₂)** | ppm/índice | 0-1000        | Mide concentración de oxígeno o índice de calidad |

## 2. Actuadores Adicionales

| Actuador                      | Estados              | Descripción                                |
| ----------------------------- | -------------------- | ------------------------------------------- |
| **Ventanas**            | abierta / cerrada    | Control motorizado de ventanas automáticas |
| **Toldo Automático**   | extendido / recogido | Protección solar y lluvia                  |
| **Purificador de Aire** | encendido / apagado  | Sistema de filtración y purificación      |

---

## 3. Reglas de Automatización

### Nivel 1: Reglas Básicas (Reacción Simple)

**R1.1 - Activación del Purificador**

- **CUANDO:** Calidad del aire < 400 ppm
- **ENTONCES:** Encender purificador
- **ALARMA:** "Calidad del aire baja: purificador activado"

**R1.2 - Cierre Automático de Ventanas (Seguridad)**

- **CUANDO:** A/A encendido y ventanas abiertas
- **ENTONCES:** Cerrar ventanas inmediatamente
- **ALARMA:** "Eficiencia energética: A/A activado, ventanas cerradas"

**R1.3 - Control del Toldo**

- **CUANDO:** Luminosidad > 700 lux (luz solar directa fuerte)
- **ENTONCES:** Extender toldo automáticamente
- **ALARMA:** "Protección solar: toldo extendido"

### Nivel 2: Reglas Complejas (Lógica Condicional)

**R2.1 - Ventilación Inteligente**

- **CUANDO:** (Calidad del aire < 400 ppm) Y (ventanas cerradas) Y (no llueve)
- **ENTONCES:** Abrir ventanas para ventilar natural
- **NOTA:** Si lluvia se detecta mientras se ejecuta, revertir automáticamente
- **ALARMA:** "Ventilación natural activada: mejorando calidad del aire"

**R2.2 - Protección contra Lluvia**

- **CUANDO:** Humedad exterior > 80% durante 3 mediciones consecutivas
- **ENTONCES:** Cerrar ventanas, recoger toldo
- **PRIORIDAD:** Alta (seguridad)
- **ALARMA:** "Lluvia detectada: protección de lluvia activada"

**R2.3 - Conflicto A/A vs Ventilación**

- **CUANDO:** A/A encendido Y ventanas se abren manualmente
- **ENTONCES:**
  - Registrar evento de ineficiencia
  - Apagar A/A durante 5 minutos
  - Enviar notificación al usuario
- **ALARMA:** "Conflicto detectado: ventanas abiertas con A/A encendido. A/A pausado 5 min."

## 4. Matriz de Prioridades y Conflictos

| Situación                   | Conflicto                 | Acción Prioritaria        | Acción Secundaria            | Timeout |
| ---------------------------- | ------------------------- | -------------------------- | ----------------------------- | ------- |
| Lluvia + Calidad aire baja   | Seguridad vs Ventilación | Cerrar ventanas (lluvia)   | Purificador encendido         | N/A     |
| A/A + Ventanas abiertas      | Eficiencia vs Confort     | Cerrar ventanas            | Avisar usuario                | 5 min   |
| Modo Lluvia + Manual ventana | Seguridad vs Libertad     | Bloquear acción           | Notificar razón              | 5 min   |
| Alta temp + Humedad alta     | Confort vs Seguridad      | Activar A/A + cerrar toldo | Purificador si necesario      | N/A     |
| Baja calidad aire + Lluvia   | Aire limpio vs Seguridad  | Purificador solo           | Avisar necesidad ventilación | N/A     |

---

## 5. Estados Globales del Sistema

### Estados Posibles

- **NORMAL:** Todas las medidas en rango óptimo
- **LLUVIA:** Protección activa, ventanas bloqueadas
- **ALERTA_CLIMA:** Temperatura o humedad fuera de rango
- **ALERTA_AIRE:** Calidad del aire comprometida
- **CONFLICTO:** Dos reglas en lucha (esperar resolución automática)
- **MODO_AHORRO:** Usuario o horario nocturno activo

---

## 6. Consideraciones de Implementación

### Almacenamiento de Estado

- Mantener ventana deslizante de últimas 10 mediciones de cada sensor
- Registrar timestamp de cada cambio de estado para análisis histórico
- Guardar "tiempo en estado" para detectar patrones

### Detección de Falsos Positivos

- Humedad: requiere 3 mediciones consecutivas antes de actuar
- Calidad aire: usar promedio móvil de 5 mediciones
- Temperatura: tolerancia de ±0.5°C antes de cambio de estado

### Mecanismo de "Revertir"

- Toda acción automática es revertible dentro de 30 segundos si el sensor cambia
- Ejemplo: Si lluvia se detecta pero desaparece al segundo siguiente, no cerrar ventanas

### Notificaciones al Usuario

- **Rojo/Alarma:** Lluvia detectada, conflicto crítico, fallo de sensor
- **Amarillo/Aviso:** Modo activado, cambio de estado importante
- **Verde/Info:** Acción automática completada con éxito

---

## 7. Ejemplo de Flujo Completo

```
[Usuario abre ventanas] 
  → Temperatura exterior: 35°C, A/A estaba encendido
  → R1.2 dispara: "Cierre automático de ventanas"
  → Ventanas se cierran, A/A continúa
  → Notificación: "Eficiencia energética: A/A activo, ventanas cerradas automáticamente"
  → Evento registrado en histórico
```
