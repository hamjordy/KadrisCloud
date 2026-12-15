# Kadris Cloud — build-from-zero roadmap

## Product rule

Kadris Cloud is an independently designed application. It is not a reskinned Xbox website and must not depend on scraping, private Xbox APIs, copied session cookies, or bypassing platform protections.

## What exists today

The repository contains an early Android proof of concept: one Java Activity with a static dashboard and a button that opens the public Xbox Cloud Gaming URL. This is not a complete application, does not contain a game catalogue, does not authenticate a Microsoft account, and has not been validated on a TV.

The proof of concept is a temporary starting point, not the finished architecture.

## Build sequence

### Phase 0 — foundation and feasibility
- [x] Create the standalone Kadris Cloud repository.
- [x] Record platform constraints and security principles.
- [ ] Verify the actual Android build on CI.
- [ ] Test installation and remote navigation on a physical Android TV.
- [ ] Record Xbox Cloud Gaming support separately for each TV OS and model.
- [ ] Confirm which Microsoft identity and entitlement capabilities are officially available to third-party apps.

### Phase 1 — application foundation
- [ ] Replace the single-screen prototype with a maintainable application structure.
- [ ] Define navigation destinations: Home, Discover, Library, Favorites, Sessions, Account, Settings.
- [ ] Build a TV-first design system with large focus targets, visible focus states, and D-pad navigation.
- [ ] Add phone layouts without compromising the TV experience.
- [ ] Add unit tests for navigation, catalogue filtering, and local session tracking.
- [ ] Add CI checks for tests and debug APK generation.

### Phase 2 — catalogue and personal library
- [ ] Select a lawful, documented game metadata source.
- [ ] Define a normalized game model with title, artwork attribution, platform, availability source, and launch capability.
- [ ] Implement search, filters, favourites, and library states.
- [ ] Never label a game as playable unless its availability is verified; expose unknown states.

### Phase 3 — Microsoft account and cloud launch
- [ ] Implement only a documented Microsoft sign-in flow suitable for the app type.
- [ ] Store tokens only using platform-appropriate secure storage and least privilege.
- [ ] Determine whether an officially supported entitlement API exists for this use case.
- [ ] If entitlement cannot be verified, show Unknown; never infer subscription tier.
- [ ] Launch cloud sessions only through officially supported Xbox routes.

### Phase 4 — sessions and diagnostics
- [ ] Track Kadris-launched session duration locally and label it as Kadris data, not official Xbox playtime.
- [ ] Add network diagnostics and clear troubleshooting guidance.
- [ ] Add controller and TV remote navigation tests.

### Phase 5 — platform expansion
- [ ] Android TV / Google TV release candidate.
- [ ] Android phone and tablet.
- [ ] Evaluate Fire TV, Samsung Tizen, LG webOS, and VIDAA as separate clients or supported web experiences.
- [ ] Publish a compatibility matrix with tested models and firmware; never claim universal Smart TV support without evidence.

## Definition of done for every phase

A phase is green only when its code is committed, its automated checks pass, and any required device test has been recorded. A file being added or a workflow being configured is not a successful build.
