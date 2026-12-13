#!/usr/bin/env python3
"""Build a PRIVATE QA core copy with one generated tone, never a recorded performance.

The shipping jar must have an empty voice manifest. Only voice resources change;
production classes and all other entries are preserved byte for byte. Install the
result only in an owned disposable loopback rehearsal, then restore its original jar.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess
import zipfile


MANIFEST = 'worldboss_voice/manifest.json'
VOICE_CLASS = 'com/cobbleraids/worldboss/WorldBossVoicePack.class'


def build_fixture(core, catalogue, output, script_id, ffmpeg):
    core, catalogue, output = Path(core).resolve(strict=True), Path(catalogue).resolve(strict=True), Path(output).resolve()
    if output.exists():
        raise FileExistsError('Private output directory must be new')
    if not re.fullmatch(r'[a-z0-9_]{1,64}', script_id):
        raise ValueError('Invalid script ID')
    rows = json.loads(catalogue.read_text(encoding='utf-8-sig'))
    matches = [row for row in rows if row['id'] == script_id]
    if len(matches) != 1:
        raise ValueError('Catalogue must contain one unique matching script')
    script = matches[0]
    if not re.fullmatch(r'[0-9a-f]{64}', script['sha256']) or type(script['duration']) is not int or script['duration'] < 4000:
        raise ValueError('Invalid script fingerprint or duration')
    with zipfile.ZipFile(core) as z:
        names = z.namelist()
        if len(names) != len(set(names)):
            raise ValueError('Duplicate core jar entries')
        entries = {name: z.read(name) for name in names}
    manifest = json.loads(entries[MANIFEST])
    if manifest != {'version': 1, 'recordings': []} or any(name.startswith('worldboss_voice/') and not name.endswith('/') and name != MANIFEST for name in entries):
        raise ValueError('Fixture requires an empty shipping voice registry')
    if VOICE_CLASS not in entries:
        raise ValueError('Missing voice registry class in core jar')
    if any(name.upper().startswith('META-INF/') and name.upper().endswith(('.SF', '.RSA', '.DSA', '.EC')) for name in entries):
        raise ValueError('Do not rewrite a signed core jar')
    encoded = subprocess.run([str(ffmpeg), '-hide_banner', '-loglevel', 'error', '-nostdin',
        '-f', 'lavfi', '-i', 'sine=frequency=523.25:sample_rate=48000:duration=3',
        '-af', 'volume=0.3,afade=t=in:d=0.15,afade=t=out:st=2.7:d=0.3',
        '-ac', '1', '-c:a', 'libvorbis', '-q:a', '4', '-f', 'ogg', 'pipe:1'],
        capture_output=True, check=True, timeout=30).stdout
    if not encoded.startswith(b'OggS') or not 32 <= len(encoded) <= 4 * 1024 * 1024:
        raise ValueError('Invalid generated Vorbis fixture')
    decoded = subprocess.run([str(ffmpeg), '-hide_banner', '-loglevel', 'error', '-nostdin',
        '-i', 'pipe:0', '-map', '0:a:0', '-ac', '1', '-ar', '48000', '-f', 's16le', 'pipe:1'],
        input=encoded, capture_output=True, check=True, timeout=30)
    duration = len(decoded.stdout) / 96
    if decoded.stderr.strip() or abs(duration - 3000) > 100:
        raise ValueError('Generated fixture failed decoding/duration check')
    audio_hash = hashlib.sha256(encoded).hexdigest()
    row = {'script': script_id, 'script_sha256': script['sha256'], 'file': 'worldboss/v1/synthetic_qa_tone.ogg',
        'sha256': audio_hash, 'duration_ms': 3000, 'performer': 'Synthetic mathematical tone; no voice actor',
        'license': 'Original generated sine tone for private QA only; not a dialogue performance or release approval',
        'redistribution_approved': True}
    resources = {MANIFEST: (json.dumps({'version': 1, 'recordings': [row]}, indent=2) + '\n').encode(),
        'worldboss_voice/' + row['file']: encoded}
    audit = {'scope': 'PRIVATE synthetic-tone registry callback fixture, not recorded dialogue',
        'release_approved': False, 'synthetic_recordings': 1, 'manifest_entry': row,
        'decoded_duration_ms': duration, 'source_core_sha256': hashlib.sha256(core.read_bytes()).hexdigest(),
        'nonvoice_entries_unchanged': True, 'changed_entries': sorted(resources)}
    output.mkdir(parents=True, exist_ok=False)
    target = output / 'core-registry-fixture.jar'
    with zipfile.ZipFile(target, 'w', zipfile.ZIP_DEFLATED) as z:
        for name, data in entries.items():
            z.writestr(name, resources.get(name, data))
        z.writestr('worldboss_voice/' + row['file'], encoded)
    with zipfile.ZipFile(target) as z:
        assert z.testzip() is None
        assert all(z.read(name) == data for name, data in entries.items() if name != MANIFEST)
    audit['fixture_core_sha256'] = hashlib.sha256(target.read_bytes()).hexdigest()
    (output / 'fixture-audit.json').write_text(json.dumps(audit, indent=2) + '\n', encoding='utf-8')
    (output / 'README.txt').write_text('PRIVATE QA ONLY. This jar replaces dialogue with a generated tone.\nNever deploy or publish it. Restore the original rehearsal jar after testing.\n', encoding='utf-8')
    return audit


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('core', 'catalogue', 'output', 'ffmpeg'):
        parser.add_argument('--' + name, required=True, type=Path)
    parser.add_argument('--script', default='distortion_entrance_first_v2')
    args = parser.parse_args()
    audit = build_fixture(args.core, args.catalogue, args.output, args.script, args.ffmpeg)
    print(json.dumps(audit, indent=2))


if __name__ == '__main__':
    main()
