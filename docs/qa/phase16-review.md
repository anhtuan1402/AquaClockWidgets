# Phase 16 — privacy, accessibility and security review

Scope: source inspection and static guardrails only. No guarantee of security,
accessibility conformance or release safety is made.

| Area | Source finding / mitigation | Verification remaining |
| --- | --- | --- |
| Permissions | Only RECEIVE_BOOT_COMPLETED in source manifest; private widget and pin receivers; provider interval 0 | Inspect merged release manifest and transitive SDKs |
| Intents | Explicit immutable tap intents; explicit one-shot mutable pin callback; allowlisted external action and owned widget validation | Test malformed intents, callback replay/expired IDs and unavailable calendar/alarm apps |
| JSON | Size and nesting limits, schema/version/config validation, private media stripped, no imported installed IDs | Fuzz malformed/truncated/newer/duplicate-key documents, alternate document providers |
| Storage | Typed atomic DataStore edits; cancellation no longer treated as corruption; missing photo fallback | Process recreation/corruption/restore cases, upgrade and downgrade (future schemas are currently rejected) |
| Photo | Bounded source bytes/dimensions; sampled output; temporary file renamed only after successful encode | Invalid/truncated images, output failure, cancellation, prune behavior |
| Backups | Cloud rules include DataStore only, device transfer additionally allows photos on API 31+ | Exercise real system backup/restore and device transfer |
| Color | Contrast warnings for ink/accent vs solid/gradient endpoint colors; wallpaper/photo guidance | TalkBack and contrast with actual custom photos; inspect full gradient/decoration and all themes |
| Interaction | Section heading semantics, favorite toggle, selected radio semantics for colors/zones, larger targets, display-only gallery native views hidden from accessibility to avoid redundant focus | Manual TalkBack reading and traversal, switch/keyboard navigation, reduced motion, large text |
| Build/dependencies | No new runtime permission or dependency; no signing secrets added | Resolve and review dependencies, license notices, merged manifest, R8, release tests |

## Reproduce source checks

```sh
python tools/check_source_contracts.py
```

The script checks XML parsing, EN/VI resource name parity and duplicates,
permission allowlist, non-exported receivers/shortcut activity and disabled
periodic widget updates. It cannot detect all Kotlin, accessibility, manifest
merging, privacy or dependency vulnerabilities.

## Mandatory manual checks

Read all major screens with TalkBack in English and Vietnamese, including
preview/edit/favorite ordering, selected palette and zone states, sliders,
dialogs, error paths and installed widget taps. Check text scaling to the
largest available setting and keyboard/switch navigation. For imported
documents and photos, confirm failures do not change valid stored data. Review
release dependency/license metadata and actual Play Data Safety disclosures
with the owner. Keep production readiness blocked until material issues are
resolved or verified.
