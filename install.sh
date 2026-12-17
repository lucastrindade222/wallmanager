#!/usr/bin/env bash
# ./install.sh        instala o terminal (nativo)
# ./install.sh --gui  instala também o modo gráfico (JVM)
set -euo pipefail
cd "$(dirname "$0")"
mvn clean package -Dnative
install -Dm755 target/wall-runner "$HOME/.local/bin/wall"
install -Dm755 tray/wall-tray "$HOME/.local/bin/wall-tray"

if [[ "${1:-}" == "--gui" ]]; then
  mvn clean package -Pgui
  install -Dm644 target/wall-runner.jar "$HOME/.local/share/wallmanager/wall-gui.jar"
  cat > "$HOME/.local/bin/wall-gui" <<'LAUNCHER'
#!/usr/bin/env bash
exec java -jar "$HOME/.local/share/wallmanager/wall-gui.jar" --gui
LAUNCHER
  chmod +x "$HOME/.local/bin/wall-gui"
fi
echo "Instalado."
