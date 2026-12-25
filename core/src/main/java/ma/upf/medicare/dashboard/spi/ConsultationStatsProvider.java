package ma.upf.medicare.dashboard.spi;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import ma.upf.medicare.dashboard.model.DashboardPeriod;
import ma.upf.medicare.dashboard.model.DiagnosticRankDto;

/**
 * Integration contract with E1 (Consultation / CIM-10) for consultation counts and top diagnostics.
 */
public interface ConsultationStatsProvider {

    Optional<Map<String, Long>> countConsultationsByStatus(DashboardPeriod period);

    Optional<List<DiagnosticRankDto>> findTop10Diagnostics(DashboardPeriod period);
}
