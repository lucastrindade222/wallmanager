package org.acme.wallmanager.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.acme.wallmanager.model.ProjectJson;
import org.acme.wallmanager.model.WallpaperItem;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@ApplicationScoped
public class WallpaperService {

    private final Path home = Path.of(System.getProperty("user.home"));
    private final Path workshop = home.resolve(".local/share/Steam/steamapps/workshop/content/431960");
    private final Path stateFile = home.resolve(".config/wallmanager/last-wallpaper.txt");
    private final Path trayScript = home.resolve(".local/bin/wall-tray");

    @Inject
    ObjectMapper mapper;

    public List<WallpaperItem> list() throws IOException {
        if (!Files.isDirectory(workshop)) {
            throw new IOException("Pasta do Workshop não encontrada: " + workshop);
        }
        try (var dirs = Files.list(workshop)) {
            return dirs.filter(Files::isDirectory)
                    .map(this::read)
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparing(WallpaperItem::title, String.CASE_INSENSITIVE_ORDER)
                            .thenComparing(WallpaperItem::id))
                    .toList();
        }
    }

    /** Devolve null se a pasta não for um wallpaper de vídeo válido. */
    private WallpaperItem read(Path dir) {
        Path json = dir.resolve("project.json");
        if (!Files.isRegularFile(json)) return null;
        try {
            ProjectJson p = mapper.readValue(json.toFile(), ProjectJson.class);
            if (p.type() == null || !p.type().equalsIgnoreCase("video") || p.file() == null) return null;
            Path video = dir.resolve(p.file()).normalize();
            // não aceita caminhos que saiam da pasta do item
            if (!video.startsWith(dir) || !Files.isRegularFile(video)) return null;
            String id = dir.getFileName().toString();
            // remove caracteres de controle para o título não quebrar o terminal
            String title = p.title() == null ? "" : p.title().replaceAll("\\p{Cntrl}", " ").strip();
            return new WallpaperItem(id, title.isEmpty() ? "(sem título)" : title, dir, video);
        } catch (IOException | RuntimeException e) {
            System.err.println("Aviso: ignorando " + dir.getFileName() + " (project.json inválido)");
            return null;
        }
    }

    public Optional<WallpaperItem> find(String id) throws IOException {
        return list().stream().filter(w -> w.id().equals(id)).findFirst();
    }

    public void preview(WallpaperItem item) throws IOException, InterruptedException {
        new ProcessBuilder("mpv", "--loop", "--no-audio", "--hwdec=auto", "--autofit=50%",
                "--title=Wallpaper Preview", item.videoFilePath().toString())
                .inheritIO().start().waitFor();
    }

    public void apply(WallpaperItem item) throws IOException, InterruptedException {
        stop();
        discard("mpvpaper", "-f", "-o", "no-audio loop hwdec=auto", "ALL", item.videoFilePath().toString());
        Thread.sleep(500);
        if (!isRunning()) {
            throw new IOException("O mpvpaper encerrou logo após iniciar. Rode-o à mão para ver o erro.");
        }
        Files.createDirectories(stateFile.getParent());
        Files.writeString(stateFile, item.id());
        showTray();
    }

    public WallpaperItem restore() throws IOException, InterruptedException {
        String id = lastId().orElseThrow(() -> new IOException("Nenhum wallpaper salvo ainda."));
        WallpaperItem item = find(id)
                .orElseThrow(() -> new IOException("O wallpaper salvo (" + id + ") não existe mais."));
        apply(item);
        return item;
    }

    /** Encerra o wallpaper. Devolve false se não havia nada rodando. */
    public boolean stop() throws IOException, InterruptedException {
        boolean killed = run("pkill", "-x", "mpvpaper") == 0;
        for (int i = 0; killed && i < 20 && isRunning(); i++) Thread.sleep(100);
        return killed;
    }

    public boolean isRunning() throws IOException, InterruptedException {
        return run("pgrep", "-x", "mpvpaper") == 0;
    }

    public Optional<String> lastId() throws IOException {
        if (!Files.isRegularFile(stateFile)) return Optional.empty();
        return Optional.of(Files.readString(stateFile).strip()).filter(s -> !s.isEmpty());
    }

    /** O ícone é opcional: se não estiver instalado, o wallpaper funciona igual. */
    public boolean showTray() {
        if (!Files.isExecutable(trayScript)) return false;
        try {
            discard("setsid", "-f", trayScript.toString());
            return true;
        } catch (IOException e) {
            System.err.println("Aviso: não foi possível abrir o ícone da bandeja.");
            return false;
        }
    }

    private static Process discard(String... command) throws IOException {
        return new ProcessBuilder(command)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
    }

    private static int run(String... command) throws IOException, InterruptedException {
        return discard(command).waitFor();
    }
}
