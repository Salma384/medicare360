package ma.upf.medicare.agenda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import jakarta.ejb.SessionContext;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import ma.upf.medicare.patient.Patient;
import ma.upf.medicare.personnel.Medecin;
import ma.upf.medicare.personnel.Personnel;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** RM-07 sur une vraie base PostgreSQL : deux réservations simultanées du même créneau. */
@Testcontainers(disabledWithoutDocker = true)
class RM07IntegrationTest {
    @Container
    static final PostgreSQLContainer<?> BASE = new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void uneSeuleReservationReussit() throws Exception {
        try (SessionFactory usine = usine()) {
            Creneau creneau = new Creneau();
            Patient premier = patient("A1");
            Patient second = patient("B2");
            usine.inTransaction(session -> {
                Medecin medecin = new Medecin();
                ecrire(medecin, Personnel.class, "nom", "Alami");
                session.persist(medecin);
                creneau.medecin = medecin;
                creneau.debut = LocalDateTime.now().plusDays(3);
                creneau.duree = 30;
                session.persist(creneau);
                session.persist(premier);
                session.persist(second);
            });

            CyclicBarrier depart = new CyclicBarrier(2);
            var fils = Executors.newFixedThreadPool(2);
            List<Callable<String>> demandes = new ArrayList<>();
            for (Patient p : List.of(premier, second)) {
                demandes.add(() -> reserver(usine, depart, creneau.id, p.getId()));
            }
            List<String> resultats = new ArrayList<>();
            for (Future<String> f : fils.invokeAll(demandes, 30, TimeUnit.SECONDS)) {
                resultats.add(f.get());
            }
            fils.shutdown();

            resultats.sort(null);
            assertEquals(List.of("Ce créneau vient d'être réservé", "OK"), resultats);
            Long total = usine.fromSession(s -> s.createSelectionQuery(
                    "SELECT COUNT(r) FROM RendezVous r", Long.class).getSingleResult());
            assertEquals(Long.valueOf(1), total);
        }
    }

    private static String reserver(SessionFactory usine, CyclicBarrier depart, Long creneauId,
            Long patientId) throws Exception {
        try (EntityManager em = usine.createEntityManager()) {
            ReservationService service = new ReservationService();
            service.em = em;
            service.ctx = mock(SessionContext.class);
            service.creneauId = creneauId;
            depart.await(10, TimeUnit.SECONDS);
            em.getTransaction().begin();
            try {
                service.confirmer(patientId);
                em.getTransaction().commit();
                return "OK";
            } catch (AgendaException e) {
                em.getTransaction().rollback();
                return e.getMessage();
            }
        }
    }

    private static SessionFactory usine() {
        Configuration config = new Configuration()
                .setProperty("jakarta.persistence.jdbc.url", BASE.getJdbcUrl())
                .setProperty("jakarta.persistence.jdbc.user", BASE.getUsername())
                .setProperty("jakarta.persistence.jdbc.password", BASE.getPassword())
                .setProperty("jakarta.persistence.validation.mode", "none")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop");
        for (Class<?> entite : List.of(Personnel.class, Medecin.class, Patient.class,
                Creneau.class, RendezVous.class)) {
            config.addAnnotatedClass(entite);
        }
        return config.buildSessionFactory();
    }

    private static Patient patient(String cin) {
        Patient p = new Patient();
        ecrire(p, Patient.class, "cin", cin);
        ecrire(p, Patient.class, "nom", "Test");
        ecrire(p, Patient.class, "prenom", "Test");
        return p;
    }

    private static void ecrire(Object cible, Class<?> type, String champ, Object valeur) {
        try {
            var f = type.getDeclaredField(champ);
            f.setAccessible(true);
            f.set(cible, valeur);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
