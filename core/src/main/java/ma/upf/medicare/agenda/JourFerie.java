package ma.upf.medicare.agenda;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class JourFerie {
    @Id
    LocalDate jour;
    String libelle;
}