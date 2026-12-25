package ma.upf.medicare.audit;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "journal_audit")
public class JournalAudit {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String utilisateur;
    private String action;
    private String entite;
    private String entiteId;
    private Instant dateAction;
    private String adresseIp;

    protected JournalAudit() { }

    public JournalAudit(String utilisateur, String action, String entite,
                        String entiteId, String adresseIp) {
        this.utilisateur = utilisateur;
        this.action = action;
        this.entite = entite;
        this.entiteId = entiteId;
        this.adresseIp = adresseIp;
        this.dateAction = Instant.now();
    }

    public String getUtilisateur() { return utilisateur; }
    public String getAction() { return action; }
    public String getEntite() { return entite; }
    public String getEntiteId() { return entiteId; }
    public String getAdresseIp() { return adresseIp; }
    public Instant getDateAction() { return dateAction; }
}
