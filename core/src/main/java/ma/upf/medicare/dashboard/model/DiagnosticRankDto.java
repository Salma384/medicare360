package ma.upf.medicare.dashboard.model;

/**
 * Aggregated CIM-10 diagnostic frequency entry (strictly anonymized).
 */
public record DiagnosticRankDto(
        String cim10Code,
        String label,
        long count
) {
}
