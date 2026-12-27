package ma.upf.medicare.consultation;

import jakarta.persistence.*;
import java.time.LocalDate;
import ma.upf.medicare.patient.Patient;

@Entity
public class Hospitalisation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional = false)
    Patient patient;
    LocalDate dateEntree;
    LocalDate dateSortie;
    String motif;
}
