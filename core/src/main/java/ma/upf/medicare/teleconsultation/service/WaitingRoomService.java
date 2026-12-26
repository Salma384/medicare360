package ma.upf.medicare.teleconsultation.service;

import jakarta.ejb.ConcurrencyManagement;
import jakarta.ejb.ConcurrencyManagementType;
import jakarta.ejb.Singleton;
import jakarta.inject.Inject;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import ma.upf.medicare.teleconsultation.model.EntreeFileAttente;
import ma.upf.medicare.teleconsultation.model.PositionAttenteDto;
import ma.upf.medicare.teleconsultation.model.StatutTeleconsultation;
import ma.upf.medicare.teleconsultation.model.TeleconsultationAutorisationDto;
import ma.upf.medicare.teleconsultation.model.WaitingRoomException;
import ma.upf.medicare.teleconsultation.model.WaitingRoomException.ErrorCode;
import ma.upf.medicare.teleconsultation.spi.TeleconsultationAppointmentProvider;

/**
 * Thread-safe singleton EJB managing per-doctor virtual waiting room queues (F-28).
 * Uses bean-managed concurrency with per-doctor locks so operations on different
 * doctors never contend with each other.
 */
@Singleton
@ConcurrencyManagement(ConcurrencyManagementType.BEAN)
public class WaitingRoomService {

    public static final long DEFAULT_AVERAGE_DURATION_MINUTES = 15L;
    private static final String DURATION_PROPERTY = "medicare.teleconsultation.avg.minutes";

    private static final Comparator<EntreeFileAttente> DETERMINISTIC_ORDER = Comparator
            .comparing(EntreeFileAttente::heurePrevue, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(EntreeFileAttente::heureArrivee)
            .thenComparingLong(EntreeFileAttente::numeroOrdre);

    @Inject
    private TeleconsultationAppointmentProvider appointmentProvider;
    private final Clock clock;
    private final long averageDurationMinutes;
    private final AtomicLong sequenceGenerator = new AtomicLong(0L);
    private final Map<String, DoctorQueue> queuesByDoctor = new ConcurrentHashMap<>();
    private final Map<String, String> doctorByAppointment = new ConcurrentHashMap<>();

    public WaitingRoomService() {
        this.clock = Clock.systemUTC();
        this.averageDurationMinutes = resolveConfiguredDuration();
    }

    public WaitingRoomService(TeleconsultationAppointmentProvider appointmentProvider) {
        this(appointmentProvider, Clock.systemUTC(), resolveConfiguredDuration());
    }

    public WaitingRoomService(
            TeleconsultationAppointmentProvider appointmentProvider,
            Clock clock,
            long averageDurationMinutes) {
        if (appointmentProvider == null) {
            throw new IllegalArgumentException("appointmentProvider must not be null");
        }
        if (clock == null) {
            throw new IllegalArgumentException("clock must not be null");
        }
        if (averageDurationMinutes <= 0) {
            throw new IllegalArgumentException("averageDurationMinutes must be positive");
        }
        this.appointmentProvider = appointmentProvider;
        this.clock = clock;
        this.averageDurationMinutes = averageDurationMinutes;
    }

    /**
     * Allows an authenticated patient to join the virtual waiting room for an authorized teleconsultation.
     */
    public PositionAttenteDto rejoindreFile(String patientId, String rendezVousId) {
        requireNonBlank(patientId, ErrorCode.NON_AUTORISE, "Patient non authentifié");
        requireNonBlank(rendezVousId, ErrorCode.RENDEZ_VOUS_INTROUVABLE, "Identifiant de rendez-vous manquant");

        TeleconsultationAutorisationDto auth = appointmentProvider
                .findAuthorizedAppointment(rendezVousId, patientId)
                .orElseThrow(() -> new WaitingRoomException(
                        ErrorCode.RENDEZ_VOUS_INTROUVABLE,
                        "Téléconsultation introuvable ou non autorisée"));

        if (!patientId.equals(auth.patientId()) || !auth.teleconsultation()) {
            throw new WaitingRoomException(ErrorCode.NON_AUTORISE, "Accès refusé à cette téléconsultation");
        }
        if (auth.annule()) {
            throw new WaitingRoomException(ErrorCode.STATUT_INVALIDE, "Cette téléconsultation est annulée");
        }

        DoctorQueue queue = queuesByDoctor.computeIfAbsent(auth.medecinId(), id -> new DoctorQueue());
        synchronized (queue) {
            EntreeFileAttente existing = queue.entries.get(rendezVousId);
            if (existing != null && !existing.statut().isTerminal()) {
                throw new WaitingRoomException(
                        ErrorCode.DEJA_DANS_FILE,
                        "Vous êtes déjà inscrit dans la file d'attente pour cette téléconsultation");
            }

            boolean patientAlreadyActiveWithDoctor = queue.entries.values().stream()
                    .anyMatch(e -> patientId.equals(e.patientId()) && !e.statut().isTerminal());
            if (patientAlreadyActiveWithDoctor) {
                throw new WaitingRoomException(
                        ErrorCode.DEJA_DANS_FILE,
                        "Vous avez déjà une téléconsultation active dans la file de ce médecin");
            }

            Instant now = clock.instant();
            long order = sequenceGenerator.incrementAndGet();
            EntreeFileAttente created = new EntreeFileAttente(
                    auth.rendezVousId(),
                    patientId,
                    auth.medecinId(),
                    auth.medecinNom(),
                    auth.specialite(),
                    auth.heurePrevue(),
                    now,
                    order,
                    StatutTeleconsultation.EN_ATTENTE
            );
            queue.entries.put(rendezVousId, created);
            doctorByAppointment.put(rendezVousId, auth.medecinId());
            return buildSnapshot(queue, created, now);
        }
    }

    /**
     * Returns the connected patient's current position and estimated waiting time.
     */
    public PositionAttenteDto consulterPosition(String patientId, String rendezVousId) {
        requireNonBlank(patientId, ErrorCode.NON_AUTORISE, "Patient non authentifié");
        requireNonBlank(rendezVousId, ErrorCode.RENDEZ_VOUS_INTROUVABLE, "Identifiant de rendez-vous manquant");

        DoctorQueue queue = findQueueForAppointment(rendezVousId);
        synchronized (queue) {
            EntreeFileAttente entry = getOwnedEntry(queue, rendezVousId, patientId);
            return buildSnapshot(queue, entry, clock.instant());
        }
    }

    /**
     * Removes the patient from the waiting room queue and triggers immediate position recalculation.
     */
    public PositionAttenteDto quitterFile(String patientId, String rendezVousId) {
        return cancelByPatient(patientId, rendezVousId);
    }

    /**
     * Cancels the patient's waiting room participation.
     */
    public PositionAttenteDto annulerTeleconsultation(String patientId, String rendezVousId) {
        return cancelByPatient(patientId, rendezVousId);
    }

    private PositionAttenteDto cancelByPatient(String patientId, String rendezVousId) {
        requireNonBlank(patientId, ErrorCode.NON_AUTORISE, "Patient non authentifié");
        requireNonBlank(rendezVousId, ErrorCode.RENDEZ_VOUS_INTROUVABLE, "Identifiant de rendez-vous manquant");

        DoctorQueue queue = findQueueForAppointment(rendezVousId);
        synchronized (queue) {
            EntreeFileAttente entry = getOwnedEntry(queue, rendezVousId, patientId);
            if (entry.statut() == StatutTeleconsultation.EN_COURS || entry.statut().isTerminal()) {
                throw new WaitingRoomException(
                        ErrorCode.STATUT_INVALIDE,
                        "Impossible de quitter la file dans le statut actuel : " + entry.statut());
            }
            EntreeFileAttente updated = entry.withStatut(StatutTeleconsultation.ANNULEE);
            queue.entries.put(rendezVousId, updated);
            return buildSnapshot(queue, updated, clock.instant());
        }
    }

    /**
     * Marks that the physician is ready to receive the patient.
     */
    public PositionAttenteDto marquerMedecinPret(String medecinId, String rendezVousId) {
        return transitionByDoctor(medecinId, rendezVousId, StatutTeleconsultation.MEDECIN_PRET);
    }

    /**
     * Starts the teleconsultation for the patient.
     */
    public PositionAttenteDto demarrerConsultation(String medecinId, String rendezVousId) {
        return transitionByDoctor(medecinId, rendezVousId, StatutTeleconsultation.EN_COURS);
    }

    /**
     * Completes an ongoing teleconsultation.
     */
    public PositionAttenteDto terminerConsultation(String medecinId, String rendezVousId) {
        return transitionByDoctor(medecinId, rendezVousId, StatutTeleconsultation.TERMINEE);
    }

    /**
     * Cancels a teleconsultation from the physician side.
     */
    public PositionAttenteDto annulerParMedecin(String medecinId, String rendezVousId) {
        return transitionByDoctor(medecinId, rendezVousId, StatutTeleconsultation.ANNULEE);
    }

    public long getAverageDurationMinutes() {
        return averageDurationMinutes;
    }

    /**
     * Looks up a waiting room entry only if the authenticated participant (PATIENT or MEDECIN)
     * belongs to that teleconsultation. Returns empty when not found or unauthorized.
     */
    public Optional<EntreeFileAttente> findEntryForParticipant(
            String rendezVousId,
            String userId,
            String role) {
        if (rendezVousId == null || rendezVousId.isBlank()
                || userId == null || userId.isBlank()
                || role == null) {
            return Optional.empty();
        }
        String medecinId = doctorByAppointment.get(rendezVousId.trim());
        if (medecinId == null) {
            return Optional.empty();
        }
        DoctorQueue queue = queuesByDoctor.get(medecinId);
        if (queue == null) {
            return Optional.empty();
        }
        synchronized (queue) {
            EntreeFileAttente entry = queue.entries.get(rendezVousId.trim());
            if (entry == null) {
                return Optional.empty();
            }
            boolean isAuthorized = ("PATIENT".equals(role) && userId.equals(entry.patientId()))
                    || ("MEDECIN".equals(role) && userId.equals(entry.medecinId()));
            return isAuthorized ? Optional.of(entry) : Optional.empty();
        }
    }

    private PositionAttenteDto transitionByDoctor(
            String medecinId,
            String rendezVousId,
            StatutTeleconsultation target) {
        requireNonBlank(medecinId, ErrorCode.NON_AUTORISE, "Médecin non authentifié");
        requireNonBlank(rendezVousId, ErrorCode.RENDEZ_VOUS_INTROUVABLE, "Identifiant de rendez-vous manquant");

        DoctorQueue queue = findQueueForAppointment(rendezVousId);
        synchronized (queue) {
            EntreeFileAttente entry = queue.entries.get(rendezVousId);
            if (entry == null) {
                throw new WaitingRoomException(ErrorCode.ABSENT_DE_FILE, "Rendez-vous absent de la file d'attente");
            }
            if (!medecinId.equals(entry.medecinId())) {
                throw new WaitingRoomException(ErrorCode.NON_AUTORISE, "Ce rendez-vous appartient à un autre médecin");
            }
            validateTransition(entry.statut(), target);
            if (target == StatutTeleconsultation.EN_COURS) {
                boolean alreadyInProgress = queue.entries.values().stream()
                        .anyMatch(e -> e.statut() == StatutTeleconsultation.EN_COURS
                                && !e.rendezVousId().equals(rendezVousId));
                if (alreadyInProgress) {
                    throw new WaitingRoomException(
                            ErrorCode.STATUT_INVALIDE,
                            "Une téléconsultation est déjà en cours pour ce médecin");
                }
            }
            EntreeFileAttente updated = entry.withStatut(target);
            queue.entries.put(rendezVousId, updated);
            return buildSnapshot(queue, updated, clock.instant());
        }
    }

    private static void validateTransition(StatutTeleconsultation current, StatutTeleconsultation target) {
        if (current.isTerminal()) {
            throw new WaitingRoomException(ErrorCode.STATUT_INVALIDE, "Transition interdite depuis un état terminal");
        }
        boolean valid = switch (target) {
            case MEDECIN_PRET -> current == StatutTeleconsultation.EN_ATTENTE;
            case EN_COURS -> current == StatutTeleconsultation.EN_ATTENTE
                    || current == StatutTeleconsultation.MEDECIN_PRET;
            case TERMINEE -> current == StatutTeleconsultation.EN_COURS;
            case ANNULEE -> true;
            case EN_ATTENTE -> false;
        };
        if (!valid) {
            throw new WaitingRoomException(
                    ErrorCode.STATUT_INVALIDE,
                    "Transition de statut invalide : " + current + " -> " + target);
        }
    }

    private DoctorQueue findQueueForAppointment(String rendezVousId) {
        String medecinId = doctorByAppointment.get(rendezVousId);
        if (medecinId == null) {
            throw new WaitingRoomException(ErrorCode.ABSENT_DE_FILE, "Aucune entrée active pour ce rendez-vous");
        }
        DoctorQueue queue = queuesByDoctor.get(medecinId);
        if (queue == null) {
            throw new WaitingRoomException(ErrorCode.ABSENT_DE_FILE, "File d'attente introuvable");
        }
        return queue;
    }

    private static EntreeFileAttente getOwnedEntry(DoctorQueue queue, String rendezVousId, String patientId) {
        EntreeFileAttente entry = queue.entries.get(rendezVousId);
        if (entry == null) {
            throw new WaitingRoomException(ErrorCode.ABSENT_DE_FILE, "Vous n'êtes pas dans cette file d'attente");
        }
        if (!patientId.equals(entry.patientId())) {
            throw new WaitingRoomException(ErrorCode.NON_AUTORISE, "Accès interdit au dossier d'un autre patient");
        }
        return entry;
    }

    private PositionAttenteDto buildSnapshot(DoctorQueue queue, EntreeFileAttente target, Instant now) {
        List<EntreeFileAttente> activeOrdered = queue.entries.values().stream()
                .filter(e -> e.statut().isActiveInQueue())
                .sorted(DETERMINISTIC_ORDER)
                .toList();

        boolean consultationEnCours = queue.entries.values().stream()
                .anyMatch(e -> e.statut() == StatutTeleconsultation.EN_COURS);

        int tailleFile = activeOrdered.size();
        int position = 0;
        int patientsDevant = 0;

        if (target.statut().isActiveInQueue()) {
            for (int i = 0; i < activeOrdered.size(); i++) {
                if (activeOrdered.get(i).rendezVousId().equals(target.rendezVousId())) {
                    position = i + 1;
                    patientsDevant = i;
                    break;
                }
            }
        }

        long tempsAttenteEstime = 0L;
        if (target.statut() == StatutTeleconsultation.EN_ATTENTE) {
            long consultationsAvant = patientsDevant + (consultationEnCours ? 1L : 0L);
            tempsAttenteEstime = consultationsAvant * averageDurationMinutes;
        }

        return new PositionAttenteDto(
                target.rendezVousId(),
                target.medecinId(),
                target.medecinNom(),
                target.specialite(),
                target.statut(),
                position,
                patientsDevant,
                tailleFile,
                tempsAttenteEstime,
                target.heureArrivee(),
                now
        );
    }

    private static void requireNonBlank(String value, ErrorCode code, String message) {
        if (value == null || value.isBlank()) {
            throw new WaitingRoomException(code, message);
        }
    }

    private static long resolveConfiguredDuration() {
        String configured = System.getProperty(DURATION_PROPERTY);
        if (configured == null || configured.isBlank()) {
            configured = System.getenv("MEDICARE_AVG_CONSULTATION_MINUTES");
        }
        if (configured != null && !configured.isBlank()) {
            try {
                long parsed = Long.parseLong(configured.trim());
                if (parsed > 0) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
                // Fallback to default
            }
        }
        return DEFAULT_AVERAGE_DURATION_MINUTES;
    }

    private static final class DoctorQueue {
        private final Map<String, EntreeFileAttente> entries = new ArrayListMap();
    }

    private static final class ArrayListMap extends ConcurrentHashMap<String, EntreeFileAttente> {
    }
}
