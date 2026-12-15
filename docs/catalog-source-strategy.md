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
3. **Undocumented/internal Xbox endpoints.** Keep these isolated as an experimental interoperability adapter only. They may change without notice and may require private client headers or tokens; public availability in reverse-engineered projects does not establish Microsoft support or permission. Do not describe them as an official Microsoft API.
4. **Legacy public Xbox XML metadata feed.** An older Xbox-hosted technical document describes a public productinfofeed.ashx XML feed, but it requires a known Xbox title ID for each lookup. It returns per-title metadata/assets; it does not provide a complete discoverable cloud-gaming list or a cloud-play eligibility field. The document is legacy and does not establish a current support/SLA or artwork reuse license. Therefore it may be useful for limited metadata enrichment only after current availability and terms are confirmed; it is not sufficient as Kadris Cloud's automatic catalog source. See [Xbox.com XML Feeds document](https://nxeassets.xbox.com/shaxam/0201/fe/7d/fe7df908-bca0-4879-931b-643f472fe69c.PDF).
5. **Curated local CSV.** Keep only for developer QA and test fixtures. Never require this on a TV and never treat imported claims as Microsoft-verified entitlements.

## Runtime behavior

- No first-run file picker and no user-managed CSV.
- Automatic refresh on app launch, when the cached catalog expires, and on an explicit in-app refresh action.
- Use bounded retries and backoff; do not block navigation while refreshing.
- Keep the last successful catalog available offline, clearly marked with its last-updated time.
- If the experimental source fails, show a clear source/error state and retain the last successful cached catalog. Do not fill the screen with invented sample games.
- Filter by title, genre, cloud availability, supported device and input type only when the source provides those fields.
- Account entitlement is a separate capability and remains Unknown unless an authorized API confirms it.

## Acceptance criteria

- A normal TV user never sees a document picker or CSV instructions.
- Fresh install requires no catalog setup by the user.
- Catalog updates happen without user file handling.
- Source, region, last-updated timestamp and stale/error states are visible.
- Tests cover fresh install, cache hit, successful refresh, offline fallback, expired cache, malformed response, and unknown availability.
- Experimental adapter is clearly labelled and can be disabled if the endpoint changes.
- Production/Play Store claims do not imply Microsoft partnership or official API support.

## Findings from Microsoft documentation (reviewed 2026-12-15)

- Microsoft documents the Collections publisherQuery service for partner services. Its current documentation explicitly says client apps and games cannot call it directly; querying Xbox Game Pass subscription status is a partner-service capability. Kadris Cloud must not call this endpoint directly from the Android TV app or represent it as a generally available consumer API. See [Microsoft publisherQuery documentation](https://learn.microsoft.com/en-us/xbox/gdk/docs/store/commerce/service-to-service/microsoft-store-apis/xstore-v9-query-for-products?view=gdk-2604).
- Microsoft describes its Store Collections and related commerce APIs as service-to-service workflows for trusted services, with partner authorization prerequisites. This is not a public game-catalog feed for arbitrary third-party apps. See [Microsoft service-to-service overview](https://learn.microsoft.com/en-us/gaming/gdk/docs/store/commerce/service-to-service/service-to-service-nav).
- The older public Xbox XML feed described above is metadata lookup by known title ID. It does not solve catalog discovery or cloud-play eligibility, and its old documentation is not enough to establish current production support or artwork rights.
- Community-maintained Xbox Cloud Gaming projects document endpoints such as catalog.gamepass.com/v3/products and catalog.gamepass.com/sigls/v2. These are reverse-engineered/documented by third parties, not a Microsoft-published stable third-party API contract. They remain excluded from the production adapter until Microsoft provides authorization and support terms. See [community technical notes](https://github.com/Geocld/XStreaming/blob/main/docs/2.Web.md).
- Microsoft GDK streaming documentation concerns game developers, private offerings, and Cloud Aware APIs; it is not evidence that a generic Android app can embed or proxy the protected Xbox Cloud Gaming stream. See [Microsoft game streaming overview](https://learn.microsoft.com/id-id/xbox/gdk/docs/features/common/game-streaming/game-streaming-overview?view=gdk-2510).

**Decision:** use the public cloud catalog experimentally, and keep personal entitlement separate until account authentication is validated.


## Deeper Xbox Cloud Gaming API findings (reviewed 2026-12-15)

### A. Public cloud catalog (no account token in the community-documented request)

- GET https://catalog.gamepass.com/sigls/v2?id=29a81209-df6f-41fd-a528-2ae6b91f719c&market=NL&language=nl-NL is documented by community research as the Xbox Cloud Gaming "All games" SIGL list. It returns a metadata object followed by product IDs. It is suitable for discovering the public cloud-catalog set for a market; it does not identify which games a particular user can play.
- POST https://catalog.gamepass.com/v3/products?market=NL&language=nl-NL&hydration=RemoteHighSapphire0 with a JSON Products array is documented as the metadata hydration request. It returns localized product titles and other catalog metadata. The calling-app-name and calling-app-version headers shown by community clients are implementation observations, not a published Microsoft developer contract.
- A current independent technical article measured the all-cloud-games SIGL list and used the same list ID in October 2026. Counts vary and must never be hardcoded.

### B. Account-specific cloud library (requires Xbox cloud session credentials)

- Community implementation documentation describes GET https://uks.core.gssv-play-prodxhome.xboxlive.com/v2/titles with Authorization: Bearer GS_TOKEN. The response contains each cloud title, its Store product ID, hasEntitlement, supported input types, and program/subscription fields. This is the key distinction needed for a personal "My cloud games" library: filter by the returned hasEntitlement field, not by the public SIGL list alone.
- The documented community auth chain is Microsoft account OAuth/device-code or browser sign-in, then Xbox user authentication, XSTS authorization for the gssv.xboxlive.com relying party, then a GSSV stream-token exchange to obtain a GS token. The xCloud /v2/titles endpoint is not a public anonymous catalog endpoint.
- These Xbox Live/XCloud token exchanges and GSSV endpoints are reverse-engineered/proprietary, not a documented third-party Microsoft API contract. They may change, be region/plan restricted, or reject an independently registered client. Do not embed another app's client secret or impersonate XBLink/Xbox. Register Kadris Cloud as its own public client where permitted; use an approved OAuth flow (PKCE/device authorization as appropriate), never ship a client secret, never collect a Microsoft password, and keep refresh/access tokens encrypted and local. If Microsoft does not authorize the client or endpoint, leave personal entitlement as Unknown and offer the official Xbox launch route.
- Microsoft publisherQuery is not a workaround: Microsoft explicitly limits it to partner services and says client apps/games cannot call it directly. It can expose Game Pass subscription status only for appropriately authorized publishers.

### C. Streaming is a separate engineering milestone

- A catalog entry and hasEntitlement=true do not themselves start a stream. Community protocol references describe additional GSSV session creation, session-state polling, WebRTC signalling/ICE exchange, controller input channels, and session termination. These are also undocumented/proprietary. The current Kadris Cloud implementation only discovers/hydrates catalog metadata; it does not yet authenticate an Xbox account, call /v2/titles, or establish a WebRTC stream.
- XBLink's Google Play listing confirms its developer offers a native Android app for Android TV/Google TV and cloud play without a home console, and says sign-in occurs on Microsoft's own page. Its public listing does not disclose its exact backend/API implementation, so it is evidence that a comparable product exists, not proof of API permissions or a supported integration.

### D. Practical implementation sequence

1. Keep the public SIGL + metadata hydration provider as an experimental public-catalog source; validate actual HTTP responses, NL locale coverage, artwork URLs, batch size, timeouts, and cache fallback on a device.
2. Add a separate XboxAccountAuth boundary using a Kadris-owned public-client registration and approved browser/device sign-in. Do not borrow first-party app credentials from open-source samples.
3. Add a separate XboxCloudLibraryProvider that calls /v2/titles only after a valid GSSV GS token exists; map hasEntitlement, supportedInputTypes, product ID, program and subscription fields without conflating them with public catalog availability.
4. Add account logout/token revocation and secure token storage before enabling persistent login.
5. Implement streaming session/WebRTC only after authentication and account-library calls work reliably and the legal/compatibility review is complete.
6. Run live tests in the Netherlands on supported Android TV hardware; CI unit tests cannot prove Microsoft's live endpoints or device streaming work.

**Decision:** the research has found a concrete two-layer route used by independent clients: an unauthenticated public cloud-catalog list plus metadata hydration, and a separate account-authenticated /v2/titles endpoint for personal entitlements. The first is now connected experimentally in Kadris Cloud. The second is technically described by community projects but remains an undocumented integration requiring careful account-auth testing. Neither should be advertised as an official Microsoft API. The next milestone is to validate the current public adapter's live response and then implement the account-auth boundary without copying another app's credentials.
