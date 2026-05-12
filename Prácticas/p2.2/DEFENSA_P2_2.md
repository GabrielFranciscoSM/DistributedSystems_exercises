# Defensa Práctica 2.2 (Thrift: Frontend Python + Backend Rust)

## 1) Mensaje de apertura

Esta práctica implementa una calculadora distribuida usando **Apache Thrift** con arquitectura de dos niveles:

1. **Frontend Python** (puerto 9090): expone `eval_expr`, parsea expresiones y coordina llamadas remotas.
2. **Backend Rust** (puerto 9091): ejecuta operaciones matemáticas y geométricas.

El objetivo principal es demostrar interoperabilidad entre lenguajes (Python-Rust) a través de un único contrato Thrift.

---

## 2) Contrato Thrift (IDL)

Archivo clave: `calculator.thrift`.

### 2.1 Tipos

- `EvalResult { ok, value, error }`
- `Operands { op1, op2 }`

### 2.2 Servicios

- `CalculatorFrontend`
  - `eval_expr(string expr) -> EvalResult`

- `CalculatorBackend`
  - Operaciones clásicas: `add`, `sub`, `mul`, `div`, `pow`, `sqr_root`, `log`, `sin`, `cos`, `tan`
  - Operaciones añadidas: `area_circle`, `area_triangle`, `area_square`

**Qué decir al profesor**:
> El IDL me permite fijar contrato una sola vez y generar código para Python y Rust. Esa neutralidad de lenguaje es la ventaja clave de Thrift en sistemas heterogéneos.

---

## 3) Flujo completo de ejecución

1. Cliente Python envía string al frontend (`eval_expr`).
2. Frontend crea parser de descenso recursivo y valida sintaxis.
3. Cada operación/función se invoca en backend Rust vía cliente Thrift.
4. Backend computa, valida dominios y responde.
5. Frontend devuelve `EvalResult` al cliente.

---

## 4) Explicación del frontend Python

Archivo principal: `gen-py/server.py`.

## 4.1 Parser por descenso recursivo

Niveles:
- `parse_expression`: `+` y `-`
- `parse_term`: `*` y `/`
- `parse_pow`: `^`
- `parse_factor`: números, paréntesis y funciones (`sin`, `cos`, `log`, `area_circle`, etc.)

Gramática efectiva:

- `expression := term (('+'|'-') term)*`
- `term := pow (('*'|'/') pow)*`
- `pow := factor ('^' factor)*`
- `factor := number | '(' expression ')' | function_call`

## 4.2 Gestión de errores

- Clase `ParserError` con puntero visual de posición.
- Rechazo de operadores consecutivos.
- Validación de paréntesis/cierre de funciones.
- Propagación de errores de transporte (`TTransportException`) y de aplicación (`TApplicationException`).

## 4.3 Conexión al backend

- `CalculatorFrontendHandler` mantiene transporte hacia Rust.
- `_ensure_backend_connection()` reabre si estaba cerrada.
- Si backend cae, se responde error controlado en `EvalResult`.

---

## 5) Explicación del backend Rust

Archivo principal: `backend_server/src/main.rs`.

## 5.1 Implementación del trait

Se implementa `CalculatorBackendSyncHandler`:
- `handle_add`, `handle_sub`, `handle_mul`, `handle_div`, `handle_pow`
- trigonometría y funciones avanzadas
- áreas geométricas

## 5.2 Validaciones de dominio

- `div`: error de aplicación si divisor es 0.
- `sqr_root`: error si número negativo.
- `log`: error si valor no positivo.
- áreas: error si parámetros negativos.

## 5.3 Concurrencia

- Servidor Thrift configurado con pool de hilos (`10`), útil para peticiones concurrentes.

---

## 6) Diferencias clave entre p2 y p2.2 (muy preguntable)

1. Middleware:
- p2: Sun RPC + XDR + rpcgen
- p2.2: Thrift + generación multi-lenguaje

2. Lenguajes:
- p2: C-C
- p2.2: Python-Rust

3. Manejo de errores:
- p2: patrón `NAN` + errores en frontend
- p2.2: excepciones de Thrift + `EvalResult`

4. Extensibilidad:
- p2.2 añade funciones de área sin tocar cliente de bajo nivel en C.

---

## 7) Guion de defensa (10-12 min)

## 7.1 Minuto 0-2

- Presentar problema y arquitectura bilingüe (Python-Rust).

## 7.2 Minuto 2-4

- Enseñar `calculator.thrift` y explicar contrato único.

## 7.3 Minuto 4-8

- Enseñar parser en `server.py`:
  - precedencia,
  - parseo de funciones con argumentos,
  - llamada remota por cada operación.

## 7.4 Minuto 8-10

- Enseñar backend Rust:
  - validaciones,
  - errores de aplicación,
  - threadpool.

## 7.5 Minuto 10-12

- Demo completa con casos correctos y de error.

---

## 8) Demo en vivo

## 8.1 Arranque en orden correcto

Terminal 1 (backend Rust):
```bash
cd Prácticas/p2.2/backend_server
cargo run --release
```

Terminal 2 (frontend Python):
```bash
cd Prácticas/p2.2
source .venv/bin/activate
cd gen-py
python server.py
```

Terminal 3 (cliente):
```bash
cd Prácticas/p2.2
source .venv/bin/activate
cd gen-py
python client.py "10 + 2"
```

## 8.2 Casos recomendados

Correctos:
- `3 + 2 * (4 - 1)`
- `pow(2,3)` no aplica como función del parser; usar `2 ^ 3`
- `area_circle(5)`
- `area_triangle(10, 5)`

Errores:
- `10 / 0`
- `log(-1)`
- `3 + * 2`
- `area_triangle(10)`

---

## 9) Preguntas de profesor y respuestas

1. ¿Qué ventaja da Thrift frente a RPC clásico?
- Contrato agnóstico de lenguaje, código generado para múltiples runtimes, transporte/protocolo bien definidos.

2. ¿Dónde está la precedencia?
- En la cascada de parseo recursivo (`expression -> term -> pow -> factor`).

3. ¿Cómo llega un error de Rust a Python?
- Rust lanza `ApplicationError`; frontend Python lo captura como `TApplicationException` y lo transforma en `ParserError/EvalResult`.

4. ¿Qué pasa si backend no está levantado?
- `_ensure_backend_connection` falla y devuelve mensaje de backend no disponible.

5. ¿Cómo escalarías?
- Multiplicar instancias backend y añadir balanceo delante del frontend, o desacoplar frontend en microservicio con cola.

6. ¿Qué decisión de diseño destacarías?
- El frontend no calcula; solo parsea/orquesta. El backend encapsula dominio matemático.

---

## 10) Limitaciones y mejoras

Limitaciones:
1. `^` queda asociativo a izquierda por implementación iterativa.
2. No hay cache de subexpresiones repetidas.
3. Parser manual (sin generador formal).

Mejoras:
1. Añadir tests unitarios por capa (parser, handler frontend, backend Rust).
2. Añadir timeouts explícitos y reintentos de backend.
3. Soportar funciones variádicas y constantes (`pi`, `e`).
4. Exponer métricas (latencia por operación, tasa de error).

---

## 11) Cierre recomendado

> En p2.2 he demostrado una solución distribuida interoperable Python-Rust basada en contrato Thrift, con parser de expresiones, validación de errores y extensión funcional (áreas geométricas). El diseño separa claramente parsing y cómputo, facilitando mantenibilidad y evolución.
