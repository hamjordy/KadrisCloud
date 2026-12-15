package nl.kadris.cloud.catalog;

/** Availability is only positive when confirmed by a trusted, current source. */
public enum CloudAvailability {
    AVAILABLE,
    UNAVAILABLE,
    UNKNOWN
}
