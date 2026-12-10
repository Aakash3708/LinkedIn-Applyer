# Security

Use owner-only deployment by default. Enable the exact second-account allowlist only as needed; never deploy anonymously. Never commit live API keys, OAuth secrets, Android pairing keys, resume PDFs, history IDs or deployment URLs. Rotate exposed credentials immediately; deletion alone does not revoke them.

Report vulnerabilities through GitHub private vulnerability reporting if enabled, using dummy data and a minimal reproduction. Do not include live tokens, resumes or job records in public issues. Do not test another person's deployment without permission.

Preserve history-before-send, UNKNOWN handling and exact authorization. Android auto mode is opt-in; other installed apps can invoke exported activities. Debug APKs are for testing. No independent security audit is claimed.
