package org.acme.wallmanager;

import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.QuarkusApplication;
import io.quarkus.runtime.annotations.QuarkusMain;
import io.quarkus.picocli.runtime.annotations.TopCommand;
import jakarta.inject.Inject;
import org.acme.wallmanager.cli.WallCommand;
import picocli.CommandLine;

@QuarkusMain
public class Main implements QuarkusApplication {

    @Inject
    CommandLine.IFactory factory;

    @Inject
    @TopCommand
    WallCommand command;

    @Override
    public int run(String... args) {
        return new CommandLine(command, factory)
                .setExecutionExceptionHandler((e, cmd, result) -> {
                    cmd.getErr().println("Erro: " + e.getMessage());
                    return 1;
                })
                .execute(args);
    }

    public static void main(String... args) {
        Quarkus.run(Main.class, args);
    }
}
