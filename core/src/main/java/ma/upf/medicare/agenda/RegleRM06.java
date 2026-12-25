package ma.upf.medicare.agenda;

import java.time.LocalDateTime;
import java.util.List;

class RegleRM06 {
    static void verifierLimites(long rdvDuJour, long rdvFuturs) {
        if (rdvDuJour >= 25) {
            throw new AgendaException("Ce médecin a atteint 25 consultations ce jour");
        }
        if (rdvFuturs >= 3) {
            throw new AgendaException("Le patient a déjà 3 rendez-vous à venir");
        }
    }

    static boolean bloqueEnLigne(List<LocalDateTime> absences, LocalDateTime maintenant) {
        var recentes = absences.stream()
                .filter(a -> a.isAfter(maintenant.minusMonths(6)))
                .sorted()
                .toList();
        return recentes.size() > 2
                && recentes.get(recentes.size() - 1).plusDays(30).isAfter(maintenant);
    }
}