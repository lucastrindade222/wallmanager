# Wall Manager

Gerenciador de wallpapers em vídeo para Linux/Wayland. Ele lê os itens do tipo **vídeo** que você assinou no Workshop do Wallpaper Engine (Steam) e permite pré-visualizar, aplicar, parar e restaurar, pelo terminal ou por uma interface gráfica.

Feito com Java 25, Quarkus, Picocli, JLine e GraalVM Native Image.

## Download
| Arquivo | O que é |
|---|---|
| [wall](https://github.com/lucastrindade222/wallmanager/releases/latest/download/wall) | Binário nativo do terminal (Linux x86_64) |
| [wall-gui.jar](https://github.com/lucastrindade222/wallmanager/releases/latest/download/wall-gui.jar) | Interface gráfica (requer Java 25) |
| [wall-tray](https://github.com/lucastrindade222/wallmanager/releases/latest/download/wall-tray) | Ícone da bandeja |
| [SHA256SUMS](https://github.com/lucastrindade222/wallmanager/releases/latest/download/SHA256SUMS) | Checksums |

## Capturas de tela

### Terminal
![Menu no terminal](docs/screenshots/terminal.png)

### Interface gráfica
![Interface gráfica](docs/screenshots/gui.png)

## Recursos
- Menu interativo no terminal, com cores e navegação por teclado
- Interface gráfica com miniaturas e busca
- Preview com `mpv`
- Wallpaper em segundo plano com `mpvpaper` e ícone na bandeja
- Restauração automática do último wallpaper ao iniciar a sessão

## Ambiente de teste
| Item | Versão |
|---|---|
| Distribuição | CachyOS x86_64 |
| Kernel | Linux 7.3.4-1-cachyos |
| Terminal | kitty 0.51.0 |
| Compositor | niri 26.04 (Wayland) |

Outras distribuições e compositores não foram testados.

## Requisitos
- **`mpvpaper` (obrigatório):** sem ele o wallpaper não é aplicado
- `mpv`, para o preview
- Steam com o Wallpaper Engine e ao menos um wallpaper de vídeo do Workshop
- Ícone na bandeja (opcional): `python-gobject`, `gtk3`, `libayatana-appindicator` e uma barra com bandeja
- Interface gráfica (opcional): Java 25 e Chromium, Chrome, Edge ou Brave

```bash
sudo pacman -S --needed mpv python-gobject gtk3 libayatana-appindicator chromium
paru -S mpvpaper
```

## Instalação pelo GitHub Releases
Os comandos abaixo baixam a versão mais recente.

```bash
mkdir -p ~/.local/bin && cd /tmp
BASE=https://github.com/lucastrindade222/wallmanager/releases/latest/download
curl -fLO $BASE/wall -fLO $BASE/wall-tray -fLO $BASE/wall-gui.jar -fLO $BASE/SHA256SUMS
sha256sum -c SHA256SUMS
install -m755 wall wall-tray ~/.local/bin/
install -Dm644 wall-gui.jar ~/.local/share/wallmanager/wall-gui.jar
printf '#!/bin/sh\nexec java -jar "$HOME/.local/share/wallmanager/wall-gui.jar" --gui\n' > ~/.local/bin/wall-gui
chmod +x ~/.local/bin/wall-gui
```

Confira se `~/.local/bin` está no seu `PATH`.

## Compilar do código-fonte
Requer Maven e GraalVM ou Mandrel para JDK 25.

```bash
./install.sh         # terminal (binário nativo)
./install.sh --gui   # terminal e interface gráfica
```

## Uso
| Comando | Ação |
|---|---|
| `wall` | Abre o menu no terminal |
| `wall --gui` | Abre a interface gráfica |
| `wall --list` | Lista os wallpapers |
| `wall --apply <ID>` | Aplica um wallpaper |
| `wall --restore` | Reaplica o último |
| `wall --stop` | Para o wallpaper |
| `wall --status` | Mostra se está rodando |

No menu: `↑`/`↓` ou `j`/`k` movem, `Enter` aplica, `P` abre o preview, `S` para e `Q` sai.

## Configuração no niri
Em `~/.config/niri/config.kdl`:

```kdl
spawn-at-startup "sh" "-c" "$HOME/.local/bin/wall --restore"

window-rule {
    match title="^Wallpaper Preview$"
    open-floating true
}
```

## Aviso
Projeto independente, sem vínculo com a Valve ou com o Wallpaper Engine.