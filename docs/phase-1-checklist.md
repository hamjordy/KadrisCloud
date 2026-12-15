# Phase 1 — Feasibility and foundation checklist

Statuses remain Not started until evidence is attached.

## A. Microsoft integration
- [ ] Review Microsoft identity platform app registration requirements for Android public clients.
- [ ] Confirm allowed OAuth flow, redirect URI and PKCE configuration.
- [ ] Identify permitted delegated scopes; request minimum permissions only.
- [ ] Verify whether a documented supported entitlement API exists for third-party apps.
- [ ] If entitlement API is unavailable, specify honest Unknown + manual preference UX.
- [ ] Confirm official Xbox Cloud Gaming launch routes and applicable terms.

## B. Platform feasibility
- [ ] Android TV / Google TV: install, remote navigation, controller input and official launch route.
- [ ] TCL test device: record exact model, Android/Google TV version and firmware.
- [ ] Test at least one Sony/Philips/Xiaomi Android TV or Google TV device.
- [ ] Android phone: supported browser/app handoff.
- [ ] Samsung Tizen: review SDK, store policy, DRM and launch feasibility.
- [ ] LG webOS: review SDK, store policy, DRM and launch feasibility.

## C. Catalog feasibility
- [ ] Identify permitted catalog provider and licensing.
- [ ] Confirm territory and plan availability fields.
- [ ] Define freshness TTL and stale-data behavior.
- [ ] Define artwork rights and attribution.
- [ ] Ensure unknown/stale data never displays as verified availability.

## D. Foundation
- [ ] Create Flutter project and Android TV app configuration.
- [ ] Establish lint, formatting and test conventions.
- [ ] Add CI for analyze, tests and Android debug build.
- [ ] Add secure logging rules and secret scanning.
- [ ] Create device compatibility test template.

## Phase 1 exit criteria
- Written decision on Microsoft identity and entitlement feasibility.
- Written decision on official launch route for Android TV.
- Documented first device test matrix.
- Approved catalog source or explicit fallback design.
- Architecture decisions recorded.
- No unsupported claim of universal Smart TV compatibility.

## Current evidence
Repository initialized with design documents only. No Microsoft integration, build, or physical-device tests have been executed yet.