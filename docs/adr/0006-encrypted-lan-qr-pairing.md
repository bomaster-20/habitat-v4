# ADR-0006: Encrypted LAN QR-Code Pairing (Phone ↔ Tablet)

- **Status:** Accepted (Pre-Slice 0, 2026-12-25)
- **Context:** Syncing between **Galaxy S21 FE** and **Honor Pad 10** without a central backend requires secure local discovery that survives flaky Wi-Fi and AP isolation.
- **Decision:**
  1. Pair via an ephemeral QR code encoding local endpoint, public key, and one-time nonce/token.
  2. Establish a mutually authenticated, encrypted LAN session with explicit **lease TTL**, replay protection, and user-facing device revocation.
  3. Resolve concurrent edits deterministically (field-level LWW / revision counter).
  4. Degrade gracefully with clear offline messaging when Wi-Fi reports "no internet" or router AP isolation blocks peer traffic; never block local app usage.
- **Consequences:** Private, server-free phone ↔ tablet sync with predictable recovery when local networking fails.
- **Status Note (Slice 6, 2026-12-25):** Implemented pure-Kotlin `LanPairingModels` (`habitatv3://pair?...` URI codec, RFC1918/link-local/loopback host allow-list, lease TTL expiry, seen-nonce replay guard, `PairedDeviceRecord` revocation persisted in DataStore), native-API `LanSyncCrypto` (ECDH P-256 `secp256r1` + RFC 5869 HKDF-SHA256 + `AES-256-GCM` with per-direction monotonic sequence numbers, zero BouncyCastle), deterministic `LanSyncMerger` (field-level LWW / monotonic-union + 10-minute sliding-window transaction dedup), foreground-only `LanSyncTransport` (`ACCESS_NETWORK_STATE`, clear AP-isolation banner, zero background daemon), and pure-Java `com.google.zxing:core:3.5.3` QR bitmap rendering with `ACTION_VIEW` deep-link handoff and Copy/Share/Paste fallback (**zero `CAMERA` permission**).