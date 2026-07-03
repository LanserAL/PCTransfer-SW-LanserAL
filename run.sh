#!/bin/bash

# Salir inmediatamente si ocurre un error
set -e

echo "=== Compilando Local Share App ==="
mkdir -p bin
javac -d bin -sourcepath src src/com/localshare/Main.java

echo "=== Compilación exitosa ==="
echo "Ejecutando la aplicación..."
java -cp bin com.localshare.Main
