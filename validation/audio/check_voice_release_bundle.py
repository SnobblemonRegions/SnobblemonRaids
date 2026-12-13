#!/usr/bin/env python3
"""Read-only exact-core/generated-Polymer voice consistency check, not release approval.

Use a catalogue exported from this exact core runtime. Run the existing source
voice decoder/Gradle checks separately; metadata and matching bytes cannot prove
an intelligible performance, documented rights or successful native delivery.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import zipfile


NAMESPACE = 'assets/cobbleraids_worldboss/'


def require(condition, message):
    if not condition:
        raise ValueError(message)


def parse_json(raw):
    def unique(pairs):
        result = {}
        for key, value in pairs:
            require(key not in result, 'Duplicate JSON key: ' + key)
            result[key] = value
        return result
    return json.loads(raw, object_pairs_hook=unique)


def read_entry(archive, name, maximum):
    try:
        info = archive.getinfo(name)
    except KeyError as missing:
        raise ValueError('Missing bundle/core entry: ' + name) from missing
    require(info.file_size <= maximum, 'Oversize entry: ' + name)
    with archive.open(info) as stream:
        raw = stream.read(maximum + 1)
    require(len(raw) <= maximum, 'Oversize decoded entry: ' + name)
    return raw


def file_hash(path):
    with Path(path).open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def check_bundle(core, pack, catalogue):
    core_hash, pack_hash = file_hash(core), file_hash(pack)
    catalogue_bytes = Path(catalogue).read_bytes()
    scripts = parse_json(catalogue_bytes.decode('utf-8-sig'))
    require(isinstance(scripts, list), 'Catalogue must be an array from the exact core runtime')
    by_id = {}
    for script in scripts:
        require(script['id'] not in by_id, 'Duplicate catalogue script')
        by_id[script['id']] = script
    expected_aliases, expected_files, checked = {}, set(), []
    with zipfile.ZipFile(core) as source, zipfile.ZipFile(pack) as bundle:
        for archive in (source, bundle):
            names = archive.namelist()
            require(len(names) == len(set(names)), 'Duplicate ZIP entry')
        manifest_bytes = read_entry(source, 'worldboss_voice/manifest.json', 256 * 1024)
        manifest = parse_json(manifest_bytes)
        require(type(manifest['version']) is int and manifest['version'] == 1, 'Unknown voice manifest version')
        rows = manifest['recordings']
        require(isinstance(rows, list) and rows, 'Release voice registry is empty; recorded release remains blocked')
        metadata = parse_json(read_entry(bundle, 'pack.mcmeta', 256 * 1024))
        require(type(metadata['pack']['pack_format']) is int and metadata['pack']['pack_format'] == 34, 'Expected Minecraft 1.21.1 pack format 34')
        sounds = parse_json(read_entry(bundle, NAMESPACE + 'sounds.json', 512 * 1024))
        seen = set()
        for row in rows:
            script_id = row['script']
            require(isinstance(script_id, str) and re.fullmatch(r'[a-z0-9_]{1,64}', script_id), 'Invalid script ID')
            require(script_id not in seen, 'Duplicate voice script')
            seen.add(script_id)
            require(script_id in by_id, 'Voice script absent from exact-runtime catalogue')
            script = by_id[script_id]
            fingerprint = row['script_sha256']
            require(isinstance(fingerprint, str) and re.fullmatch(r'[0-9a-f]{64}', fingerprint) and fingerprint == script['sha256'], 'Voice script fingerprint mismatch')
            duration = row['duration_ms']
            require(type(duration) is int and type(script['duration']) is int and 1 <= duration <= script['duration'] - 1000, 'Invalid voice duration or scene padding')
            require(row['redistribution_approved'] is True, 'Recording metadata is unapproved')
            for field in ('performer', 'license'):
                value = row[field]
                require(isinstance(value, str) and value.strip() and 'PENDING_' not in value.upper() and not value.strip().startswith('<'), 'Missing or placeholder rights/credit metadata')
            filename, checksum = row['file'], row['sha256']
            require(isinstance(filename, str) and re.fullmatch(r'worldboss/v1/[a-z0-9_]+\.ogg', filename), 'Invalid voice file path')
            require(isinstance(checksum, str) and re.fullmatch(r'[0-9a-f]{64}', checksum), 'Invalid audio checksum')
            audio = read_entry(source, 'worldboss_voice/' + filename, 4 * 1024 * 1024)
            require(len(audio) >= 32 and audio.startswith(b'OggS') and hashlib.sha256(audio).hexdigest() == checksum, 'Core audio header/hash mismatch')
            packed = read_entry(bundle, NAMESPACE + 'sounds/' + filename, 4 * 1024 * 1024)
            require(packed == audio, 'Generated pack audio differs from core recording')
            expected_files.add(filename)
            definition = {'sounds': [{'name': 'cobbleraids_worldboss:' + filename[:-4], 'stream': True}]}
            expected_aliases['voice/' + script_id] = definition
            expected_aliases['voice/' + script_id + '_' + fingerprint] = definition
            checked.append({'script': script_id, 'script_sha256': fingerprint, 'file': filename,
                            'sha256': checksum, 'duration_ms': duration})
        require(isinstance(sounds, dict) and set(sounds) == set(expected_aliases), 'Missing or stale voice aliases')
        # JSON comparison must retain types: Python dict equality equates True with 1.
        require(json.dumps(sounds, sort_keys=True) == json.dumps(expected_aliases, sort_keys=True), 'Voice alias definition differs from registry')
        for archive, prefix in ((source, 'worldboss_voice/'), (bundle, NAMESPACE + 'sounds/')):
            files = {name[len(prefix):] for name in archive.namelist() if name.startswith(prefix) and name.endswith('.ogg')}
            require(files == expected_files, 'Missing or unreferenced voice audio assets')
    require(file_hash(core) == core_hash and file_hash(pack) == pack_hash, 'Core or pack changed during preflight; rerun on stopped immutable artifacts')
    return {'bundle_matches_core': True, 'release_approved': False, 'audio_decoded': False,
            'scope': 'Archive/metadata consistency only; catalogue must come from this exact core runtime',
            'core_sha256': core_hash, 'pack_sha256': pack_hash,
            'catalogue_sha256': hashlib.sha256(catalogue_bytes).hexdigest(),
            'manifest_sha256': hashlib.sha256(manifest_bytes).hexdigest(),
            'recordings': len(checked), 'aliases': len(expected_aliases), 'voice_assets': checked,
            'remaining': ['source audio decoding and exact-script Gradle checks', 'documented rights and performer credit review',
                          'listening and subtitle timing', 'native acceptance of this exact pack hash', 'production readiness']}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('core', 'pack', 'catalogue'):
        parser.add_argument('--' + name, type=Path, required=True)
    parser.add_argument('--report', type=Path, help='Optional new JSON file; existing files are never overwritten')
    args = parser.parse_args()
    try:
        result = check_bundle(args.core, args.pack, args.catalogue)
        text = json.dumps(result, indent=2) + '\n'
        if args.report:
            with args.report.open('x', encoding='utf-8') as stream:
                stream.write(text)
        print(text, end='')
    except (OSError, ValueError, KeyError, TypeError, zipfile.BadZipFile) as failure:
        parser.exit(1, 'Voice bundle preflight blocked: ' + str(failure) + '\n')


if __name__ == '__main__':
    main()
