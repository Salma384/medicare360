package ma.upf.medicare.dashboard.spi;

import java.util.Optional;
import ma.upf.medicare.dashboard.model.DashboardPeriod;

/**
 * Integration contract with E1 (Agenda / RendezVous / Creneau) for occupancy calculation.
 */
public interface AgendaOccupancyProvider {

    record AgendaSlotStats(
            long bookedSlots,
            long availableSlots,
            long cancelledSlots,
            long unavailableSlots
    ) {
    }

    Optional<AgendaSlotStats> fetchOccupancyStats(DashboardPeriod period);
}
