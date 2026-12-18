# LinkedIn Applyer

**Version 2.4.0** · Android 8.0+ (API 26)

LinkedIn Applyer helps you apply to jobs shared on LinkedIn directly from your phone or browser. It reads public hiring posts, drafts an email using your resume and Gemini, sends it from your Google account, and records the application in Google Sheets. It does not automate LinkedIn Easy Apply or bypass sign-in restrictions. This is an independent project, not affiliated with LinkedIn or Google.

## Draft with your assistant

Ask your assistant to compare a hiring post with your resume, flag missing evidence and draft an email. No extra model key is needed. For delivery, paste the original post and draft JSON into **Review assistant draft** in your own web app. Check the actual recipients, claims and PDF before confirming. Only this flow adds a review step. The original Apply button and Android behavior are unchanged.

[Install and try the demo](ASSISTANTS.md) · [Privacy and terms](PRIVACY.md) · [Publication checklist](ASSISTANTS.md#publication-checklist)

```mermaid
flowchart TD
  A[Post and resume] --> H[Host assistant and skill]
  H <-->|Optional local stdio| M[Applyer MCP]
  H -->|User copies draft and original post| R[Owner preview]
  R -->|Confirm| G[Apps Script delivery checks]
  B[Android share or browser Apply] --> D[Gemini drafting]
  D --> G
  P[Private Drive PDF] --> R
  P --> D
  G <--> S[Sheets history]
  G --> E[Owner MailApp]
```

| Client | Installation | Evidence |
|---|---|---|
| ChatGPT | Skills-only plugin, desktop marketplace where enabled | Shared Codex package, ChatGPT untested |
| Codex | Local plugin marketplace or stdio | CLI plugin installed locally |
| Claude.ai / Cowork | Skill ZIP or plugin where enabled | Package prepared, UI untested |
| Claude Code | Plugin marketplace or stdio | Strict plugin and marketplace validation |
| Claude Desktop | Local MCP bundle | Manifest and unpacked server tested |
| VS Code with Copilot, Cursor, other stdio hosts | Node 22+ and JSON configuration | SDK client tested, individual hosts untested |
| Android and web | Existing setup below | Offline regression tests |


## Features

- LinkedIn posts, jobs and shortlinks, with manual job-text fallback.
- Resume-grounded Gemini email drafting, recipient/CC checks against the post, daily cap and duplicate protection.
- History-before-send and UNKNOWN handling for ambiguous sends.
- Signed Android browser requests (HMAC, expiry and one-use nonce); no native Internet permission.
- Optional exact second-account allowlist, remembered sign-in, owner-only history and diagnostics.
- Configurable identity, offline fixtures and debug APK workflow.

Use only for genuine applications you intend to submit. Verify employers and recruiting instructions; respect service terms and never use for unsolicited bulk messaging. The app cannot guarantee a genuine hiring post or error-free AI output. Public page extraction may fail or be rate-limited; paste the hiring text rather than circumventing restrictions.

## Setup

1. Create a standalone project at https://script.google.com/ under your own primary sending Google account. Copy backend/Code.gs into Code.gs and backend/Index.html into an HTML file named Index. Show appsscript.json in Project Settings and copy the provided manifest. Adjust its timeZone if desired.
2. Create a private Drive folder with your current PDF resume. Obtain your own Gemini API key. Select a currently supported model accepting PDF input and structured output; explicitly set GEMINI_MODEL. Availability depends on your API/account; verify with selfTest.
3. Add the following Script Properties in Project Settings (see [example configuration](config.example.txt)). Replace the example identity with your own. Emails are sent from the Google account that owns the deployment.

| Property | Purpose |
|---|---|
| CANDIDATE_NAME | Required applicant name |
| CANDIDATE_LINKEDIN_URL | Required HTTPS LinkedIn /in/ profile |
| GEMINI_API_KEY | Required private API key |
| GEMINI_MODEL | Recommended explicit supported model |
| RESUME_FOLDER_ID | Required private folder ID or link |
| HISTORY_SPREADSHEET_ID | Optional existing history ID; setup creates one if absent |
| MAX_SENDS_PER_DAY | Optional daily cap, default 40, valid 1–200 |
| GEMINI_PROFILE | Normally managed by setup |
| ANDROID_SHARE_KEY | Optional Android pairing key |
| APP_FAVICON_URL | Optional HTTPS icon URL |
| DIAGNOSTIC_LINKS | Optional up to 20 public URLs separated by whitespace or commas |

4. Run `setup()` from the editor, authorize Google scopes, and run `selfTest()`. Preserve history when upgrading. Keep Google account storage available; never make the history or resume folder public.
5. Deploy → New deployment → Web app → Execute as **Me** → Who has access **Only myself**. Open the /exec URL signed into the owner account; confirm Ready. Future updates: edit the same deployment and choose New version to retain the URL.

The default deployment needs no custom OAuth client. The app has no hardcoded live applicant or sender defaults.

## Optional Android app

Build using Actions → Build Android APK → Run workflow; download the successful run's LinkedIn-Applyer-v2.4.0-APK artifact. Locally: Java 17, Gradle 8.9, Android SDK 35, run `gradle -p android :app:assembleDebug`. The debug APK is for testing, not production distribution. Fresh runners may sign with different debug certificates; reinstalling clears pairing. A stable release signing key must be managed privately. No prebuilt APK is promised.

Open the app, enter your /exec URL, copy the random pairing key into ANDROID_SHARE_KEY in Script Properties, and save pairing. Keep confirmation enabled unless you understand other installed apps can invoke the exported Android share activity in auto mode. Share a hiring post through the system share sheet; the browser must be signed in as the owner. The native app requests no storage, Gmail, contacts, Internet or accessibility permissions.

## Optional second Google account

Create a Google Cloud OAuth Web application client with an authorized redirect URI equal to the exact deployed /exec URL. Configure audience and test users as required. Use the openid and email identity scopes only for this optional sign-in. Set all four Script Properties:

- OFFICIAL_SUBMITTER_EMAIL (one exact email)
- GOOGLE_OAUTH_CLIENT_ID
- GOOGLE_OAUTH_CLIENT_SECRET
- GOOGLE_OAUTH_REDIRECT_URI

Run `checkAccessSetup()`. Deploy as **Me**, with access **Anyone with Google account**, never anonymously. The app's exact allowlist is a separate authorization layer. Test owner, submitter, unauthorized accounts and Android share. The second account does not need Drive or Gmail access. A remembered grant lasts seven days, or less if Google's temporary user key or configuration changes. Run `revokeRememberedSignIn()` to revoke it. Do not share credentials.

## Diagnostics and operation

- `selfTest()` checks configuration, resume, history read/edit permission, Gemini and Gmail quota.
- `diagnoseLinkedInLinks()` checks configured public URLs without sending email.
- Owner Web App → Recent applications → History write test appends/updates one labelled diagnostic-only row, ignored by duplicate checks. No application email is sent.
- `sendTestEmailToSelf()` deliberately sends an attachment test to the owner.
- Submit real applications only when ready to send. On UNKNOWN, check Gmail Sent and reconcile through Recent applications. Do not blindly retry. Restore storage or edit permission when history writes fail; never bypass duplicate safeguards.

## Privacy and limitations

The PDF resume and job text are sent to the configured Gemini API. Review applicable data-use terms, especially free-tier processing. Apps Script uses authorized Drive, Sheets and MailApp access under the deployment owner. Avoid publishing logs, resume files, history identifiers, deployment URLs and live diagnostic links. Source visibility does not grant access to a deployed app. See SECURITY.md.

## Development

Run `node tests/backend.test.cjs`. Java 17 ShareProtocolTest is run by the offline CI workflow. These mocked fixtures do not validate live LinkedIn access, Google OAuth, actual email sending or real-device behavior. Source: backend/ (Apps Script), android/ (native share receiver), tests/ and .github/workflows/. See [CHANGELOG.md](CHANGELOG.md) and [CONTRIBUTING.md](CONTRIBUTING.md).

Copyright © 2026 Aakash Yadav. [MIT License](LICENSE).
