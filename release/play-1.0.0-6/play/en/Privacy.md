Handwriting · Privacy notice  
Draft for version 1.0.0 (6) · 26 December 2026  
Operator and address [pending]  
Support and privacy contact [pending]  
Public privacy policy and account deletion link [pending]  
  
On your device  
Standard PDF conversion, local sample review, text recognition, selected calculations, preview and PDF creation require no online account. The app stores your optional local name, settings, profiles, handwriting shapes, documents, solutions and applicable AI run IDs locally. These records are independent of your online account. They can remain until you delete them in the app or clear app data. Older profile revisions may be needed for saved documents. Manage originals, exports and shared copies with the storage or sharing service you choose.  
  
Online account  
Luna requires a confirmed account. Supabase Auth receives your email and credentials for registration and sign-in. Supabase handles confirmation, password changes and resets, sessions and deletion. The app protects session data locally. The app does not send login credentials to OpenAI.  
  
Content for Luna  
Only after approval, the app sends data via HTTPS to a Supabase function for processing by OpenAI. This includes either the displayed text of selected pages with selected full page images, or the selected images of your handwriting. It also includes page or crop numbers and a language hint based on the worksheet or app language. Full page images may contain names, drawings or notes in the margins. Exclude confidential information, other people’s data and signatures. The original PDF file and saved profile are excluded. Responses support study and sample labeling. Review them before use. Cancellation cannot recall data already sent.  
  
Usage and reports  
Supabase stores your account ID, timestamps, counters, action and run ID for rate limiting, including failed model requests. Report AI solution and Report AI label also record the category and timestamps for review. Reports go to the operator without the document or response. The function does not write document or response content to the proposed database tables or its own logs. For each AI run, Supabase also stores an account-linked request fingerprint to identify repeats, the status, available token counts and the amount reserved. Daily totals without account identifiers remain after account deletion for budget control. OpenAI receives store=false. This does not guarantee immediate deletion at the providers.  
  
Deletion and pending details  
To request deletion, go to My profile → Online account → Delete account. Permanent deletion of the Supabase user is designed to remove linked runs, quotas and reports. The draft has no other automatic expiry. Local records remain separate. Before publication, confirm implementation, legal bases, user rights, processing regions, transfers, contracts, security logs, SDK data, backups and deletion periods with Supabase, OpenAI and other providers.
