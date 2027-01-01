package ma.upf.medicare.notification.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Document(collection = "notifications")
public class Notification {
    @Id
    private String id;

    @Indexed(unique = true)
    private String eventId;

    @Indexed
    private String destinataireId;

    private String type;
    private String titre;
    private String message;
    private String canal;
    private boolean lue = false;
    private Instant dateCreation = Instant.now();
    private Instant dateLecture;
    private Instant emailSentAt;

    public Instant getEmailSentAt() { return emailSentAt; }
    public void marquerEmailEnvoye() { emailSentAt = Instant.now(); }

    protected Notification() {}

    public Notification(String eventId, String destinataireId, String type, String titre, String message, String canal) {
        this.eventId = eventId;
        this.destinataireId = destinataireId;
        this.type = type;
        this.titre = titre;
        this.message = message;
        this.canal = canal;
    }

    public String getId() { return id; }
    public String getEventId() { return eventId; }
    public String getDestinataireId() { return destinataireId; }
    public String getType() { return type; }
    public String getTitre() { return titre; }
    public String getMessage() { return message; }
    public String getCanal() { return canal; }
    public boolean isLue() { return lue; }
    public Instant getDateCreation() { return dateCreation; }
    public Instant getDateLecture() { return dateLecture; }

    public void marquerLue() {
        this.lue = true;
        this.dateLecture = Instant.now();
    }
}
