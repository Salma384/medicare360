package ma.upf.medicare.agenda;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class RM01Test {
    private final LocalDateTime maintenant = LocalDateTime.of(2027, 1, 10, 9, 0);

    @Test
    void libereSeulementLesNonConfirmesAMoinsDe24h() {
        RendezVous r = new RendezVous();
        r.creneau = new Creneau();
        r.creneau.debut = maintenant.plusHours(23);
        assertTrue(RegleRM01.aLiberer(r, maintenant));

        r.confirme = true;
        assertFalse(RegleRM01.aLiberer(r, maintenant));

        r.confirme = false;
        r.creneau.debut = maintenant.plusHours(25);
        assertFalse(RegleRM01.aLiberer(r, maintenant));
    }

    @Test
    void annulationJusquaDeuxHeuresAvant() {
        assertTrue(ListeAttenteService.annulable(maintenant.plusHours(2), maintenant));
        assertFalse(ListeAttenteService.annulable(maintenant.plusMinutes(119), maintenant));
    }
}
