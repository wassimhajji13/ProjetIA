package CarNova.carnova.Controller;

import CarNova.carnova.Entity.Showroom;
import CarNova.carnova.Entity.User;
import CarNova.carnova.Entity.Vehicule;
import CarNova.carnova.Service.ShowroomService;
import CarNova.carnova.Repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/showrooms")

public class ShowroomController {

    @Autowired
    private ShowroomService showroomService;

    @Autowired
    private UserRepository userRepository;

    /**
     * Création d'un showroom avec ses voitures en une seule requête
     */
    @PostMapping
    public ResponseEntity<?> createShowroomWithCars(@RequestBody Showroom showroom,
                                                    Authentication authentication) {
        String email = authentication != null ? authentication.getName() : null;
        User user = (email != null) ? userRepository.findByEmail(email).orElse(null) : null;

        if (user == null) {
            return ResponseEntity.status(404).body("Utilisateur non trouvé");
        }

        // Associer l'utilisateur au showroom
        showroom.setUser(user);

        // Lier chaque voiture à ce showroom
        if (showroom.getVoitures() != null) {
            showroom.getVoitures().forEach(v -> v.setShowroom(showroom));
        }

        Showroom saved = showroomService.saveShowroom(showroom);
        return ResponseEntity.ok(saved);
    }

    /**
     * Récupérer les showrooms de l'utilisateur connecté
     */
    @GetMapping("/me")
    public ResponseEntity<?> getMyShowrooms(Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            return ResponseEntity.status(404).body("Utilisateur non trouvé");
        }

        List<Showroom> showrooms = showroomService.getShowroomsByUser(user);
        return ResponseEntity.ok(showrooms);
    }

    /**
     * Récupérer un showroom par son ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getShowroomById(@PathVariable Long id) {
        Optional<Showroom> showroom = showroomService.getShowroomById(id);
        return showroom.<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(404).body("Showroom non trouvé"));
    }

    /**
     * Supprimer un showroom par son ID
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteShowroom(@PathVariable Long id) {
        showroomService.deleteShowroom(id);
        return ResponseEntity.ok("Showroom supprimé");
    }



    @PutMapping("/{id}")
    public ResponseEntity<?> updateShowroom(@PathVariable Long id,
                                            @RequestBody Showroom updates,
                                            Authentication authentication) {
        String email = authentication != null ? authentication.getName() : null;
        User user = (email != null) ? userRepository.findByEmail(email).orElse(null) : null;
        if (user == null) {
            return ResponseEntity.status(404).body("Utilisateur non trouvé");
        }

        return showroomService.getShowroomById(id).map(existing -> {
            // Vérifier la propriété
            if (existing.getUser() == null || !existing.getUser().getId().equals(user.getId())) {
                return ResponseEntity.status(403).body("Non autorisé");
            }

            // nom / description
            if (updates.getNom() != null) existing.setNom(updates.getNom());
            if (updates.getDescription() != null) existing.setDescription(updates.getDescription());

            // images: si tu envoies un tableau, on remplace; si null => on ne touche pas
            if (updates.getImages() != null) {
                existing.setImages(updates.getImages());
            }

            // voitures: seulement si fourni (sinon on conserve telle quelle)
            if (updates.getVoitures() != null) {
                // Fusion simple: on supprime celles absentes et on maj/ajoute le reste
                Map<Long, Vehicule> currentById = new HashMap<>();
                if (existing.getVoitures() != null) {
                    for (Vehicule v : existing.getVoitures()) {
                        if (v.getId() != null) currentById.put(v.getId(), v);
                    }
                }

                List<Vehicule> merged = new ArrayList<>();
                for (Vehicule nv : updates.getVoitures()) {
                    if (nv.getId() != null && currentById.containsKey(nv.getId())) {
                        Vehicule ev = currentById.get(nv.getId());
                        ev.setMarque(nv.getMarque());
                        ev.setModele(nv.getModele());
                        ev.setAnnee(nv.getAnnee());
                        ev.setPrix(nv.getPrix());
                        ev.setCouleur(nv.getCouleur());
                        ev.setShowroom(existing);
                        merged.add(ev);
                    } else {
                        nv.setId(null); // création
                        nv.setShowroom(existing);
                        merged.add(nv);
                    }
                }
                // orphanRemoval = true => les voitures non présentes seront supprimées
                existing.getVoitures().clear();
                existing.getVoitures().addAll(merged);
            }

            Showroom saved = showroomService.saveShowroom(existing);
            return ResponseEntity.ok(saved);
        }).orElseGet(() -> ResponseEntity.status(404).body("Showroom non trouvé"));
    }
}
