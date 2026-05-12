# Guía de Ejecución - Calculadora Thrift (Práctica 2.2)

Esta práctica emplea una arquitectura de dos servidores y un cliente. Es **muy importante** levantar los componentes en el orden correcto para que el cliente final (Python) pueda conectarse al frontend (Python), y este a su vez al backend matemático (Rust).

## 1. Levantar el Backend Matemático (Rust)
El backend de Rust es independiente y el frontend de Python depende de él. Escucha en el puerto `9091`.

1. Abre una nueva terminal.
2. Navega al directorio del backend:
   ```bash
   cd Prácticas/p2.2/backend_server
   ```
3. Compila y ejecuta el servidor de Rust:
   ```bash
   cargo run --release
   ```
*(Verás un mensaje indicando que el servidor de Rust está corriendo en 127.0.0.1:9091)*

---

## 2. Levantar el Frontend / Parseador (Python)
Este servidor expone el servicio al cliente final, parsea el string y hace de intermediario comunicándose con Rust. Escucha en el puerto `9090`.

1. Abre una **segunda** terminal.
2. Navega al directorio raíz de la práctica:
   ```bash
   cd Prácticas/p2.2
   ```
3. Activa el entorno virtual donde instalamos la librería de thrift con `uv`:
   ```bash
   source .venv/bin/activate
   ```
4. Navega al directorio del parser y levántalo:
   ```bash
   cd parser_server
   python server.py
   ```
*(Verás un mensaje indicando que el servidor Frontend está corriendo en el 9090)*

---

## 3. Ejecutar el Cliente (Python)
Aquí es donde mandamos a resolver nuestras operaciones.

1. Abre una **tercera** terminal.
2. Navega al directorio raíz de la práctica y activa el entorno:
   ```bash
   cd Prácticas/p2.2
   source .venv/bin/activate
   ```
3. Entra en la carpeta del cliente y úsalo pasándole la expresión entre comillas:
   ```bash
   cd client
   
   # Ejemplos de ejecución:
   python client.py "10 + 2"
   python client.py "area_circle(5)"
   python client.py "area_square(4)"
   python client.py "area_triangle(10, 5)"
   ```

---

## (Opcional) Script automatizado todo-en-uno
También puedes ejecutar el script de pruebas automatizado, que por debajo levanta momentáneamente ambos servidores, lanza varios casos de prueba, y finalmente los cierra él solo. 

Solo necesitas correr desde la raíz de `p2.2`:
```bash
source .venv/bin/activate
python test_client.py
```
