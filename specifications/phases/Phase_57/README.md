PHASE 57 --- GOOGLE PHOTOS ACCOUNT INTEGRATION & GOOGLE PHOTOS PICKER
SCOPE

-   Add official Google Photos integration using Google OAuth 2.0 with
    minimal required scopes (`photospicker.mediaitems.readonly` and/or
    `photoslibrary.appendonly` where applicable).
-   Display the connected Google account and clearly show the exact
    granted permission scope.
-   Allow instant account disconnection and token revocation.
-   Use the official Google Photos Picker API so the user explicitly
    selects the exact photos/albums AIVO is allowed to inspect.
-   Support authorized access to app-created media where permitted.
-   Display selected media previews.
-   Protect private photo information.
-   Never request or store Google passwords.
-   Respect current Google Photos API policies.

Important API restriction:

Under Google's current Photos API policies, third-party apps cannot
silently scan or modify a user's entire private Google Photos library
without explicit user selection via the Google Photos Picker. Do not
claim AIVO can scan all existing Google Photos automatically; guide the
user through the Google Photos Picker to select target photos and
clearly explain the access scope.