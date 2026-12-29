package ma.upf.medicare.dashboard.service;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.ConcurrencyManagement;
import jakarta.ejb.ConcurrencyManagementType;
import jakarta.ejb.EJB;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import ma.upf.medicare.dashboard.model.ConsultationsIndicatorDto;
import ma.upf.medicare.dashboard.model.DashboardPeriod;
import ma.upf.medicare.dashboard.model.DashboardSnapshotDto;
import ma.upf.medicare.dashboard.model.DiagnosticsTopIndicatorDto;
import ma.upf.medicare.dashboard.model.OccupancyIndicatorDto;
import ma.upf.medicare.dashboard.model.RevenueIndicatorDto;
import ma.upf.medicare.dashboard.model.StockOutIndicatorDto;

/**
 * Thread-safe @Singleton @Startup EJB caching aggregated dashboard snapshots
 * with a configurable TTL and per-request role-based indicator filtering.
 */
@Singleton
@Startup
@ConcurrencyManagement(ConcurrencyManagementType.BEAN)
public class DashboardCacheService {

    public static final long DEFAULT_TTL_SECONDS = 300L;
    public static final int MAX_CACHE_ENTRIES = 50;
    public static final Duration DEFAULT_MIN_REFRESH_COOLDOWN = Duration.ofSeconds(15);
    private static final String TTL_PROPERTY = "medicare.dashboard.cache.ttl.seconds";

    private final ConcurrentHashMap<DashboardPeriod, CacheEntry> cache = new ConcurrentHashMap<>();
    private final ReentrantLock[] locks = java.util.stream.Stream.generate(ReentrantLock::new)
            .limit(32).toArray(ReentrantLock[]::new);

    @EJB
    private DashboardCalculatorService calculatorService;

    private Clock clock = Clock.systemUTC();
    private Duration ttl = Duration.ofSeconds(resolveConfiguredTtlSeconds());
    private Duration minRefreshCooldown = DEFAULT_MIN_REFRESH_COOLDOWN;

    public DashboardCacheService() {
    }

    public DashboardCacheService(
            DashboardCalculatorService calculatorService,
            Clock clock,
            Duration ttl) {
        this(calculatorService, clock, ttl, DEFAULT_MIN_REFRESH_COOLDOWN);
    }

    public DashboardCacheService(
            DashboardCalculatorService calculatorService,
            Clock clock,
            Duration ttl,
            Duration minRefreshCooldown) {
        this.calculatorService = calculatorService;
        this.clock = clock;
        this.ttl = ttl;
        this.minRefreshCooldown = minRefreshCooldown;
    }

    @PostConstruct
    void warmUpDefaultPeriod() {
        if (calculatorService != null) {
            DashboardPeriod defaultPeriod = DashboardPeriod.last30Days(LocalDate.now(clock));
            getRawSnapshot(defaultPeriod, false);
        }
    }

    /**
     * Returns a role-filtered dashboard snapshot for the requested period.
     * Restricted indicators are stripped before returning to the caller.
     */
    public DashboardSnapshotDto getDashboard(
            DashboardPeriod period,
            boolean forceRefresh,
            Set<String> userRoles) {
        DashboardSnapshotDto raw = getRawSnapshot(period, forceRefresh);
        return filterForRoles(raw, userRoles);
    }

    public void invalidateAll() {
        cache.clear();
    }

    public Duration getTtl() {
        return ttl;
    }

    private DashboardSnapshotDto getRawSnapshot(DashboardPeriod period, boolean forceRefresh) {
        Instant now = clock.instant();
        CacheEntry existing = cache.get(period);
        if (existing != null && !shouldRecompute(existing, forceRefresh, now)) {
            return existing.snapshot();
        }

        ReentrantLock lock = locks[Math.floorMod(period.hashCode(), locks.length)];
        lock.lock();
        try {
            Instant lockedNow = clock.instant();
            CacheEntry lockedExisting = cache.get(period);
            if (lockedExisting != null && !shouldRecompute(lockedExisting, forceRefresh, lockedNow)) {
                return lockedExisting.snapshot();
            }
            evictIfNeeded(lockedNow);
            DashboardSnapshotDto computed = calculatorService.computeDashboard(period);
            cache.put(period, new CacheEntry(computed, lockedNow, lockedNow.plus(ttl)));
            return computed;
        } finally {
            lock.unlock();
        }
    }

    private boolean shouldRecompute(CacheEntry entry, boolean forceRefresh, Instant now) {
        if (!entry.expiresAt().isAfter(now)) {
            return true;
        }
        if (forceRefresh) {
            return !entry.computedAt().plus(minRefreshCooldown).isAfter(now);
        }
        return false;
    }

    private void evictIfNeeded(Instant now) {
        if (cache.size() < MAX_CACHE_ENTRIES) {
            return;
        }
        cache.entrySet().removeIf(e -> !e.getValue().expiresAt().isAfter(now));
        while (cache.size() >= MAX_CACHE_ENTRIES) {
            DashboardPeriod oldestKey = cache.entrySet().stream()
                    .min((a, b) -> a.getValue().computedAt().compareTo(b.getValue().computedAt()))
                    .map(java.util.Map.Entry::getKey)
                    .orElse(null);
            if (oldestKey == null) {
                break;
            }
            cache.remove(oldestKey);
        }
    }

    static DashboardSnapshotDto filterForRoles(DashboardSnapshotDto raw, Set<String> roles) {
        boolean isAdmin = roles != null && roles.contains("ADMIN");
        boolean isMedecin = roles != null && roles.contains("MEDECIN");
        boolean isComptable = roles != null && roles.contains("COMPTABLE");
        boolean isPharmacien = roles != null && roles.contains("PHARMACIEN");

        OccupancyIndicatorDto occupancy = (isAdmin || isMedecin)
                ? raw.occupancy()
                : OccupancyIndicatorDto.restricted();
        ConsultationsIndicatorDto consultations = (isAdmin || isMedecin)
                ? raw.consultations()
                : ConsultationsIndicatorDto.restricted();
        RevenueIndicatorDto revenue = (isAdmin || isComptable)
                ? raw.revenue()
                : RevenueIndicatorDto.restricted();
        DiagnosticsTopIndicatorDto diagnostics = (isAdmin || isMedecin)
                ? raw.topDiagnostics()
                : DiagnosticsTopIndicatorDto.restricted();
        StockOutIndicatorDto stockOuts = (isAdmin || isPharmacien)
                ? raw.stockOuts()
                : StockOutIndicatorDto.restricted();

        return new DashboardSnapshotDto(
                raw.period(),
                raw.generatedAt(),
                occupancy,
                consultations,
                revenue,
                diagnostics,
                stockOuts
        );
    }

    private static long resolveConfiguredTtlSeconds() {
        String raw = System.getProperty(TTL_PROPERTY);
        if (raw == null || raw.isBlank()) {
            raw = System.getenv("DASHBOARD_CACHE_TTL_SECONDS");
        }
        if (raw != null && !raw.isBlank()) {
            try {
                long parsed = Long.parseLong(raw.trim());
                if (parsed > 0) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
                // Fallback to default
            }
        }
        return DEFAULT_TTL_SECONDS;
    }

    private record CacheEntry(DashboardSnapshotDto snapshot, Instant computedAt, Instant expiresAt) {
    }
}
