# Kadris Cloud — automatic cloud-game catalog strategy

## Product requirement

The TV experience must not ask the user to select, upload, or maintain a CSV file. CSV is a development/import fixture only and is not an end-user setup flow. On first launch and on subsequent launches, Kadris Cloud should refresh its catalog automatically in the background, cache the last successful response, and display freshness and source status.

## Data contract

Every catalog record must carry:
- stable product/game identifier and localized title;
- artwork URL plus usage/attribution requirements;
- supported territory and platform/device context;
- cloud-play availability as Available / Unavailable / Unknown;
- evidence source, last-checked time, and expiry;
- official launch destination where permitted.

A generic Xbox Store listing or a game being present in a broad Xbox catalog is not proof that it is currently cloud playable. A Game Pass listing is not proof that the user's account owns or can access it. Unknown must remain Unknown.

## Source assessment

1. **Preferred: Microsoft-published, documented feed or licensed partner feed.** Obtain written permission/terms and documented refresh, territory, and cloud-play fields before shipping an adapter.
2. **Official Xbox public gallery/site.** It is useful for user-facing reference and manual validation, but no stable public third-party catalog API contract has been confirmed for this app. Do not silently scrape website markup as if it were a supported API.
3. **Undocumented/internal Xbox endpoints.** Do not ship these as a production integration. They may change without notice and may require private client headers or tokens; public availability in reverse-engineered projects does not establish Microsoft support or permission.
4. **Curated local CSV.** Keep only for developer QA and test fixtures. Never require this on a TV and never treat imported claims as Microsoft-verified entitlements.

## Runtime behavior

- No first-run file picker and no user-managed CSV.
- Automatic refresh on app launch, when the cached catalog expires, and on an explicit in-app refresh action.
- Use bounded retries and backoff; do not block navigation while refreshing.
- Keep the last successful catalog available offline, clearly marked with its last-updated time.
- If no approved source is configured, show a clear "Catalogusbron nog niet beschikbaar" state. Do not fill the screen with invented sample games.
- Filter by title, genre, cloud availability, supported device and input type only when the source provides those fields.
- Account entitlement is a separate capability and remains Unknown unless an authorized API confirms it.

## Acceptance criteria

- A normal TV user never sees a document picker or CSV instructions.
- Fresh install requires no catalog setup by the user.
- Catalog updates happen without user file handling.
- Source, region, last-updated timestamp and stale/error states are visible.
- Tests cover fresh install, cache hit, successful refresh, offline fallback, expired cache, malformed response, and unknown availability.
- Production adapter is enabled only after source terms and stability are reviewed.
