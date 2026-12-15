package nl.kadris.cloud.catalog;

/** Persistence boundary for the most recent catalog snapshot. */
public interface CatalogSnapshotStore {
    CatalogSnapshot read();
    void write(CatalogSnapshot snapshot);
}
