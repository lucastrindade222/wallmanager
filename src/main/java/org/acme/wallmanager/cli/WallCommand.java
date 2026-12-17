package org.acme.wallmanager.cli;

import io.quarkus.picocli.runtime.annotations.TopCommand;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import org.acme.wallmanager.model.WallpaperItem;
import org.acme.wallmanager.service.WallpaperService;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;

@TopCommand
@Command(name = "wall", mixinStandardHelpOptions = true, version = "wall 1.0.0",
        description = "Gerenciador de wallpapers em vídeo. Sem opções, abre o menu.")
public class WallCommand implements Callable<Integer> {

    static class Action {
        @Option(names = "--list", description = "Lista os wallpapers de vídeo.")
        boolean list;
        @Option(names = "--apply", paramLabel = "<ID>", description = "Aplica o wallpaper.")
        String apply;
        @Option(names = "--restore", description = "Reaplica o último wallpaper.")
        boolean restore;
        @Option(names = "--stop", description = "Para o wallpaper em segundo plano.")
        boolean stop;
        @Option(names = "--status", description = "Mostra se há wallpaper rodando.")
        boolean status;
        @Option(names = "--gui", description = "Abre o modo gráfico.")
        boolean gui;
    }

    @ArgGroup(exclusive = true, multiplicity = "0..1")
    Action action;

    @Inject
    WallpaperService service;

    @Inject
    InteractiveMenu menu;

    @Inject
    Instance<GuiLauncher> gui;

    @Override
    public Integer call() throws Exception {
        if (action == null) {
            menu.open();
        } else if (action.list) {
            service.list().forEach(w -> System.out.println(w.id() + " - " + w.title()));
        } else if (action.apply != null) {
            WallpaperItem item = service.find(action.apply).orElse(null);
            if (item == null) {
                System.err.println("ID não encontrado: " + action.apply);
                return 1;
            }
            service.apply(item);
            System.out.println("Aplicado: " + item.title());
        } else if (action.restore) {
            System.out.println("Restaurado: " + service.restore().title());
        } else if (action.stop) {
            System.out.println(service.stop() ? "Wallpaper parado." : "Nada estava rodando.");
        } else if (action.status) {
            boolean running = service.isRunning();
            System.out.println(running
                    ? "Rodando (último ID: " + service.lastId().orElse("desconhecido") + ")"
                    : "Parado");
            return running ? 0 : 3;
        } else if (action.gui) {
            return openGui();
        }
        return 0;
    }

    private int openGui() throws Exception {
        if (gui.isResolvable()) {
            gui.get().open();
            return 0;
        }
        // binário nativo: chama o app gráfico instalado à parte
        Path launcher = Path.of(System.getProperty("user.home"), ".local/bin/wall-gui");
        if (!Files.isExecutable(launcher)) {
            System.err.println("Modo gráfico não instalado. Rode ./install.sh --gui");
            return 1;
        }
        new ProcessBuilder("setsid", "-f", launcher.toString())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
        return 0;
    }
}
