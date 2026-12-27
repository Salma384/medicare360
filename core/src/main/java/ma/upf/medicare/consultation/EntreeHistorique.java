package ma.upf.medicare.consultation;

import java.time.LocalDate;

/** Classe avec accesseurs : la JSP (EL 5.0) ne sait pas lire un record. */
public class EntreeHistorique {
    private final LocalDate date;
    private final String type;
    private final String description;
    private final Long ordonnanceId;

    EntreeHistorique(LocalDate date, String type, String description, Long ordonnanceId) {
        this.date = date;
        this.type = type;
        this.description = description;
        this.ordonnanceId = ordonnanceId;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public Long getOrdonnanceId() {
        return ordonnanceId;
    }
}
