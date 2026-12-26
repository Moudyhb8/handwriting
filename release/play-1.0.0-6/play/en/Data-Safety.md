# Data safety · English working draft

No Play declaration has been confirmed. Local import alone does not transmit originals, local names or profiles. Approved pages and samples may themselves contain personal information.

| Potential Play category | Recipient and purpose | Review before submission |
|---|---|---|
| Personal info, email and user IDs | Supabase Auth for accounts, confirmation and security. Credentials and tokens are used during authentication. | Optional for the app, required for Luna. Account records persist. |
| Files and documents, other user-generated content, potentially photos/images and personal details in the content | Supabase function and OpenAI for exercises, page images or handwriting samples | Optional after selection. Account for collection. No biometric identification intended. Confirm image classification and any sensitive categories in Console. |
| App activity, interactions and other user-generated content | Supabase stores account ID, action, timestamps, counters, run ID and optional report category for functionality, abuse prevention and moderation. | Run metadata when using cloud features. Reports are optional without attachments. |
| Device or other IDs, diagnostics and approximate location | Potential network metadata, IP, SDK and provider logs | Scope, purpose, derivation and optionality unknown. Assess ML Kit and transitive SDKs with network access. |

Review sharing for each category. Apply a service provider exception only after confirming contractual roles. Do not infer ephemeral processing or zero retention from store=false. App and model requests use HTTPS. Verify all SDK and service transport in the final build. Make no claims about advertising, sale, training, regions or security certification without evidence. Verify auth deletion and cascades, retention, backups, provider timelines, public deletion request page and every active track. Do not declare blanket zero collection.

An account-linked request fingerprint, token counts, cost reservation and status are also recorded for abuse prevention and budgeting. Daily totals without account identifiers remain after account deletion.
