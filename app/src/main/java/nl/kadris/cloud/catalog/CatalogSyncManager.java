package nl.kadris.cloud.catalog;

/**
 * Coordinates refresh and stale-cache fallback. A platform store and an approved
 * provider are injected; scheduling and persistence remain platform responsibilities.
 */
public final class CatalogSyncManager {
    private final CatalogProvider provider;
    private final CatalogSnapshotStore store;
    private final long ttlMillis;

    public CatalogSyncManager(CatalogProvider provider, CatalogSnapshotStore store,
                              long ttlMillis) {
        if (store == null) throw new IllegalArgumentException("store must not be null");
        if (ttlMillis <= 0) throw new IllegalArgumentException("ttlMillis must be positive");
        this.provider = provider;
        this.store = store;
        this.ttlMillis = ttlMillis;
    }

    /** Returns fresh data, or the last cached snapshot marked STALE on source failure. */
    public CatalogSnapshot refresh(long nowEpochMillis) {
        CatalogSnapshot fresh = CatalogRepository.load(provider, nowEpochMillis);
        if (fresh.getState() == CatalogSnapshot.State.READY
                || fresh.getState() == CatalogSnapshot.State.EMPTY) {
            store.write(fresh);
            return fresh;
        }
        CatalogSnapshot cached = store.read();
        return cached == null ? fresh : asStale(cached);
    }

    /** Reads the cache and marks expired data STALE without discarding its games. */
    public CatalogSnapshot current(long nowEpochMillis) {
        CatalogSnapshot cached = store.read();
        if (cached == null) {
            return new CatalogSnapshot(CatalogSnapshot.State.SOURCE_UNAVAILABLE,
                "No cached catalog", Math.max(0L, nowEpochMillis),
                java.util.Collections.emptyList());
        }
        if (isExpired(cached, nowEpochMillis)) return asStale(cached);
        return cached;
    }

    private boolean isExpired(CatalogSnapshot snapshot, long nowEpochMillis) {
        if (nowEpochMillis < snapshot.getFetchedAtEpochMillis()) return true;
        return nowEpochMillis - snapshot.getFetchedAtEpochMillis() >= ttlMillis;
    }

    private CatalogSnapshot asStale(CatalogSnapshot cached) {
        return new CatalogSnapshot(CatalogSnapshot.State.STALE, cached.getSourceName(),
            cached.getFetchedAtEpochMillis(), cached.getGames());
    }
}
