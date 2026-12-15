# Microsoft account authentication — Kadris Cloud

## Current implementation boundary

Kadris Cloud now has a testable foundation for a native OAuth public client:
- PKCE verifier generation and S256 challenge calculation (RFC 7636).
- Configuration that requires an explicit registered client ID, redirect URI, HTTPS authority, and requested scopes.
- No client secret field or password collection.

This is not yet a working sign-in flow. The application does not currently open a Microsoft authorization page, receive a callback, exchange an authorization code, or obtain Xbox/XSTS/GSSV tokens.

## Registration required

Before enabling sign-in, register Kadris Cloud as its own Microsoft identity mobile/public client and configure the exact redirect URI. Do not copy client IDs or secrets from XBLink, XStreaming, Xbox, or another application. Native public clients cannot safely keep a client secret.

The identity authority, account audience, redirect URI, and Xbox-related scopes must be confirmed against Microsoft's current registration guidance and the capabilities Microsoft grants to this client. Do not assume that a successful Microsoft identity login automatically grants Xbox Cloud Gaming API access.

## Required flow

1. Generate a cryptographically random state value and PKCE verifier.
2. Open the system browser for Microsoft authorization using the registered client ID, exact redirect URI, S256 challenge, and approved scopes.
3. Validate returned state and redirect URI before accepting the authorization code.
4. Exchange the code using the original PKCE verifier. Never embed a client secret.
5. Keep tokens out of logs and UI; store refresh credentials only with Android Keystore-backed encryption.
6. Treat Xbox user authentication, XSTS, GSSV token exchange, and personal cloud-library access as separate capabilities. Do not mark the account as cloud-ready until each required step is independently validated.
7. Logout clears local credentials and invokes supported revocation/sign-out behavior where available.

## Release gates

- Microsoft app registration and redirect URI verified.
- OAuth callback/state/PKCE tests pass.
- Browser sign-in tested on Android TV remote and Android phone.
- Token storage and logout security reviewed.
- No password, client secret, or bearer token appears in logs, analytics, screenshots, or crash reports.
- Personal entitlements remain Unknown until a permitted, working account-specific source confirms them.
