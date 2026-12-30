package ma.upf.medicare.pharmacy.entity;

import jakarta.persistence.*;
import ma.upf.medicare.pharmacy.enums.StatutOutbox;
import java.time.Instant;

@Entity @Table(name="outbox_events",indexes={@Index(name="idx_outbox_statut_created",columnList="statut,date_creation"),@Index(name="idx_outbox_correlation",columnList="correlation_id")})
public class OutboxEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="event_id",nullable=false,unique=true,length=120) private String eventId;
 @Column(name="event_type",nullable=false,length=120) private String eventType;
 @Column(name="destination",nullable=false,length=200) private String destination;
 @Column(name="payload_json",nullable=false,columnDefinition="text") private String payloadJson;
 @Column(name="correlation_id",length=120) private String correlationId;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private StatutOutbox statut=StatutOutbox.EN_ATTENTE;
 @Column(name="date_creation",nullable=false,updatable=false) private Instant dateCreation=Instant.now();
 @Column(name="date_publication") private Instant datePublication;
 @Column(name="tentatives",nullable=false) private int tentatives;
 @Column(name="derniere_erreur",length=1000) private String derniereErreur;
 protected OutboxEvent() {}
 public OutboxEvent(String eventId,String type,String destination,String payload,String correlationId){if(eventId==null||eventId.isBlank()||type==null||type.isBlank()||destination==null||destination.isBlank()||payload==null)throw new IllegalArgumentException("Événement Outbox invalide");this.eventId=eventId;eventType=type;this.destination=destination;payloadJson=payload;this.correlationId=correlationId;}
 public void marquerEnCours(){if(statut!=StatutOutbox.EN_ATTENTE&&statut!=StatutOutbox.ECHEC)throw new IllegalStateException("Événement non publiable");statut=StatutOutbox.EN_COURS;tentatives++;}
 public void marquerPublie(Instant date){statut=StatutOutbox.PUBLIE;datePublication=date;derniereErreur=null;}
 public void marquerEchec(String erreur){statut=StatutOutbox.ECHEC;derniereErreur=erreur;}
 public Long getId(){return id;} public String getEventId(){return eventId;} public String getEventType(){return eventType;} public String getDestination(){return destination;} public String getPayloadJson(){return payloadJson;} public String getCorrelationId(){return correlationId;} public StatutOutbox getStatut(){return statut;} public Instant getDateCreation(){return dateCreation;} public Instant getDatePublication(){return datePublication;} public int getTentatives(){return tentatives;} public String getDerniereErreur(){return derniereErreur;}
}
