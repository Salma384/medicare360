package ma.upf.medicare.agenda;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import ma.upf.medicare.personnel.Medecin;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"medecin_id", "debut"}))
public class Creneau {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Version
    long version;
    @ManyToOne(optional = false)
    @JoinColumn(name = "medecin_id")
    Medecin medecin;
    LocalDateTime debut;
    int duree;
    boolean reserve;
}