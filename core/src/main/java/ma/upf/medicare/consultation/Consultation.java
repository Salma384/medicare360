package ma.upf.medicare.consultation;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import ma.upf.medicare.patient.Patient;

@Entity
public class Consultation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Version
    long version;
    @ManyToOne(optional = false)
    Patient patient;
    String loginMedecin;
    LocalDateTime date;
    @Column(nullable = false, length = 500)
    String motif;
    @Column(length = 4000)
    String examen;
    @Embedded
    Constantes constantes;
    String codeCim10;

    @PrePersist
    void avantInsertion() {
        date = LocalDateTime.now();
    }
}
