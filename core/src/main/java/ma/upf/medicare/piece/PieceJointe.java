package ma.upf.medicare.piece;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class PieceJointe {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long patientId;
    String nomOriginal;
    String nomStocke;
    String typeMime;
    long taille;
    LocalDateTime ajouteeLe;

    @PrePersist
    void avantInsertion() {
        ajouteeLe = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getNomOriginal() {
        return nomOriginal;
    }

    public String getNomStocke() {
        return nomStocke;
    }

    public String getTypeMime() {
        return typeMime;
    }
}
