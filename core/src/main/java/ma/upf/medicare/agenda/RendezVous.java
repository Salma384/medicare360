package ma.upf.medicare.agenda;

import jakarta.persistence.*;
import ma.upf.medicare.patient.Patient;

@Entity
public class RendezVous {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Version
    long version;
    @ManyToOne(optional = false)
    Patient patient;
    @ManyToOne(optional = false)
    @JoinColumn(name = "creneau_id")
    Creneau creneau;

    @Enumerated(EnumType.STRING)
    StatutRendezVous statut = StatutRendezVous.PREVU;
    boolean confirme;
    boolean rappelEnvoye;
}