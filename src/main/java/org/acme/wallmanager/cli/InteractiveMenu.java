package org.acme.wallmanager.cli;

import io.quarkus.runtime.annotations.RegisterForReflection;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.acme.wallmanager.model.WallpaperItem;
import org.acme.wallmanager.service.WallpaperService;
import org.jline.keymap.BindingReader;
import org.jline.keymap.KeyMap;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.AttributedString;
import org.jline.utils.AttributedStringBuilder;
import org.jline.utils.AttributedStyle;

import java.io.IOException;
import java.util.List;

@ApplicationScoped
@RegisterForReflection(classNames = "org.jline.terminal.impl.jni.JniTerminalProvider")
public class InteractiveMenu {

    private enum Key { UP, DOWN, ENTER, PREVIEW, STOP, QUIT, OTHER }

    private static final AttributedStyle PLAIN = AttributedStyle.DEFAULT;
    private static final AttributedStyle ACCENT = PLAIN.foreground(AttributedStyle.CYAN).bold();
    private static final AttributedStyle MUTED = PLAIN.foreground(AttributedStyle.BRIGHT);
    private static final AttributedStyle OK = PLAIN.foreground(AttributedStyle.GREEN);
    private static final AttributedStyle ERROR = PLAIN.foreground(AttributedStyle.RED).bold();
    private static final AttributedStyle SELECTED =
            PLAIN.background(AttributedStyle.CYAN).foreground(AttributedStyle.BLACK).bold();

    private record Message(String text, AttributedStyle style) {}

    @Inject
    WallpaperService service;

    public void open() throws IOException, InterruptedException {
        List<WallpaperItem> items = service.list();
        if (items.isEmpty()) {
            System.out.println("Nenhum wallpaper de vídeo encontrado.");
            return;
        }
        try (Terminal terminal = TerminalBuilder.builder().system(true).provider("jni").dumb(false).build()) {
            Attributes original = terminal.getAttributes();
            KeyMap<Key> keys = keyMap();
            BindingReader reader = new BindingReader(terminal.reader());
            int selected = 0;
            int top = 0;
            Message message = new Message("", PLAIN);
            String active = activeId();
            try {
                enter(terminal);
                while (true) {
                    int rows = Math.max(1, terminal.getHeight() - 6);
                    if (selected < top) top = selected;
                    if (selected >= top + rows) top = selected - rows + 1;
                    draw(terminal, items, selected, top, rows, active, message);

                    Key key = reader.readBinding(keys);
                    if (key == null || key == Key.QUIT) break;
                    WallpaperItem item = items.get(selected);
                    try {
                        switch (key) {
                            case UP -> selected = (selected - 1 + items.size()) % items.size();
                            case DOWN -> selected = (selected + 1) % items.size();
                            case ENTER -> {
                                service.apply(item);
                                active = item.id();
                                message = new Message("✔ Aplicado: " + item.title(), OK);
                            }
                            case STOP -> {
                                message = new Message(service.stop()
                                        ? "■ Wallpaper parado." : "Nada estava rodando.", MUTED);
                                active = "";
                            }
                            case PREVIEW -> {
                                // devolve o terminal normal ao mpv e recupera depois
                                leave(terminal, original);
                                try {
                                    service.preview(item);
                                } finally {
                                    enter(terminal);
                                }
                            }
                            default -> { }
                        }
                    } catch (IOException e) {
                        message = new Message("✖ " + e.getMessage(), ERROR);
                        active = activeId();
                    }
                }
            } finally {
                leave(terminal, original);
            }
        }
    }

    /** ID do wallpaper que está rodando, ou vazio. */
    private String activeId() throws IOException, InterruptedException {
        return service.isRunning() ? service.lastId().orElse("") : "";
    }

    private static KeyMap<Key> keyMap() {
        KeyMap<Key> map = new KeyMap<>();
        map.setNomatch(Key.OTHER);
        map.setUnicode(Key.OTHER);
        map.bind(Key.UP, "\033[A", "\033OA", "k", "K");
        map.bind(Key.DOWN, "\033[B", "\033OB", "j", "J");
        map.bind(Key.ENTER, "\r", "\n");
        map.bind(Key.PREVIEW, "p", "P");
        map.bind(Key.STOP, "s", "S");
        map.bind(Key.QUIT, "q", "Q", "\003");
        return map;
    }

    private static void enter(Terminal terminal) {
        terminal.enterRawMode();
        Attributes raw = terminal.getAttributes();
        raw.setLocalFlag(Attributes.LocalFlag.ISIG, false); // Ctrl+C chega como tecla
        terminal.setAttributes(raw);
        terminal.writer().print("\033[?1049h\033[?25l"); // tela alternativa, sem cursor
        terminal.flush();
    }

    private static void leave(Terminal terminal, Attributes original) {
        terminal.writer().print("\033[?25h\033[?1049l");
        terminal.flush();
        terminal.setAttributes(original);
    }

    private static void draw(Terminal terminal, List<WallpaperItem> items, int selected,
                             int top, int rows, String active, Message message) {
        int width = Math.max(30, terminal.getWidth() - 1);
        var screen = new StringBuilder("\033[H");
        String rule = "─".repeat(width);

        line(screen, width, new AttributedStringBuilder()
                .styled(ACCENT, " ◆ WALL MANAGER")
                .styled(MUTED, "   " + items.size() + " vídeos   ")
                .styled(active.isEmpty() ? MUTED : OK, active.isEmpty() ? "○ parado" : "● rodando"));
        line(screen, width, new AttributedStringBuilder().styled(MUTED, rule));

        for (int i = top; i < top + rows; i++) {
            var row = new AttributedStringBuilder();
            if (i < items.size()) {
                WallpaperItem w = items.get(i);
                boolean current = i == selected;
                boolean running = w.id().equals(active);
                row.styled(current ? ACCENT : PLAIN, current ? " ▌" : "  ");
                row.styled(OK, running ? "● " : "  ");
                row.styled(current ? SELECTED : MUTED, String.format(" %-11s ", w.id()));
                row.styled(current ? SELECTED : running ? OK : PLAIN, " " + w.title() + " ");
            }
            line(screen, width, row);
        }

        line(screen, width, new AttributedStringBuilder()
                .styled(MUTED, rule.substring(0, width - 12))
                .styled(MUTED, String.format(" %4d/%-4d ", selected + 1, items.size())));
        line(screen, width, new AttributedStringBuilder().styled(message.style(), " " + message.text()));

        var help = new AttributedStringBuilder();
        String[][] keys = {{"↑↓", "mover"}, {"Enter", "aplicar"}, {"P", "preview"}, {"S", "parar"}, {"Q", "sair"}};
        for (String[] k : keys) {
            help.styled(ACCENT, " " + k[0]).styled(MUTED, " " + k[1] + "  ");
        }
        screen.append(cut(help, width).toAnsi()).append("\033[K\033[J");

        terminal.writer().print(screen);
        terminal.flush();
    }

    /** Redesenha por cima, linha a linha, para a tela não piscar. */
    private static void line(StringBuilder screen, int width, AttributedStringBuilder text) {
        screen.append(cut(text, width).toAnsi()).append("\033[K\r\n");
    }

    /** Corta pela largura real, contando caracteres japoneses e chineses como duas colunas. */
    private static AttributedString cut(AttributedStringBuilder text, int width) {
        AttributedString s = text.toAttributedString();
        return s.columnLength() <= width ? s : s.columnSubSequence(0, width);
    }
}
