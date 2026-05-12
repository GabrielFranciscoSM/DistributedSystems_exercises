#!/usr/bin/env sh
set -eu

echo "[INFO] Procesos RMI/Java detectados antes de limpiar:"
pgrep -af 'rmiregistry|RegistryLauncher|ServidorReplica|ClienteDonaciones|java .* (Ejemplo|servidor|Cliente_Ejemplo|Cliente_Ejemplo_Multi_Threaded|cliente|RegistryLauncher|ServidorReplica|ClienteDonaciones)( |$)' || true

echo "[INFO] Terminando procesos rmiregistry..."
pkill -f 'rmiregistry' || true

echo "[INFO] Terminando procesos del ejercicio base..."
pkill -f 'RegistryLauncher' || true
pkill -f 'ServidorReplica' || true
pkill -f 'ClienteDonaciones' || true

echo "[INFO] Terminando procesos Java de ejemplos RMI..."
pkill -f 'java .* (Ejemplo|servidor|Cliente_Ejemplo|Cliente_Ejemplo_Multi_Threaded|cliente)( |$)' || true

sleep 1

echo "[INFO] Procesos restantes tras limpiar:"
pgrep -af 'rmiregistry|RegistryLauncher|ServidorReplica|ClienteDonaciones|java .* (Ejemplo|servidor|Cliente_Ejemplo|Cliente_Ejemplo_Multi_Threaded|cliente|RegistryLauncher|ServidorReplica|ClienteDonaciones)( |$)' || true

echo "[INFO] Puerto 1099 en escucha (si aparece salida, sigue ocupado):"
if command -v lsof >/dev/null 2>&1; then
  lsof -nP -iTCP:1099 -sTCP:LISTEN || true
else
  echo "lsof no disponible"
fi
