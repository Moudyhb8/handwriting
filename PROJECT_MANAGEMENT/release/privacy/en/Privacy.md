# HANDWRITING · Privacy policy

**Draft for the cloud edition. Complete the controller details, legal bases, recipients, locations and retention schedules before publication.**

## Who is responsible

See [Provider and support](Help.md) for the controller and privacy contact. Confirm whether a data protection officer is required.

## Your device

From version 15, every app feature requires a confirmed account. At startup, the app checks your session online through Supabase. Once signed in, you can convert PDFs, set up handwriting and solve supported problems on your device. Signing in does not upload documents or handwriting profiles. Pick files using the system picker, share them from another app or use a camera app. Those apps and external storage providers may handle information separately. An image worksheet uses up to six photos or screenshots. You can rotate, crop, straighten, brighten and reorder them. The preview shows the selected area.

Depending on how you use the app, private app storage holds your optional local display name, settings, handwriting shapes and revisions, documents, page backgrounds, solutions, request IDs and possibly a worksheet awaiting profile setup. Local files belong to the Android user profile. Anyone who signs in with another confirmed account under that Android profile can see the same local files. You can delete documents and profiles in the app. Check which documents need older revisions first. Clearing app storage also removes local preferences and sessions. Manage originals, exports and shared copies separately through the relevant provider or recipient.

The app removes temporary imports after processing unless needed for a retry. Interruptions can leave files behind. On reopening, it checks for obsolete worksheets and output copies older than 24 hours. Deletion exactly 24 hours later is not guaranteed.

Google ML Kit recognises text on the device. For bundled features Google describes processing device and app details, installation IDs, usage, configuration, error and performance data for diagnostics and analytics. Confirm the specific SDK version, recipients and retention before release. [Google ML Kit](https://developers.google.com/ml-kit/android-data-disclosure)

## Required account and optional AI

Supabase handles email, separate account details if provided, credentials, confirmation, recovery and sessions. The email provider receives the information needed to deliver account emails. Android Keystore protects the locally stored session. If the connection drops after you open the link, the app can resume confirmation with an encrypted intermediate response. It checks your identity again and discards pending confirmations more than an hour old at the next session or link check. Network connections also produce technical connection data.

Review the selection before sending. For worksheets Supabase receives approved page text, selected full page images after your adjustments, page numbers, a language hint and, where selected, the answer mode. For handwriting analysis it receives selected samples with crop IDs and a language hint. The function forwards worksheet or sample content with task instructions to OpenAI. The original PDF file, stored profile and credentials are excluded from the intended model request. Pages may show names or margin notes. Use only your own handwriting and leave out sensitive information, other people's data and signatures. You can cancel before sending. Once sent, the app cannot recall the transfer.

AI creates learning aids or suggests labels for your actual writing shapes. Check both for errors. “Report AI solution” and “Report AI label” send the request ID and a category to the operator for review. Reports do not include a copy of the worksheet or response.

## Requests, access and costs

Supabase also receives a random ID for model requests. The current design stores a hash of this ID per account. A new request you approve separately can count towards your quota again. On the next session restore or link attempt, the app discards expired verification data older than one hour. Signing out clears the local session. Connectivity issues can prevent confirmation by the server.

Services process connection data such as IP addresses and timestamps. Exact logging, authorised staff, locations and retention schedules are pending. The regular release build currently has no purchase option. Before activating plans, add information on how Google Play and Supabase handle proof of purchase, account binding and access periods.

## Storage and deletion

The function requests no storage for later retrieval at OpenAI. [OpenAI](https://developers.openai.com/api/docs/guides/your-data) describes default abuse monitoring retention of up to 30 days, subject to exceptions including legal and safety needs. Confirm project settings and special image processing rules.

For security and spending controls, Supabase stores account ID, timestamps, request ID, action, account-linked request fingerprint, status, counters, available token counts and reserved costs. Reports also include a category and review timestamps. Retention for active accounts is pending. On [account deletion](Deletion.md), the database schema provides for removing linked account data and reports. Daily cost totals without account IDs remain. Confirm separate timelines for logs, backups and outstanding sessions.

## Your rights

Depending on applicable law you can request access, correction, erasure, restriction or portability, object to processing, withdraw consent for future use or complain to the competent supervisory authority. Local features remain available without permission to send content to Luna. Before publication specify the applicable age rules, legal basis for each purpose and safeguards for international transfers.
