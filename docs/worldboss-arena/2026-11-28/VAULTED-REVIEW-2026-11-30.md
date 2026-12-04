# Vaulted sanctuary v09

This pass develops v08's arena at player eye level. Six rear wall spans are rebuilt as complete pointed galleries, with layered stone reveals, corner pilasters, projecting cornices and small violet spandrel accents. The cathedral's four lower windows gain recessed amber/violet tracery and mullions; a small relief sits above its rose window. Tonal feather cuts enrich the six floor lancets while leaving the open fields quiet enough for the Distortion Veil.

All changes are static schematic geometry. This pass adds no server tick handlers, particle systems, entities or gameplay rules. The floor stays flush. The cathedral approach remains clear, and the phase fixtures, complete physical guards and observer structure are preserved.

## Native review correction

The first gallery capture revealed old curved-wall surfaces hanging behind the new arch plane. A regression test failed on a retained deepslate block at gallery angle -158, radial position 108, local width 6, height 8. The generator now clears the entire opening through the older wall layers before constructing its new reveal. Native block checks cover that full depth. The first study's gallery screenshots are not final evidence.

## Artifacts

- Final export: `sundering-sanctuary-vaulted-v09.schem`, Sponge v3, 249 × 88 × 249.
- Boss standing point: `(124,17,124)` relative to the minimum corner.
- SHA-256: `ab7b7a128dc5ce94311c8599d432f2f425787185bcc9b2422f42c293b174dccb`.
- Canonical delta: `vaulted-v09-commands.json`, targeting exact ceremonial v08. Its 1,745 bounded fills reconstruct 7,052 changed voxels, including air removals.
- The owned private realm received a 1,726-fill study followed by a separately baseline-checked 61-fill correction. Those private intermediate plans are excluded from the retained public source package.

## Validation

- 32 offline tests passed, including full-depth arch openings, support/headroom, closed guards, ward routes, cathedral clearance and unchanged observer geometry.
- Native geometry/arrival preflight: ready. CRC-checked world backups preceded both private geometry applications.
- 1,329 native block checks passed across gallery openings, foundations, heads, cathedral tracery, relief and light backings.
- Both native 16-block ward walks passed; all 126 authoritative phase panes and their 126 permanent backings were checked.
- The prior v08 16-attempt sprint/jump test is retained as evidence for the guards. This pass additionally proves those guard blocks and the entire observer structure unchanged; it does not present the earlier movement test as a new v09 run.
- Final framebuffer captures retain camera dimension, position and angles, matched twice before acceptance. They are stored with the machine-readable checks in `native/vaulted-v09/`.

Only the owned disposable loopback rehearsal was changed. Production installation, final artistic acceptance and the existing release/performance gates remain open. No commit or push was made.
