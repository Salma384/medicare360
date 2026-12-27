package ma.upf.medicare.consultation;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Ordonnance {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional = false)
    Consultation consultation;
    @ElementCollection
    List<LigneOrdonnance> lignes = new ArrayList<>();
    @Column(length = 1000)
    String justificationForcage;
}
