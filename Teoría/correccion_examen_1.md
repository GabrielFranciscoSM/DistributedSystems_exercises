# Ejercicio

## Datos

1. registrar
2. listar
3. seleccionar
4. deseleccionar
5. consultar
6. editar
7. eliminar

## Solución

servidor::[i:1...n]

seleccionados

do

* [ ] empty(seleccionar) y empty(deseleccionar) recive registrar (dato) ->



* [ ] empty(seleccionar) y empty(deseleccionar) recive listar() ->



* [ ] --- recive seleccionar(contactos) ->

- sleccionados = seleccionados + contactos.count()

* [ ] seleccionados > 0 recive deseleccionar(cont) ->



* [ ] empty(seleccionar) y empty(deseleccionar) y seleccionados == 1 recive consultar (contacto) ->



* [ ] empty(seleccionar) y empty(deseleccionar) y seleccionados == 1 recive editar(contacto) ->



* [ ] empty(seleccionar) y empty(deseleccionar) y seleccionados > 0 recive eleminar(contacto)
