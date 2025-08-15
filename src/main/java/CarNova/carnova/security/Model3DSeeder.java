package CarNova.carnova.security;

import CarNova.carnova.Service.Model3DService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;

@Component
public class Model3DSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(Model3DSeeder.class);

    private final Model3DService service;

    public Model3DSeeder(Model3DService service) {
        this.service = service;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Path dest = service.resolve("car.glb");
        if (Files.exists(dest)) {
            log.info("[3D] car.glb déjà présent: {}", dest.toAbsolutePath());
            return;
        }

        Files.createDirectories(dest.getParent());

        String url = "https://raw.githubusercontent.com/KhronosGroup/glTF-Sample-Models/master/2.0/ToyCar/glTF-Binary/ToyCar.glb";
        log.info("[3D] Téléchargement du modèle de démo: {}", url);

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).GET().build();
        HttpResponse<byte[]> res = client.send(req, HttpResponse.BodyHandlers.ofByteArray());

        if (res.statusCode() == 200) {
            Files.write(dest, res.body(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            log.info("[3D] car.glb installé: {}", dest.toAbsolutePath());
        } else {
            log.warn("[3D] Échec téléchargement (status {}), place car.glb manuellement dans: {}", res.statusCode(), dest.getParent().toAbsolutePath());
        }
    }
}