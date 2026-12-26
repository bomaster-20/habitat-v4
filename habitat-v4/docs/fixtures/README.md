# Local Test Fixtures (Never Commit Unredacted Real Data)

- `opengym/` -> drop `opengym-backup-YYYY-MM-DD.json` (real or anonymized)
- `finance-sms/` -> drop sanitized Telda, myCIB, InstaPay, and NBE SMS/push samples
  (keep exact sender IDs, Arabic/English punctuation, and bidi marks; strip account numbers, OTPs, and sensitive totals)
