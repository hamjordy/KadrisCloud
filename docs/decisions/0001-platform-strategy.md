# ADR 0001: TV-first multi-platform strategy

- **Status:** Accepted as project direction; platform feasibility remains open.
- **Date:** 2026-12-15

## Context
The product should start on Android TV and later support Android phones, with an ambition to reach Samsung and LG Smart TVs. Smart TV platforms have different runtimes, stores, DRM, browser engines, input models and policies.

## Decision
1. Start with Android TV / Google TV.
2. Use Flutter for Android TV and Android mobile where practical, with responsive platform-specific UX.
3. Treat Samsung Tizen and LG webOS as separate future clients, subject to technical and policy validation.
4. Use only Microsoft-authorized identity and Xbox Cloud Gaming launch experiences.
5. Maintain a per-device compatibility matrix and only claim tested support.

## Consequences
- We cannot promise one universal binary or universal compatibility across all Smart TVs.
- The Android TV implementation can share domain logic with Android mobile.
- Tizen/webOS require additional engineering, testing and potentially separate store submissions.
- Entitlement detection may remain unavailable unless Microsoft provides a supported API for this use case; the UI must represent unknown status honestly.