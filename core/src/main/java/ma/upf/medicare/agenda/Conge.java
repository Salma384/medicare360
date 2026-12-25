package ma.upf.medicare.agenda;

import jakarta.persistence.*;
import java.time.LocalDate;
import ma.upf.medicare.personnel.Medecin;

@Entity
public class Conge {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional = false)
    Medecin medecin;
    LocalDate dateDebut;
    LocalDate dateFin;
}