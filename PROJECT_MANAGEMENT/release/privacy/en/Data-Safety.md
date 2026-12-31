# Google Play · Data safety for HANDWRITING with Luna

**Working draft. No form has been submitted.** Cover all distributed variants and regions of the same package. Reassess the offline edition’s declarations.

For AI features, assess the random retry ID, its account-linked hash and answer mode as potential app activity. Requests can involve IP addresses, connection times and technical logs. Confirm purposes with providers, including whether anyone derives approximate location. Do not infer location collection from IP transmission alone.

The current Play Billing client is a debug-only dependency. If enabled later, verification will submit proof of purchase to Google. The design includes a fingerprint, pseudonymous account mapping, product, base plan, entitlement period, status and usage limit per environment. Reassess purchase history, user IDs, usage, notifications and deletion before enabling it. The app protocol does not request payment card numbers. Assess SDK collection separately from mandatory sign-in.

| Candidate Play category | Actual flow and purpose | Before release |
|---|---|---|
| Personal information, email, user IDs | Supabase Auth, registration, login, recovery and security | Collected for mandatory sign-in and the online check at startup from version 15. Check separate name fields and email provider |
| Files and documents, other user-generated content | Selected page text, exercises, page numbers, language hint and answer mode. Supabase and OpenAI for app functionality | Optional collection. Review the content even though the original PDF file is excluded |
| Photos, other user-generated content | Approved page images from photos, screenshots and PDFs, plus handwriting crops for AI labelling | Optional collection, even when cropped |
| App activity, interactions and other actions | Action type, counters, account-linked fingerprint, times, costs, token usage, status, run ID and report category in Supabase | Online features and voluntary reports, functionality and abuse prevention. Check per-account accounting records |
| Device or other IDs, diagnostics, other performance data and interactions | ML Kit describes installation IDs, device and version details, configuration, latency, events and errors for diagnostics and analytics | Verify the bundled version and network build. Do not promise an opt-out without evidence |
| Local content | Local name, stored profiles, documents, offline solutions and export destinations | Local storage alone does not involve off-device collection. Review later online selection and user-directed sharing separately |

## Decisions pending

- Declare collection for online use. Processing by a service provider under the developer’s instructions may qualify for a sharing exception. Verify roles, contracts and independent uses for each recipient, including SDKs and email services. Avoid a blanket answer.
- Include ephemeral processing in the form. Potential provider logs, safety retention and persistent metadata preclude claiming the exception without evidence.
- The app specifies HTTPS for its own requests. Confirm coverage across all transfers after inspecting the final variant, SDKs and services. Do not claim independent security certification.
- Accounts use email and password. Provide [deletion in the app and on the web](Deletion.md). The web route is pending. Distinguish local erasure from partial online deletion requests.
- Exclude third-party data, sensitive school information and identifying details from worksheets before sending. Resolve target audience, minors and [public disclosures](Privacy.md) before submission.

Sources include [Play definitions](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en), [ML Kit disclosures](https://developers.google.com/ml-kit/android-data-disclosure) and [account deletion requirements](https://support.google.com/googleplay/android-developer/answer/13327111?hl=en).
