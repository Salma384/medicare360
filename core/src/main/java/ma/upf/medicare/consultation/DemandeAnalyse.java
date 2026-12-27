package ma.upf.medicare.consultation;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
public class DemandeAnalyse {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional = false)
    Consultation consultation;
    @ElementCollection
    List<String> examens = new ArrayList<>();
    String statut = "DEMANDEE";
}
