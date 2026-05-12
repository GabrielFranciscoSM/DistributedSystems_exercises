#!/usr/bin/env bash

# Lanza entorno con N réplicas (y elimina recursos RMI previos)

if [ "$#" -ne 1 ]; then
    echo "Uso: $0 <n>"
    echo "Ejemplo: $0 3"
    exit 1
fi

N=$1

if ! [[ "$N" =~ ^[0-9]+$ ]] || [ "$N" -lt 1 ]; then
    echo "Error: 'n' debe ser un entero positivo."
    exit 1
fi

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
cd "$SCRIPT_DIR"

echo "=========================================="
echo " 1. Liberando y Reiniciando RMI"
echo "=========================================="
# Liberar rmi
if [ -f "../liberar_rmi.sh" ]; then
    ../liberar_rmi.sh
else
    echo "Aviso: no se encontró ../liberar_rmi.sh"
fi

# Arrancar registry
./run_registry.sh &
REGISTRY_PID=$!
sleep 2

echo ""
echo "=========================================="
echo " 2. Lanzando $N Réplicas"
echo "=========================================="

# Construimos la lista de todos los peers
PEERS=()
for i in $(seq 1 "$N"); do
    PEERS+=("Replica$i")
done

REPLICA_PIDS=()

for i in $(seq 1 "$N"); do
    TARGET_REPLICA="Replica$i"
    
    # Obtener el resto de peers para esta réplica
    OTHER_PEERS=()
    for p in "${PEERS[@]}"; do
        if [ "$p" != "$TARGET_REPLICA" ]; then
            OTHER_PEERS+=("$p")
        fi
    done
    
    echo " -> Iniciando $TARGET_REPLICA (hermanas: ${OTHER_PEERS[*]})"
    
    # Redirigir logs a ficheros separados para entenderlos mejor
    LOG_FILE="out_${TARGET_REPLICA}.log"
    java -cp . \
        -Djava.security.manager=allow \
        -Djava.security.policy=server.policy \
        ServidorReplica "$TARGET_REPLICA" "$TARGET_REPLICA" localhost 1099 "${OTHER_PEERS[@]}" > "$LOG_FILE" 2>&1 &
    
    REPLICA_PIDS+=($!)
done

echo ""
echo "======================================================"
echo " Todas las réplicas lanzadas en background."
echo " Sus logs de consola se guardan en out_ReplicaX.log"
echo ""
echo " Para probar el sistema ejecuta el cliente:"
echo " ./run_cliente.sh"
echo "======================================================"
echo ""
echo "Pulse ENTER para detener el entorno (matará réplicas y registry)..."
read -r 

echo "Parando réplicas..."
for pid in "${REPLICA_PIDS[@]}"; do
    kill "$pid" 2>/dev/null
done

echo "Parando registry..."
kill "$REGISTRY_PID" 2>/dev/null

echo "Limpieza completada. Adiós!"
