package CarNova.carnova.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.file.*;
import java.util.Set;
import java.util.UUID;

@Service
public class Model3DService {

    private static final Logger log = LoggerFactory.getLogger(Model3DService.class);

    // Extensions autorisées (on cible .glb)
    private static final Set<String> ALLOWED_EXT = Set.of(".glb");

    private final Path modelsDir;

    public Model3DService() {
        this.modelsDir = Paths.get(System.getProperty("user.dir"), "models");
        try {
            Files.createDirectories(modelsDir);
            log.info("[3D] Dossier models: {}", modelsDir.toAbsolutePath());
        } catch (Exception e) {
            throw new RuntimeException("Impossible de créer le répertoire models", e);
        }
    }

    // Sauvegarde un .glb uploadé et retourne l’URL publique
    public String saveGlb(MultipartFile glb) {
        try {
            if (glb == null || glb.isEmpty()) {
                throw new IllegalArgumentException("Aucun fichier modèle fourni");
            }

            String original = glb.getOriginalFilename();
            String ext = getExtensionSafe(original);
            if (!ALLOWED_EXT.contains(ext)) {
                throw new IllegalArgumentException("Extension non supportée: " + ext + " (attendu: .glb)");
            }

            String filename = System.currentTimeMillis() + "_" + UUID.randomUUID() + ".glb";
            Path dest = safeResolve(filename);

            try (InputStream in = glb.getInputStream()) {
                Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
            }

            log.info("[3D] GLB sauvegardé: {}", dest.toAbsolutePath());
            return getPublicUrl(filename);
        } catch (Exception e) {
            throw new RuntimeException("Erreur sauvegarde GLB", e);
        }
    }

    // Stub de reconstruction: à remplacer par un appel Luma / Nerfstudio / etc.
    public String reconstructFromPhotos(MultipartFile[] photos) {
        throw new UnsupportedOperationException("Reconstruction IA non implémentée (utilise saveGlb avec un GLB pour tester).");
    }

    // Résout un nom de fichier en chemin absolu sécurisé (empêche la traversal)
    public Path resolve(String filename) {
        return safeResolve(filename);
    }

    // Helpers

    private Path safeResolve(String filename) {
        String safeName = sanitizeFilename(filename);
        Path resolved = modelsDir.resolve(safeName).normalize();
        if (!resolved.startsWith(modelsDir)) {
            throw new SecurityException("Chemin non autorisé: " + filename);
        }
        return resolved;
    }

    private String sanitizeFilename(String filename) {
        if (filename == null) return "";
        // Récupère uniquement le nom de fichier (supprime tout chemin)
        String onlyName = Paths.get(filename).getFileName().toString();
        // Interdit les séparateurs restants par sécurité
        return onlyName.replace("/", "").replace("\\", "");
    }

    private String getExtensionSafe(String name) {
        if (name == null) return "";
        String n = name.toLowerCase();
        int idx = n.lastIndexOf('.');
        return (idx >= 0) ? n.substring(idx) : "";
    }

    private String getPublicUrl(String filename) {
        return "/api/models/" + filename;
    }

    // Optionnel: utilitaires pour debug/maintenance

    public boolean exists(String filename) {
        try {
            return Files.exists(safeResolve(filename));
        } catch (Exception e) {
            return false;
        }
    }

    public Path getModelsDir() {
        return modelsDir;
    }
}