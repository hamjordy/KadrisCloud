# Secure Microsoft sign-in on Android TV

The Account screen uses Microsoft's OAuth device authorization flow. The TV displays the user code and verification URL; the user completes sign-in in Microsoft's browser on a phone or computer. Polling is performed off the UI thread and respects the server interval, `authorization_pending`, `slow_down`, and expiry.

OAuth access and refresh tokens are encrypted with AES-GCM using a non-exportable Android Keystore key. Only ciphertext and the random IV are stored in app-private SharedPreferences. Local sign-out deletes the encrypted token values; remote revocation is not yet implemented.

A successful Microsoft OAuth response is not proof of Game Pass or Xbox Cloud Gaming entitlement. That status remains unknown until a supported and authorized entitlement source confirms it. Real sign-in requires Kadris Cloud's own Microsoft public-client registration and Client ID.
