# Kadris Cloud — Microsoft Device Code Flow

## Why this flow

Android TV is an input-constrained device. Microsoft documents OAuth 2.0 device authorization for smart TVs and similar devices: the TV requests a device code, displays a short user code and verification URL, and the user completes sign-in in a browser on a phone or computer.

Official protocol reference: https://learn.microsoft.com/en-us/entra/identity-platform/v2-oauth2-device-code

## Implemented protocol boundary

`MicrosoftDeviceCodeClient`:
- posts the app's public client ID and delegated scopes to the Microsoft `/devicecode` endpoint;
- parses the user code, verification URL, expiry and server polling interval;
- polls the Microsoft `/token` endpoint with the device-code grant;
- exposes `authorization_pending`, `slow_down`, `expired_token` and declined states distinctly;
- uses HTTPS, bounded connection/read timeouts and form URL encoding;
- never includes a client secret.

Default authority is the Microsoft consumer-account authority. The delegated scopes requested are `openid profile offline_access xboxlive.signin xboxlive.offline_access`. The app registration must be configured by its owner to permit the selected public-client flow and requested Xbox scopes. Microsoft may reject consent or the client registration; that is a runtime configuration/permission result, not a build failure.

## Security and remaining work

- Device codes and user codes are short-lived. Do not log them.
- Access and refresh tokens must not be written to plain SharedPreferences or logs. Secure persistence, refresh, account display and logout/revocation must be implemented and tested before production sign-in is enabled.
- A successful Microsoft token response is not proof of Xbox Cloud Gaming entitlement.
- The community-described GSSV/XSTS exchange and `/v2/titles` endpoint remain a separate, undocumented interoperability boundary. Do not send Microsoft identity tokens to that endpoint or claim entitlement without validating the correct Xbox token exchange and authorization.
- Device-code requests and polling must run off the Android main thread. Respect the server-provided polling interval and expiry; increase the interval after `slow_down`.

## Current status

The protocol client and deterministic parsing/state tests are implemented. The Account UI is not yet wired to this flow, no real app registration/client ID is configured, and no live Microsoft sign-in has been performed.
