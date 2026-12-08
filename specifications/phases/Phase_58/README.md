PHASE 58 --- GOOGLE PHOTOS DUPLICATE DETECTION AND CLEANUP
(PICKER-SCOPED & USER-APPROVED)

Voice command example:

"Hey AIVO, Google Photos mein meri duplicate pictures check karo."

AIVO must:

1.  Recognize the explicit user-triggered voice/text command.
2.  Confirm the connected Google account and open the official Google
    Photos Picker if media has not yet been selected by the user.
3.  Access only the specific media items the user explicitly selected
    via Google Photos Picker or authorized app-created media.
4.  Analyze selected images.
5.  Identify exact duplicates using SHA-256 file hashes where original
    file bytes are available.
6.  Identify visually similar images using perceptual hashing or image
    comparison.
7.  Group suspected duplicates.
8.  Display image previews.
9.  Show available file names, sizes, and dates.
10. Recommend possible copies to remove.
11. Allow users to choose which copies to keep.
12. Display the complete proposed deletion list.
13. Ask for explicit confirmation.
14. Delete only through a currently authorized Google Photos operation
    when permitted; where Google Photos API prohibits third-party
    deletion of user-selected library items, open the official Google
    Photos app/web interface with step-by-step guidance so the user can
    complete deletion safely.
15. Report actual deletion/guided-cleanup results.
16. Maintain an activity record.

Additional commands:

-   "Hey AIVO, find duplicate photos."
-   "Show me all duplicate pictures."
-   "Find similar photos."
-   "Find blurry photos."
-   "Show large photos."
-   "Show screenshots."
-   "Find old unnecessary pictures."
-   "Show duplicate videos."

Safety:

-   Never delete automatically without approval.
-   Never delete the only original copy.
-   Never assume visually similar images are duplicates.
-   Never claim a deletion succeeded without verification.
-   Report which files were deleted and which remain untouched.