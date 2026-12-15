# Kadris Cloud

A TV-first cloud-gaming companion and launcher, starting with Android TV / Google TV and expanding to Android phones, Samsung Tizen and LG webOS where platform capabilities and Microsoft-approved access paths permit.

> **Important:** Kadris Cloud is not an Xbox streaming implementation. It will use only documented, authorized Microsoft sign-in and supported Xbox Cloud Gaming launch experiences. It will not scrape private endpoints, extract tokens, impersonate official clients, or bypass DRM, device checks, subscriptions, or regional restrictions.

## Product goals
- TV-first, controller- and remote-friendly premium interface.
- Clearly distinguish verified subscription entitlements from user-selected or unknown status.
- Browse and filter a catalog with provenance and last-checked timestamps.
- Launch games only through supported Microsoft experiences.
- Track Kadris Cloud session time locally; do not present it as official Xbox playtime.
- Provide diagnostics without promising lag-free streaming.
- Expand across TV platforms through platform-specific clients, not a false claim of one universal TV app.

## Platform strategy
1. Android TV / Google TV — first implementation and device test matrix.
2. Android phones/tablets — second client, sharing domain logic where practical.
3. Samsung Tizen and LG webOS — separate clients only after validating app-store rules, browser/runtime capabilities, DRM and supported Xbox Cloud Gaming launch path.

There is no guarantee that every Smart TV model can run a native client or stream Xbox Cloud Gaming. Compatibility is a tested capability matrix, not a marketing assumption.

## Phase 1 status
Initial architecture and risk register are in docs/. No application build or device compatibility test is claimed yet.

## Proposed architecture
- Presentation: Flutter for Android TV and Android mobile.
- Identity: Microsoft-supported OAuth flow only; never store Microsoft passwords.
- Entitlements: official supported source only. If unavailable, show Unknown and provide a clear manual confirmation path; never infer access from a selected plan.
- Catalog: provider-backed data with source, territory, plan availability evidence, and freshness metadata.
- Launch: platform adapter that opens the official supported Xbox Cloud Gaming experience.
- Session tracking: local start/stop timer, explicitly labelled Kadris Cloud measured time.
- Diagnostics: permitted network metrics; no interception of protected stream traffic.

## Development principles
- No green status without an executed test and recorded evidence.
- Keep secrets out of source control and logs.
- Prefer capability detection and graceful fallback over device-name assumptions.
- Build accessibility, TV focus navigation, controller support, and recovery states into the first release.
- Verify current Microsoft and platform policies before implementing integrations.

## Current state
Repository initialized with product and technical design documents. Implementation has not started.