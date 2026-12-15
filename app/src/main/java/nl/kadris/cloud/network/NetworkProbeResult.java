package nl.kadris.cloud.network;

/** Result of an HTTPS reachability check; latency is not a streaming bandwidth measurement. */
public final class NetworkProbeResult {
    private final boolean reachable;
    private final int httpStatus;
    private final long elapsedMillis;
    private final String detail;

    private NetworkProbeResult(boolean reachable, int httpStatus, long elapsedMillis, String detail) {
        this.reachable = reachable;
        this.httpStatus = httpStatus;
        this.elapsedMillis = Math.max(0L, elapsedMillis);
        this.detail = detail == null ? "" : detail;
    }

    public static NetworkProbeResult success(int httpStatus, long elapsedMillis) {
        return new NetworkProbeResult(httpStatus >= 200 && httpStatus < 500,
            httpStatus, elapsedMillis, "HTTPS-server heeft gereageerd.");
    }

    public static NetworkProbeResult failure(long elapsedMillis, String detail) {
        return new NetworkProbeResult(false, -1, elapsedMillis, detail);
    }

    public boolean isReachable() { return reachable; }
    public int getHttpStatus() { return httpStatus; }
    public long getElapsedMillis() { return elapsedMillis; }
    public String getDetail() { return detail; }

    public String getStatusLabel() {
        if (!reachable) return "Xbox-webendpoint niet bereikbaar";
        if (elapsedMillis < 150) return "Snelle HTTPS-respons";
        if (elapsedMillis < 400) return "Normale HTTPS-respons";
        return "Trage HTTPS-respons";
    }
}
