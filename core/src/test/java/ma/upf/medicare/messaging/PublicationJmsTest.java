package ma.upf.medicare.messaging;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import jakarta.jms.JMSContext;
import jakarta.jms.JMSProducer;
import jakarta.jms.Queue;
import jakarta.jms.TextMessage;
import jakarta.jms.Topic;
import java.time.LocalDateTime;
import java.util.List;
import ma.upf.medicare.agenda.EvenementRdv;
import ma.upf.medicare.consultation.AlertePharmacien;
import ma.upf.medicare.consultation.EvenementAnalyse;
import org.junit.jupiter.api.Test;

class PublicationJmsTest {
    @Test
    void envoieChaqueEvenementVersSaDestination() throws Exception {
        PublicationJms publication = new PublicationJms();
        publication.jms = mock(JMSContext.class);
        publication.demandesAnalyses = mock(Queue.class);
        publication.evenements = mock(Topic.class);
        TextMessage message = mock(TextMessage.class);
        JMSProducer producteur = mock(JMSProducer.class);
        when(publication.jms.createTextMessage(anyString())).thenReturn(message);
        when(publication.jms.createProducer()).thenReturn(producteur);

        publication.analyse(new EvenementAnalyse(1L, 2L, List.of("NFS")));
        publication.alerte(new AlertePharmacien(3L, List.of("A + B"), "Surveillance"));
        publication.rendezVous(new EvenementRdv("RAPPEL", 2L, LocalDateTime.of(2027, 1, 10, 9, 0)));

        verify(producteur).send(publication.demandesAnalyses, message);
        verify(producteur, times(2)).send(publication.evenements, message);
        verify(publication.jms).createTextMessage(
                "{\"demandeId\":1,\"patientId\":2,\"examens\":[\"NFS\"]}");
        verify(message).setStringProperty("type", "RDV_RAPPEL");
    }
}
