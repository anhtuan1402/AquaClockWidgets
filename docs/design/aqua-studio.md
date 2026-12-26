# Aqua Studio — original design direction (2026-12-26)

Aqua's identity is an editorial clock atelier: warm paper or near-black ink,
mineral accents, large clock faces, generous space, simple controls. The clock
is the artwork. Do not use stock photos, OEM artwork, logos or OEM font files.

Reference principles (not templates to reproduce):
- [Apple widgets](https://developer.apple.com/design/human-interface-guidelines/widgets): glanceability, material separation, strong typography.
- [One UI](https://developer.samsung.com/one-ui/index.html): viewing above, controls within reach below; readability.
- [Material 3](https://m3.material.io/styles/shape/overview-principles): expressive shape and typography.
- Nothing-inspired direction: industrial monochrome and perforated surfaces; original geometry, not branded dot fonts.
- [HyperOS](https://www.mi.com/vn/hyperos/): depth, light, material and color.
- [ColorOS](https://www.oppo.com/en/coloros12/): translucent material and soft depth.
- [HarmonyOS](https://developer.huawei.com/consumer/en/doc/doccenter-ux-design/system-features-service-widget-0000002087671904): direct information, flexible sizes.

Target collections: Prism (glass), Soft Form (calm rounded forms), Kinetic
(expressive geometry), Circuit (industrial), Atmosphere (chromatic depth),
Petal (soft organic), Journal (editorial), and existing Aqua originals.
Each new face requires its own silhouette, dial markings or time composition,
not a palette swap. Keep live TextClock/AnalogClock on the host. Glass is
static artwork, not real wallpaper blur or refraction. No OEM affiliation.
Phase 18: theme typography, shapes and material palette; device QA pending.

Phase 20 adds 24 original compositions (12 analog, 12 digital) to the
existing 40, for 64 total. New faces have individualized Canvas shapes and
dial/typographic placement on the shared live RemoteViews renderer. The
Prism glass effect uses bounded cached gradient artwork, not live blur.
All original IDs remain valid. The seven collection shelves are accessible
from Home and filters in Explore. Actual host rendering is still unverified.
