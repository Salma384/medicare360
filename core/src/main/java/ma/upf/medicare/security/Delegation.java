package ma.upf.medicare.security;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Delegation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long patientId;
    String loginDelegue;
    Instant expireLe;
}
