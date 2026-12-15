# Kadris Cloud

Kadris Cloud is an independent, TV-first cloud-gaming companion and launcher for Android TV / Google TV, with Android phone support as a future target.

**Kadris Cloud is not affiliated with, endorsed by, or an official product of Microsoft or Xbox.** Xbox and Xbox Cloud Gaming are trademarks of their respective owner. References to those services describe compatibility or the destination that a user may choose to open.

## Product principles

- Build an original Kadris interface, name, visual identity, and application code.
- Do not use Microsoft/Xbox logos, icons, game artwork, or other protected assets without permission.
- Use only supported, authorized sign-in and launch experiences. Never ask for a Microsoft password inside Kadris Cloud, impersonate an official client, bypass DRM, device checks, subscriptions, or regional restrictions, or extract protected stream credentials.
- Clearly distinguish verified account entitlements from unknown or user-selected status.
- Track session time locally and label it as Kadris Cloud measured time, not official Xbox playtime.
- Provide network and controller diagnostics without promising lag-free streaming.
- Treat platform compatibility as a tested capability matrix, not a universal Smart TV claim.

## Catalog status and limitations

The current Android app contains an **experimental** catalog adapter that reads a publicly reachable Xbox Cloud Gaming catalog feed. Microsoft does not document this feed as a supported third-party API. It may change, become unavailable, or be subject to terms and access restrictions. It is not a production-approved integration and must not be represented as one.

A catalog listing is not proof that a particular account owns a game or has the required subscription. The app therefore represents availability as unknown unless it has reliable, authorized evidence. If the experimental feed stops working or its use is not permitted, the app must fall back gracefully rather than circumvent access controls.

Game titles and factual metadata may be displayed only in ways permitted by their applicable terms. Game cover art, screenshots, logos, and other creative assets require appropriate rights or a clearly permitted source; public accessibility alone does not grant a reuse licence.

## Current implementation

- Native Android application with TV-oriented navigation and controller/remote support.
- Catalog browsing, filtering, favorites, local session tracking, and cached catalog snapshots.
- Experimental Xbox Cloud Gaming catalog provider; not an official Microsoft API.
- Official cloud-gaming destination opens the Xbox Cloud Gaming website. Kadris Cloud does not claim to implement the protected streaming protocol.
- Controller input and network diagnostics.
- Experimental Microsoft identity groundwork; live sign-in and entitlement verification are not production-ready and must not be advertised as working until validated through an approved integration path.

## Development and verification

- Run unit tests and assemble the Android debug APK through the repository's Android GitHub Actions workflow.
- A green CI build confirms only the checks actually executed by CI. It does not prove real-TV compatibility, controller compatibility on every device, Microsoft authorization, or successful game streaming.
- Keep secrets out of source control and logs.
- Review current Microsoft, Google Play, and applicable third-party content terms before release.
