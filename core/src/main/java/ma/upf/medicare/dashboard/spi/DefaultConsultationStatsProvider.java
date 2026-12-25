package ma.upf.medicare.dashboard.spi;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import ma.upf.medicare.dashboard.model.DashboardPeriod;
import ma.upf.medicare.dashboard.model.DiagnosticRankDto;

/**
 * Default CDI fallback used until E1 provides Consultation and CIM-10 entities.
 */
@ApplicationScoped
public class DefaultConsultationStatsProvider implements ConsultationStatsProvider {

    @Override
    public Optional<Map<String, Long>> countConsultationsByStatus(DashboardPeriod period) {
        return Optional.empty();
    }

    @Override
    public Optional<List<DiagnosticRankDto>> findTop10Diagnostics(DashboardPeriod period) {
        return Optional.empty();
    }
}
