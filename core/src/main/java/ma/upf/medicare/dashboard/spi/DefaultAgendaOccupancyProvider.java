package ma.upf.medicare.dashboard.spi;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;
import ma.upf.medicare.dashboard.model.DashboardPeriod;

/**
 * Default CDI fallback used until E1 provides Agenda/RendezVous entities.
 */
@ApplicationScoped
public class DefaultAgendaOccupancyProvider implements AgendaOccupancyProvider {

    @Override
    public Optional<AgendaSlotStats> fetchOccupancyStats(DashboardPeriod period) {
        return Optional.empty();
    }
}
