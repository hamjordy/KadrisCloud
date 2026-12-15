# Kadris Cloud — Technical Architecture (v1)

## 1. Scope
Kadris Cloud is a TV-first discovery, launch and session-tracking companion for Xbox Cloud Gaming. It is not intended to recreate Microsoft's protected streaming client or protocol.

### In scope
- Premium launcher UI and TV navigation.
- Microsoft identity connection using supported OAuth authorization-code flow with PKCE where the registered app/platform supports it.
- Entitlement state display only where supported by an authorized API or Microsoft-provided account data.
- Catalog filtering with explicit provenance and freshness.
- Launching the official Xbox Cloud Gaming web/app experience through an approved route.
- Local session timer and diagnostics.

### Out of scope
- Reverse engineering private Xbox APIs.
- Reusing cookies, extracting tokens from other apps, or asking users for Microsoft passwords.
- DRM circumvention, stream capture, device/subscription/region bypass.
- Claiming full Smart TV compatibility before per-platform validation.

## 2. Logical components
Presentation UI → Application layer → Domain layer → Ports/adapters.
Domain models: AccountConnection, EntitlementStatus (Verified, UserConfirmed, Unknown, Expired), CatalogGame, AvailabilityEvidence, LaunchCapability and PlaySession.
Adapters: MicrosoftIdentityAdapter, EntitlementProvider, CatalogProvider, PlatformLaunchAdapter, LocalSessionRepository and NetworkDiagnostics.

## 3. Identity and entitlement safety
- Follow Microsoft identity platform app registration requirements.
- Use supported redirect URIs and PKCE where applicable.
- Never collect or store the user's Microsoft password.
- Store only minimum app-owned tokens required by a supported flow, in platform secure storage, and only if Microsoft terms and app registration permit the flow.
- Do not assume a sign-in token grants access to Xbox subscription entitlements.
- If entitlement data cannot be retrieved from an authorized supported source, return Unknown; allow a clearly labelled manual plan preference, never a false Verified badge.
- Handle consent, cancellation, revoked access, expiry, and sign-out.

## 4. Catalog model
Each record needs stable game ID/title, artwork rights, territory, plan availability state, evidence source, checked-at timestamp, expiry/TTL and approved launch route. Stale or missing data must never become a positive availability claim.

## 5. Launch strategy
Use platform-specific adapters. Android TV: evaluate official supported browser/app launch route and controller/focus behavior. Android mobile: evaluate supported Xbox Cloud Gaming app/browser route. Tizen/webOS: separately assess store policies, browser capabilities, DRM, controller support and Microsoft's supported experience. Do not embed or proxy protected streaming unless Microsoft explicitly authorizes that architecture.

## 6. Session tracking
A Kadris Cloud session begins when the user confirms launch and the app transitions to its launch state. It ends on explicit stop, return to app, or a conservative inactivity/foreground rule. Store game ID/title, start/end timestamps, elapsed duration and end reason. Label this as Kadris Cloud tracked time, not official Xbox playtime. Handle process death and clock changes; use monotonic elapsed time during a live session.

## 7. Reliability and observability
- Structured, privacy-safe logs; redact account identifiers and tokens.
- Crash reporting opt-in and no secrets in telemetry.
- Measure only permitted connectivity metrics.
- Bounded retries for catalog refresh; cache last-known data with freshness labels.
- Clear errors: sign-in required, unsupported device, launch route unavailable, catalog stale, network unstable.

## 8. Proposed stack
Flutter/Dart presentation and shared domain logic for Android TV and Android. Native Android platform channels only when required. SQLite/local persistence initially; add backend only for a concrete multi-device sync or catalog need. CI: formatting, static analysis, unit/widget tests, Android build and dependency/security checks.

## 9. Quality gates
A platform is supported only after install/launch, remote/controller navigation, sign-in, official launch handoff, audio/video behavior in the official experience, resume/network recovery, and defect review pass on named devices and OS versions.

## 10. Phase 1 questions
- Which Microsoft identity app registration and delegated permissions are permitted for this public client?
- Is there a documented public entitlement API suitable for third-party consumer apps? If not, entitlement stays unknown/manual.
- Which official launch route is supported on Android TV devices and browsers?
- Which Tizen/webOS versions can legally and technically launch the supported experience?
- What catalog source provides plan/territory availability with licensing and update guarantees?