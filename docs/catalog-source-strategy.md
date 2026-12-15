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
4. **Legacy public Xbox XML metadata feed.** An older Xbox-hosted technical document describes a public productinfofeed.ashx XML feed, but it requires a known Xbox title ID for each lookup. It returns per-title metadata/assets; it does not provide a complete discoverable cloud-gaming list or a cloud-play eligibility field. The document is legacy and does not establish a current support/SLA or artwork reuse license. Therefore it may be useful for limited metadata enrichment only after current availability and terms are confirmed; it is not sufficient as Kadris Cloud's automatic catalog source. See [Xbox.com XML Feeds document](https://nxeassets.xbox.com/shaxam/0201/fe/7d/fe7df908-bca0-4879-931b-643f472fe69c.PDF).
5. **Curated local CSV.** Keep only for developer QA and test fixtures. Never require this on a TV and never treat imported claims as Microsoft-verified entitlements.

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

## Findings from Microsoft documentation (reviewed 2026-12-15)

- Microsoft documents the Collections publisherQuery service for partner services. Its current documentation explicitly says client apps and games cannot call it directly; querying Xbox Game Pass subscription status is a partner-service capability. Kadris Cloud must not call this endpoint directly from the Android TV app or represent it as a generally available consumer API. See [Microsoft publisherQuery documentation](https://learn.microsoft.com/en-us/xbox/gdk/docs/store/commerce/service-to-service/microsoft-store-apis/xstore-v9-query-for-products?view=gdk-2604).
- Microsoft describes its Store Collections and related commerce APIs as service-to-service workflows for trusted services, with partner authorization prerequisites. This is not a public game-catalog feed for arbitrary third-party apps. See [Microsoft service-to-service overview](https://learn.microsoft.com/en-us/gaming/gdk/docs/store/commerce/service-to-service/service-to-service-nav).
- The older public Xbox XML feed described above is metadata lookup by known title ID. It does not solve catalog discovery or cloud-play eligibility, and its old documentation is not enough to establish current production support or artwork rights.
- Community-maintained Xbox Cloud Gaming projects document endpoints such as catalog.gamepass.com/v3/products and catalog.gamepass.com/sigls/v2. These are reverse-engineered/documented by third parties, not a Microsoft-published stable third-party API contract. They remain excluded from the production adapter until Microsoft provides authorization and support terms. See [community technical notes](https://github.com/Geocld/XStreaming/blob/main/docs/2.Web.md).
- Microsoft GDK streaming documentation concerns game developers, private offerings, and Cloud Aware APIs; it is not evidence that a generic Android app can embed or proxy the protected Xbox Cloud Gaming stream. See [Microsoft game streaming overview](https://learn.microsoft.com/id-id/xbox/gdk/docs/features/common/game-streaming/game-streaming-overview?view=gdk-2510).

**Decision:** keep the production provider unconfigured. Continue building the catalog, cache, UI, and provider boundary, but do not enable an undocumented endpoint or falsely label the source as official. Revisit the adapter only when a documented public API, a written partner agreement, or another licensed feed is available.
