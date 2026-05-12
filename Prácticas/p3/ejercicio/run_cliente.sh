#!/usr/bin/env sh
set -eu

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
cd "$SCRIPT_DIR"

java -cp . \
  -Djava.security.manager=allow \
  -Djava.security.policy=server.policy \
  ClienteDonaciones "$@"
