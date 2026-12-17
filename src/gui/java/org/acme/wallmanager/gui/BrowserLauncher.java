package org.acme.wallmanager.gui;

import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.ShutdownEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.acme.wallmanager.cli.GuiLauncher;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Abre a interface em uma única janela do navegador, em modo aplicativo. */
@ApplicationScoped
public class BrowserLauncher implements GuiLauncher {

    private static final String URL = "http://127.0.0.1:47831/";
    private static final List<String> BROWSERS = List.of("chromium", "google-chrome-stable",
            "microsoft-edge-stable", "brave-browser", "brave");

    private volatile Process browser;

    @Override
    public void open() throws Exception {
        Path profile = Path.of(System.getProperty("user.home"), ".local/share/wallmanager/browser-profile");
        for (String exe : BROWSERS) {
            try {
                browser = new ProcessBuilder(exe,
                        "--app=" + URL,
                        "--user-data-dir=" + profile,
                        "--class=wallmanager",
                        "--window-size=1100,720",
                        "--no-first-run",
                        "--no-default-browser-check",
                        "--ozone-platform-hint=auto")
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start();
            } catch (IOException e) {
                continue; // não instalado, tenta o próximo
            }
            long start = System.currentTimeMillis();
            browser.waitFor();
            // saiu quase na hora: entregou a janela a outra instância, então mantém o servidor
            if (System.currentTimeMillis() - start < 3000) {
                System.err.println("O servidor continua rodando. Ctrl+C para encerrar.");
                Quarkus.waitForExit();
            }
            return;
        }
        System.err.println("Instale Chromium, Chrome, Edge ou Brave, ou acesse " + URL
                + " (Ctrl+C para encerrar).");
        Quarkus.waitForExit();
    }

    /** Fecha a janela e o Java; o mpvpaper continua rodando. */
    void closeSoon() {
        new Thread(() -> {
            try {
                Thread.sleep(800); // dá tempo de a resposta chegar à tela
            } catch (InterruptedException e) {
                return;
            }
            if (browser != null) browser.destroy();
            Quarkus.asyncExit();
        }).start();
    }

    void onStop(@Observes ShutdownEvent event) {
        Process p = browser;
        if (p != null && p.isAlive()) {
            p.destroy();
        }
    }
}
