package CarNova.carnova.dto;


import CarNova.carnova.Entity.TypeAnnonce;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Getter
@Setter
public class CreateAnnonceRequest {
    private String titre;
    private String description;
    private TypeAnnonce typeAnnonce;
    private String imageUrl;
}