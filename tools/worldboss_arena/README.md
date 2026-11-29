# Sundering Sanctuary geometry tools

These are offline arena geometry authors, not a production installer. Python 3.12, NumPy and Pillow were used. The plan renderer currently uses Windows fonts. No Minecraft dependency is needed to generate the grid/schematics.

The user-supplied `ascension-worldgen-tools.zip` is intentionally absent. Its distribution license has not been established. Install the reviewed subset locally with:

```powershell
python tools/worldboss_arena/prepare_toolkit.py D:/Downloads/ascension-worldgen-tools.zip
python tools/worldboss_arena/build_sanctuary.py
python tools/worldboss_arena/finish_sample.py
python tools/worldboss_arena/finish_architecture.py
python -m unittest discover -s tools/worldboss_arena -p test_native_plan.py
```

The installer checks the supplied archive and each source hash, copies five explicitly named files into ignored `vendor/`, and executes no archive code. Keep that subset local.

The base and authored generators validate the full court's support, eight-block clearance and fifty disjoint study envelopes. This packing witness is not fifty-player runtime certification. The authored generator requires the preceding v02 schematic and writes a delta **against v02**, including air removals. Do not apply that delta to arbitrary worlds. It is anchored to the disposable rehearsal coordinates (1024,128,1024), not a chosen production location.

The Sponge v3 export includes air in its 249×88×249 volume. It can erase existing builds if pasted without checking importer settings. Back up and inspect in a disposable world first. World-only schematic/backups do not form a paired economic recovery set.

See `docs/worldboss-arena/2026-11-28/AUTHORED-PHASE-REVIEW-2026-11-29.md` for actual native evidence and remaining gates. Runtime-only rehearsal/capture adapters remain in the outer local workspace; they depend on that owned installation and are not portable public server tooling.
