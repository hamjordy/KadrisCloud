# Deep feasibility research: Xbox Cloud Gaming integration

Research date: 2026-12-15

## Executive conclusion

A technically credible route exists for building an Android TV client that can display the Xbox cloud catalogue, sign a user in, retrieve a per-account cloud library, and negotiate a WebRTC stream. Independent projects demonstrate the full technical shape:

- XStreaming documents an end-to-end authentication, catalogue, entitlement-list, session, WebRTC signalling, ICE and input path.
- XBLink's current Google Play listing advertises native Android, Android TV and cloud play without a home console.
- An independent Android TV Java project describes native WebRTC playback and hardware decoding.

However, these are not equivalent to a supported public Microsoft developer API. The key Xbox identity/token exchange and GSSV streaming endpoints are reverse-engineered/proprietary. The Microsoft GDK documentation available to ordinary game developers is not a general third-party client SDK for launching arbitrary retail xCloud titles. Therefore Kadris Cloud can be engineered experimentally, but production reliability, permission to use these endpoints, app registration approval, account compatibility and policy compliance are not proven by a green build.

## 1. Public catalogue: strongest low-risk component

XStreaming documents the following public catalogue calls:

- SIGL collection: `GET https://catalog.gamepass.com/sigls/v2?id=<SIGL_ID>&market=NL&language=nl-NL`
- Product hydration: `POST https://catalog.gamepass.com/v3/products?market=NL&language=nl-NL&hydration=RemoteHighSapphire0`
- Hydration body: JSON object with `Products` containing product IDs, sent in bounded batches.

The SIGL response includes a descriptor record and product ID records. The app must skip the descriptor and deduplicate product IDs. Product hydration supplies localized metadata and artwork fields. These endpoints are publicly described by an independent open-source client, not documented as a stable public Microsoft developer contract. Treat them as experimental, add timeouts, retries/backoff, schema-tolerant parsing, cache, source timestamps, and a remote kill switch. Do not scrape HTML.

Kadris already has an experimental NL SIGL + hydration provider and cache/snapshot model. Next catalogue work should add:
- artwork URI parsing and a stable image cache;
- multiple relevant SIGL collections (all cloud games, recently added, leaving soon where available);
- paging/batch handling and partial-response tolerance;
- source and checked-at metadata per title;
- clear separation between catalogue inclusion and this account's entitlement.

## 2. Account authentication: two different protocols must not be confused

Microsoft documents OAuth 2.0 Device Authorization Grant for input-constrained devices such as smart TVs. The user completes sign-in in a browser on a phone/computer, then the TV polls for tokens. This is a supported general Microsoft identity flow for public clients.

But a Microsoft identity token is not automatically an Xbox streaming credential. A second independent protocol reference (Stratix) documents the consumer device-code endpoint with an Xbox Live sign-in scope, followed by additional Xbox-specific token exchange. This supports that the device-code approach may be the first step, but does not make the remaining protocol a supported Microsoft API. XStreaming's documented Xbox flow is materially different:

1. Generate a P-256 proof-of-possession key pair.
2. Authenticate an Xbox device using the Xbox device-auth endpoint and a signed request.
3. Start Xbox Sisu authentication and open Microsoft's sign-in page using an Xbox application redirect URI.
4. Validate the returned state and exchange the authorization code using the Xbox app's registered identity.
5. Refresh the user token and obtain Sisu authorization tokens.
6. Exchange Sisu tokens with XSTS for the Xbox Live and GSSV relying parties.
7. Exchange the GSSV token for an xCloud streaming credential.

The XStreaming guide uses Xbox app identifiers and protocol details that are not a Kadris Cloud registration. Do not copy another app's client ID, redirect URI, private key, client secret, or impersonate XBLink/Xbox. Do not assume that requesting `xboxlive.signin` in the generic Entra device-code client yields the Sisu/XSTS/GSSV token chain. A live test with a Kadris-owned, permitted public-client registration is required before claiming Xbox account linking works.

Current Kadris status: the generic Microsoft device-code client and TV code UI are implemented and build-tested, but the Client ID is intentionally empty, so live sign-in has not been tested. SecureTokenStore now stores Microsoft access/refresh tokens encrypted with Android Keystore AES-GCM and persists token type, granted scope and expiry. The OAuth client supports refresh-token exchange and persists a rotated refresh token when Microsoft returns one. Kadris now also contains an experimental Xbox user-authentication + XSTS exchange using Microsoft's documented request format; the resulting Xbox user token and XSTS token are encrypted separately. The account UI distinguishes Microsoft identity from Xbox identity and explicitly says XSTS is not an xCloud streaming credential. This exchange has unit-tested response parsing but has not been live-tested with a Kadris-owned Client ID. Do not call the account fully connected for cloud gaming until a permitted xCloud streaming credential and a protected account-specific cloud API call succeed.

Latest experimental increment: Kadris can now make a second XSTS request for the GSSV relying party (`http://gssv.xboxlive.com/`) using the Xbox User Token, and stores the returned token separately under Android Keystore encryption. This relying-party value is documented only by independent reverse-engineering research, not by Microsoft's public third-party API contract. The UI labels this step experimental and explicitly does not call it a stream token, entitlement, or playable session. It is not live-tested because Kadris still has no configured own Microsoft Client ID. The next protocol step described by independent research is a GSSV `/v2/login/user` exchange to obtain a GS token; that endpoint and request are also undocumented/proprietary. Do not claim streaming works until an authorized, live account test proves the full flow and a real session can be negotiated.

## 3. Account-specific cloud library and entitlement

XStreaming documents an authenticated endpoint:

- `GET https://uks.core.gssv-play-prodxhome.xboxlive.com/v2/titles`
- Authorization uses an xCloud GS streaming token.
- Example fields include `details.productId`, `hasEntitlement`, `supportedInputTypes`, `programs`, `userPrograms`, `userSubscriptions`, and `isFreeInStore`.

This is particularly valuable because it describes a per-account cloud title response, not merely a public catalogue. If it works for a Kadris-authenticated account and is permitted, it can power the user's cloud library and distinguish available titles from catalogue-only entries. Preserve the raw evidence, timestamp, market and account identity; never infer Game Pass tier from a public SIGL list.

Microsoft's official GDK Collections `publisherQuery` can query product entitlements and Game Pass subscription status, but Microsoft explicitly says it supports partner services only and client apps/games cannot call it directly. It requires partner/service authorization and product configuration. It is not a shortcut for a consumer Android app.

Recommended entitlement states:
- `CONFIRMED_PLAYABLE`: a successful, current account-specific cloud title response explicitly grants access;
- `CATALOG_ONLY`: title is in public cloud catalogue but account response does not confirm it;
- `NOT_ENTITLED`: authoritative account-specific response explicitly denies entitlement;
- `UNKNOWN`: authentication, API, market, or response is unavailable/ambiguous.

## 4. Streaming: WebRTC, not a simple deep link

XStreaming's cloud stream guide describes a complete state machine:
1. Obtain GSSV/xCloud stream credential.
2. Request a cloud session for the selected title.
3. Poll session state until provisioned.
4. Fetch stream configuration.
5. Create a WebRTC SDP offer.
6. POST offer and poll for the exchange answer.
7. Set remote SDP.
8. Send local ICE candidates and poll remote ICE candidates.
9. Exchange data-channel/control/input messages.
10. Keep the session alive and send a proper stop/terminate request.

The stream is therefore not a normal HTTP video URL and cannot be embedded in a WebView as a simple page. Kadris needs a native WebRTC engine, video/audio rendering, controller input protocol, lifecycle/reconnect handling and performance diagnostics. This is a substantial separate subsystem.

An independent Android TV Java project describes a native WebRTC path, SurfaceView hardware decode, gamepad data channels and Leanback UI. Its repository declares an MIT license, so it may be a candidate for careful code-level evaluation (including attribution and dependency/security review), unlike XStreaming's AGPL-3.0 code. It is useful evidence of feasibility, not evidence that Microsoft guarantees the protocol or that every Android TV device works.

Do not copy source code from XStreaming into Kadris without complying with its AGPL-3.0 obligations. Treat its docs as protocol research. Independently implement only after licensing/policy review and protocol tests.

## 5. XBLink evidence

XBLink's Google Play listing currently advertises:
- native Android and Android TV / Google TV;
- cloud games without a home console;
- personal cloud library, search, favourites and recent games;
- Microsoft-hosted sign-in and local-only app data;
- controller/remote operation, network checks and stream-quality controls.

This confirms that a polished third-party Android TV product is commercially deployed. Its public listing does not disclose the exact auth implementation, client registration, endpoint contracts, or Microsoft authorization. We must not assume XBLink has a public API or permission that Kadris automatically inherits.

## 6. Official Microsoft boundaries

- Device authorization grant is documented for smart TVs and other input-constrained devices.
- Microsoft GDK streaming docs are principally for game developers and their own titles / private offerings.
- Microsoft documents cloud game execution on Azure Xbox servers, but this is not a public third-party retail stream-launch API.
- Microsoft Collections publisherQuery is partner-service-only, not callable directly from a client app.

Consequently, a supported route would require Microsoft partner approval or a documented public API/SDK that explicitly authorizes third-party retail cloud clients. Until that is obtained, the reverse-engineered route is a technical experiment, not a production guarantee.

## 7. Recommended Kadris implementation sequence

### Gate A — authentication proof
- Confirm Microsoft app registration type, supported account audience and redirect configuration.
- Determine whether Xbox consumer sign-in and Xbox-specific scopes are accepted for Kadris' own client ID.
- Kadris implements the documented Xbox user-authentication and XSTS request formats as an experimental identity exchange; live acceptance remains untested.
- Add the separate xCloud Sisu/device/title/GSSV authorization chain only if permitted and accepted for Kadris' own registration; never reuse another app's identity.
- Microsoft and Xbox identity tokens are stored encrypted separately; Microsoft expiry/scope and refresh-token rotation are tracked.
- Explicit sign-out clears all local token material (it does not remotely revoke tokens).

### Gate B — account cloud-library proof
- Obtain an authorized streaming credential without borrowing another app's identity.
- Call the account-specific titles endpoint.
- Parse title ID, product ID, entitlement, supported inputs and subscription metadata.
- Validate one known entitled title and one non-entitled title.
- Keep unknown distinct from unavailable.

### Gate C — playable stream proof
- Confirm session creation is accepted for an entitled title.
- Implement the full WebRTC signaling and ICE state machine.
- Implement controller input/data channel and audio/video lifecycle.
- Test on a real Android TV device with controller, not only emulator/CI.
- Test reconnect, pause/resume, session expiry, network loss and graceful termination.

### Gate D — product quality
- Image-rich catalogue, search, genre/platform/availability filters, favourites and continue-playing.
- Network preflight, stream bitrate/FPS/jitter/latency overlay.
- Device capability matrix by model, Android version, WebView/WebRTC codec support, GPU decoder and controller.
- Android TV first; phone UI separately; Smart TV support only after platform-specific builds and device tests.

## Sources

- Microsoft Learn: OAuth device code flow: https://learn.microsoft.com/en-us/entra/identity-platform/v2-oauth2-device-code
- Microsoft Learn: MSAL authentication flows: https://learn.microsoft.com/en-us/entra/identity-platform/msal-authentication-flows
- Microsoft Learn: publisherQuery partner-only restriction: https://learn.microsoft.com/en-us/xbox/gdk/docs/store/commerce/service-to-service/microsoft-store-apis/xstore-v9-query-for-products
- Microsoft Learn: querying user entitlements: https://learn.microsoft.com/en-us/gaming/gdk/docs/store/commerce/service-to-service/xstore-query-user-entitlements
- XStreaming open-source protocol documentation (AGPL-3.0 project): https://github.com/Geocld/XStreaming
- Stratix reverse-engineered xCloud protocol reference (explicitly labels APIs proprietary/undocumented): https://github.com/nafields/stratix/blob/main/Docs/XCLOUD_PROTOCOL.md
- XBLink Google Play listing: https://play.google.com/store/apps/details?id=com.xblink.app
- Independent Android TV native streaming research: https://github.com/Pgeniebox/xbox-cloud-Solution-Android-tv

## Current decision

Continue building Kadris' catalogue and app shell. Treat Xbox account authorization and native cloud streaming as gated experimental work until a Kadris-owned identity flow has been accepted and a real end-to-end stream has succeeded on the target TV. Never represent a green unit test or APK build as proof of a playable Xbox cloud session.

## Controllerinvoer en officiële Xbox-routes (onderzoek bijgewerkt 15 december 2026)

- De officiële Xbox Cloud Gaming-handleiding beschrijft het aansluiten van een compatibele controller via Bluetooth of USB en het starten via een ondersteunde app of browser. Op Android wordt cloudgaming via een ondersteunde browser op xbox.com/play aangeboden; de gepubliceerde Android-minimumversie is Android 12. Zie https://news.xbox.com/en-us/2025/12/19/getting-started-with-xbox-cloud-gaming/.
- Xbox bevestigde op 4 november 2026 een preview waarbij een telefoon als controller kan dienen op ondersteunde Smart TV-ervaringen. Dit werkt via een browser op de telefoon en moet in de Preview Features-instellingen van de ondersteunde TV-ervaring worden ingeschakeld. Dit is geen algemene third-party controller-API voor Kadris Cloud en mag niet worden nagebootst of als eigen Kadris-functie gepresenteerd. Zie https://news.xbox.com/en-us/2026/11/04/cloud-gaming-inputs-preview/.
- Xbox noemt specifieke ondersteunde TV-families en modellen (onder andere geselecteerde LG, Samsung, VIDAA en Fire TV-apparaten). Een generieke Android TV-app of TCL-model wordt daarmee niet automatisch officieel ondersteund. Zie https://www.xbox.com/nl-nl/xbox-on-tvs.
- Ontwerpbesluit: Kadris detecteert lokale Android-invoerapparaten en toont diagnostiek, maar consumeert geen gameplay-input en claimt niet dat input naar een externe Xbox-stream wordt doorgestuurd. Bij starten wordt de officiële Xbox-route geopend; de Xbox-app/ondersteunde browser en Android-afhandeling zijn verantwoordelijk voor controller-routing. Test dit per exact apparaat, OS/firmware, browser en controller.
- Geen eigen WebRTC-/streamingimplementatie, controller-injectie, verborgen API of protocolreverse-engineering zonder expliciete Microsoft-documentatie en toestemming.
