#!/usr/bin/env bash
# ── Multi-User Chat — GUI Build & Run Script ─────────────────────────────────
# Usage:
#   ./run.sh server          — Start the chat server (port 5000)
#   ./run.sh client          — Launch the Swing GUI client
#   ./run.sh build           — Compile only

SRC_DIR="src"
OUT_DIR="out"

compile() {
    echo "[BUILD] Compiling sources…"
    mkdir -p "$OUT_DIR"
    find "$SRC_DIR" -name "*.java" | xargs javac -d "$OUT_DIR" 2>&1
    if [ $? -ne 0 ]; then
        echo "[ERROR] Compilation failed."
        exit 1
    fi
    echo "[BUILD] Done."
}

case "$1" in
    build)
        compile
        ;;
    server)
        compile
        echo "[SERVER] Starting on port 5000…"
        java -cp "$OUT_DIR" chatapp.server.Server ${2:-5000}
        ;;
    client)
        compile
        echo "[CLIENT] Launching GUI…"
        java -cp "$OUT_DIR" chatapp.client.ChatClientGUI
        ;;
    *)
        echo "Usage: $0 {build|server|client}"
        echo "  build   — Compile all sources"
        echo "  server  — Run the chat server"
        echo "  client  — Launch the Swing GUI client"
        ;;
esac
