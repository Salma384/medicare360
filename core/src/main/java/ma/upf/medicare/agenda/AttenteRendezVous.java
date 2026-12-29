package ma.upf.medicare.agenda;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.personnel.Medecin;

@Entity
public class AttenteRendezVous {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Version
    long version;
    @ManyToOne(optional = false)
    Medecin medecin;
    @ManyToOne(optional = false)
    Patient patient;
    LocalDateTime inscritLe;
    @ManyToOne
    Creneau creneauPropose;
    LocalDateTime expireLe;

    @PrePersist
    void avantInsertion() {
        inscritLe = LocalDateTime.now();
    }
}
