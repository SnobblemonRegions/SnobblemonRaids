# Sundering Sanctuary geometry tools

These are offline arena geometry authors, not a production installer. Python 3.12, NumPy and Pillow were used. The plan renderer currently uses Windows fonts. No Minecraft dependency is needed to generate the grid/schematics.

The user-supplied `ascension-worldgen-tools.zip` is intentionally absent. Its distribution license has not been established. Install the reviewed subset locally with:

```powershell
python tools/worldboss_arena/prepare_toolkit.py D:/Downloads/ascension-worldgen-tools.zip
python tools/worldboss_arena/build_sanctuary.py
python tools/worldboss_arena/finish_sample.py
python tools/worldboss_arena/finish_architecture.py
python tools/worldboss_arena/finish_sanctuary.py
python tools/worldboss_arena/grand_sanctuary.py
python tools/worldboss_arena/fall_safe_sanctuary.py
python tools/worldboss_arena/ornate_balustrades.py
python -m unittest discover -s tools/worldboss_arena -p 'test_*.py'
```

The installer checks the supplied archive and each source hash, copies five explicitly named files into ignored `vendor/`, and executes no archive code. Keep that subset local.

The base and authored generators validate the full court's support, eight-block clearance and fifty disjoint study envelopes. This packing witness is not fifty-player runtime certification. The authored generator requires the preceding v02 schematic and writes a delta **against v02**, including air removals. Do not apply that delta to arbitrary worlds. It is anchored to the disposable rehearsal coordinates (1024,128,1024), not a chosen production location.

The Sponge v3 export includes air in its 249×88×249 volume. It can erase existing builds if pasted without checking importer settings. Back up and inspect in a disposable world first. World-only schematic/backups do not form a paired economic recovery set.

`finish_sanctuary.py` produces the detailed v04 schematic and a canonical delta against the exact v03 schematic. It verifies that baseline, reconstructs the delta including removals, bounds every fill, preserves the court/ward/observer clearances and all phase fixtures, and exports deterministic gzip bytes. The optional `--patch-from <filename.schem>` is for a known intermediate study in the same output directory; it is not an arbitrary-world importer. The native rehearsal applied two backed-up review checkpoints; the distributed canonical plan still targets v03.

`grand_sanctuary.py` builds v05 over the validated v04 grid: a monumental gate, cathedral/rose window, twin rear spires, secondary towers, longer rib crowns and additional masonry/gold detailing. It verifies the exact v04 schematic before compiling its delta. Both the 249 x 88 x 249 export volume and the existing gameplay/fixture contract remain fixed. No generator enables production events.

**The current playable review is processional v10, retaining the guarded v06/ornate v07 shell.** Historical v03-v05 studies do not have a closed playable perimeter. `fall_safe_sanctuary.py` restores continuous full-block guardrails after architecture, closes and widens the arrival landing, raises observer guards, and verifies every boundary column plus floor-level diagonal reachability. Earlier support/clearance validation did not prove containment. The v06 delta targets the exact v05 schematic. Flight, teleport and terrain-modification bypasses are separate operating/protection checks.

`ornate_balustrades.py` replaces the plain v06 guard presentation with masonry, violet insets, outward cornices/corbels and a framed observer loggia. It revalidates all 735 boundary columns with a whitelist of full collision blocks, preserves the entire raised observer floor, and repeats the reachability/clearance checks. Its canonical delta targets exact v06. The optional `--patch-from <known study.schem>` was used for a reviewed intermediate correction; do not use it as an arbitrary-world importer. Native edge checks were rerun on the final style.

See `docs/worldboss-arena/2026-11-28/AUTHORED-PHASE-REVIEW-2026-11-29.md` for actual native evidence and remaining gates. Runtime-only rehearsal/capture adapters remain in the outer local workspace; they depend on that owned installation and are not portable public server tooling.

ceremonial_sanctuary.py builds v08 over the exact v07 baseline: paired vault curves, six lancet inlays, recessed tinted lights and a processional axis replace the patchwork court. The -100-degree cloister is omitted at its source so it cannot obscure the cathedral. Capped arcade piers finish the four wall terminations. Default earlier generators remain byte-for-byte compatible with their archived baselines. All collision, observer and phase-fixture checks still apply. The canonical v08 delta targets v07; its private intermediate-study patch is not a public installation plan. See the dated ceremonial and void-realm reviews.


vaulted_sanctuary.py builds v09 over exact v08: six complete pointed galleries, full-depth clear openings, cathedral window tracery and tonal feather cuts inside the existing floor inlays. It preserves the full playable safety contract and all phase fixtures. Its canonical delta targets v08. Native review found and corrected old wall layers inside the new openings; the depth regression and native sample checks are retained in the dated vaulted review.

`processional_sanctuary.py` builds v10 over exact v09: coherent approach paving, outward light piers, layered gate mouldings and a backed rift window in place of the older gold crest. It preserves guard columns, the observer structure, gate tower cores and all 35 foyer fall-return candidates. Its canonical delta targets v09; the source does not configure production warps or enable events. See the dated processional review for native route and edge evidence.
