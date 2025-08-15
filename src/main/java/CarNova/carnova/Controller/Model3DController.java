package CarNova.carnova.Controller;

import CarNova.carnova.Entity.Annonce;
import CarNova.carnova.Repository.AnnonceRepository;
import CarNova.carnova.Service.Model3DService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.Map;

@CrossOrigin(origins = "http://localhost:4200")
@RestController
@RequestMapping("/api/models")
public class Model3DController {

    private final Model3DService model3DService;
    private final AnnonceRepository annonceRepository;

    public Model3DController(Model3DService model3DService, AnnonceRepository annonceRepository) {
        this.model3DService = model3DService;
        this.annonceRepository = annonceRepository;
    }

    // Option 1: upload d'un GLB prêt (simple, pour tester)
    @PostMapping("/upload")
    @PreAuthorize("isAuthenticated()") // ou commente si tu as permis POST publiquement en SecurityConfig
    public ResponseEntity<?> uploadModelGlb(
            @RequestParam("glb") MultipartFile glb,
            @RequestParam(value = "annonceId", required = false) Long annonceId) {

        try {
            String url = model3DService.saveGlb(glb);

            if (annonceId != null) {
                Annonce a = annonceRepository.findById(annonceId).orElse(null);
                if (a != null) {
                    a.setModel3dUrl(url);
                    annonceRepository.save(a);
                }
            }
            return ResponseEntity.ok(Map.of("model3dUrl", url));
        } catch (UnsupportedOperationException ex) {
            return ResponseEntity.status(501).body(Map.of("error", ex.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", "Erreur upload du modèle"));
        }
    }

    // Option 2 (stub): reconstruction IA à partir de photos (non implémentée ici)
    @PostMapping("/reconstruct")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> reconstructFromPhotos(
            @RequestParam("photos") MultipartFile[] photos,
            @RequestParam(value = "annonceId", required = false) Long annonceId) {

        try {
            String url = model3DService.reconstructFromPhotos(photos);
            if (annonceId != null) {
                Annonce a = annonceRepository.findById(annonceId).orElse(null);
                if (a != null) {
                    a.setModel3dUrl(url);
                    annonceRepository.save(a);
                }
            }
            return ResponseEntity.ok(Map.of("model3dUrl", url));
        } catch (UnsupportedOperationException e) {
            return ResponseEntity.status(501).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Erreur reconstruction modèle 3D"));
        }
    }

    // Servir les fichiers .glb
    @GetMapping(value = "/{filename:.+}", produces = "model/gltf-binary")
    public ResponseEntity<Resource> serveModel(@PathVariable String filename) {
        try {
            Path file = model3DService.resolve(filename);
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("model/gltf-binary"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }
}