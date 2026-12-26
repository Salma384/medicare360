package ma.upf.medicare.dashboard.spi;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;
import ma.upf.medicare.dashboard.model.DashboardPeriod;

/** Read only slot aggregates. A doctor is always constrained by the authenticated login. */
@ApplicationScoped
public class DefaultAgendaOccupancyProvider implements AgendaOccupancyProvider {

    @jakarta.persistence.PersistenceContext(unitName = "medicarePU")
    jakarta.persistence.EntityManager em;

    @Override
    public Optional<AgendaSlotStats> fetchOccupancyStats(DashboardPeriod period) {
        if (period.clinic() != null || period.service() != null) return Optional.empty();
        Object[] counts = em.createQuery("""
                select count(c), sum(case when c.reserve = true then 1 else 0 end)
                from Creneau c
                where c.debut >= :start and c.debut < :until
                and (:allDoctors = true or c.medecin.id = :doctor)
                and (:global = true or c.medecin.login = :owner)
                """, Object[].class)
                .setParameter("start", period.startDate().atStartOfDay())
                .setParameter("until", period.endDate().plusDays(1).atStartOfDay())
                .setParameter("allDoctors", period.doctor() == null)
                .setParameter("doctor", period.doctor())
                .setParameter("global", period.owner() == null)
                .setParameter("owner", period.owner())
                .getSingleResult();
        long total = ((Number) counts[0]).longValue();
        long booked = counts[1] == null ? 0 : ((Number) counts[1]).longValue();
        return Optional.of(new AgendaSlotStats(booked,total,0,0));
    }
}
