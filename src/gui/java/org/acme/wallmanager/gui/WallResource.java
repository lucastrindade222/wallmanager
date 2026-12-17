package org.acme.wallmanager.gui;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.acme.wallmanager.model.WallpaperItem;
import org.acme.wallmanager.service.WallpaperService;

import java.nio.file.Files;
import java.util.List;

@Path("/api")
public class WallResource {

    public record Card(String id, String title) {}
    public record State(boolean running, String lastId) {}

    @Inject
    WallpaperService service;

    @Inject
    BrowserLauncher launcher;

    @GET @Path("/wallpapers")
    public List<Card> list() throws Exception {
        return service.list().stream().map(w -> new Card(w.id(), w.title())).toList();
    }

    @GET @Path("/status")
    public State status() throws Exception {
        return new State(service.isRunning(), service.lastId().orElse(""));
    }

    @GET @Path("/wallpapers/{id}/thumb")
    public Response thumb(@PathParam("id") String id) throws Exception {
        var folder = item(id).folderPath();
        for (String ext : new String[]{"jpg", "png", "gif"}) {
            var file = folder.resolve("preview." + ext);
            if (Files.isRegularFile(file)) {
                return Response.ok(file.toFile(), "image/" + ext.replace("jpg", "jpeg")).build();
            }
        }
        return Response.status(404).build();
    }

    // O cabeçalho exigido impede que outros sites abertos no navegador acionem a API
    @POST @Path("/{action}")
    @Produces(MediaType.TEXT_PLAIN)
    public Response act(@PathParam("action") String action, @QueryParam("id") String id,
                        @HeaderParam("X-Wallmanager") String token) throws Exception {
        if (token == null) return Response.status(403).build();
        switch (action) {
            case "apply" -> service.apply(item(id));
            case "preview" -> service.preview(item(id));
            case "stop" -> service.stop();
            case "background" -> {
                if (!service.isRunning()) return Response.status(409).build();
                boolean tray = service.showTray();
                launcher.closeSoon();
                return Response.ok(tray ? "Indo para a bandeja…" : "Fechando. O wallpaper continua.").build();
            }
            default -> throw new NotFoundException();
        }
        return Response.ok("ok").build();
    }

    private WallpaperItem item(String id) throws Exception {
        return service.find(id).orElseThrow(NotFoundException::new);
    }
}
