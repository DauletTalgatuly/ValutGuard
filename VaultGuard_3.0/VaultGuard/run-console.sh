#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
command -v mvn >/dev/null 2>&1 || { echo "Apache Maven 3.9+ is required." >&2; exit 1; }
mvn clean package
java -cp target/vaultguard-1.0.0.jar kz.kaznaru.vaultguard.app.ConsoleApp
