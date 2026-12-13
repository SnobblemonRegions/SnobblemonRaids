"""Structural release-bundle checks; audio decoding and listening are separate gates."""
import hashlib
import json
from pathlib import Path
import tempfile
import unittest
import warnings
from unittest import mock
import check_voice_release_bundle as checker
import zipfile

from check_voice_release_bundle import check_bundle

SCRIPT = 'distortion_entrance_first_v2'
FINGERPRINT = 'b' * 64
AUDIO = b'OggS' + b'structural fixture, not decodable audio' * 2
FILE = 'worldboss/v1/fixture.ogg'
LEGACY = 'voice/' + SCRIPT
HASHED = LEGACY + '_' + FINGERPRINT


class ReleaseBundleTest(unittest.TestCase):
    def files(self, root, change_row=None, change_sounds=None, extra=None):
        row = {'script': SCRIPT, 'script_sha256': FINGERPRINT, 'file': FILE,
               'sha256': hashlib.sha256(AUDIO).hexdigest(), 'duration_ms': 3000,
               'performer': 'Original synthetic QA tone', 'license': 'Synthetic fixture only',
               'redistribution_approved': True}
        if change_row:
            row.update(change_row)
        definition = {'sounds': [{'name': 'cobbleraids_worldboss:' + FILE[:-4], 'stream': True}]}
        sounds = {LEGACY: definition, HASHED: definition}
        if change_sounds:
            change_sounds(sounds)
        core, pack, catalogue = root / 'core.jar', root / 'pack.zip', root / 'catalogue.json'
        with zipfile.ZipFile(core, 'w') as z:
            z.writestr('worldboss_voice/manifest.json', json.dumps({'version': 1, 'recordings': [row]}))
            z.writestr('worldboss_voice/' + FILE, AUDIO)
        with zipfile.ZipFile(pack, 'w') as z:
            z.writestr('pack.mcmeta', json.dumps({'pack': {'pack_format': 34, 'description': 'QA'}}))
            z.writestr('assets/cobbleraids_worldboss/sounds.json', json.dumps(sounds))
            z.writestr('assets/cobbleraids_worldboss/sounds/' + FILE, AUDIO)
            if extra:
                for name, value in extra.items():
                    z.writestr(name, value)
        catalogue.write_text(json.dumps([{'id': SCRIPT, 'sha256': FINGERPRINT, 'duration': 14000}]), encoding='utf-8')
        return core, pack, catalogue

    def test_exact_match_is_a_technical_receipt_and_never_release_approval(self):
        with tempfile.TemporaryDirectory() as tmp:
            paths = self.files(Path(tmp))
            original = [p.read_bytes() for p in paths]
            report = check_bundle(*paths)
            self.assertTrue(report['bundle_matches_core'])
            self.assertFalse(report['release_approved'])
            self.assertFalse(report['audio_decoded'])
            self.assertEqual(1, report['recordings'])
            self.assertEqual(2, report['aliases'])
            self.assertEqual(hashlib.sha256(paths[1].read_bytes()).hexdigest(), report['pack_sha256'])
            self.assertEqual(original, [p.read_bytes() for p in paths])

    def test_empty_release_registry_is_explicitly_blocked(self):
        with tempfile.TemporaryDirectory() as tmp:
            core, pack, catalogue = self.files(Path(tmp))
            with zipfile.ZipFile(core, 'w') as z:
                z.writestr('worldboss_voice/manifest.json', '{"version":1,"recordings":[]}')
            with self.assertRaisesRegex(ValueError, 'empty'):
                check_bundle(core, pack, catalogue)

    def test_changed_audio_and_missing_alias_and_retargeted_stream_fail(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            core, pack, catalogue = self.files(root)
            with zipfile.ZipFile(pack) as z:
                assets = {n: z.read(n) for n in z.namelist()}
            assets['assets/cobbleraids_worldboss/sounds/' + FILE] = b'OggS altered'
            with zipfile.ZipFile(pack, 'w') as z:
                for name, value in assets.items():
                    z.writestr(name, value)
            with self.assertRaisesRegex(ValueError, 'audio'):
                check_bundle(core, pack, catalogue)
            paths = self.files(root, change_sounds=lambda sounds: sounds.pop(HASHED))
            with self.assertRaisesRegex(ValueError, 'aliases'):
                check_bundle(*paths)
            paths = self.files(root, change_sounds=lambda sounds: sounds.update({HASHED: {'sounds': [{'name': 'other:wrong', 'stream': False}]}}))
            with self.assertRaisesRegex(ValueError, 'definition'):
                check_bundle(*paths)

    def test_streaming_flag_must_be_boolean_true_rather_than_numeric_one(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for numeric in (1, 1.0):
                definition = {'sounds': [{'name': 'cobbleraids_worldboss:' + FILE[:-4], 'stream': numeric}]}
                paths = self.files(root, change_sounds=lambda sounds: sounds.update({HASHED: definition}))
                with self.subTest(numeric=numeric), self.assertRaisesRegex(ValueError, 'definition'):
                    check_bundle(*paths)

    def test_unapproved_placeholder_mismatched_script_and_duration_fail(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for change in [{'redistribution_approved': False}, {'performer': 'PENDING_USER_CREDIT'},
                           {'license': 'PENDING_DOCUMENTED_RELEASE_EVIDENCE'}, {'script_sha256': 'c' * 64},
                           {'duration_ms': 14000}, {'duration_ms': True}, {'file': '../bad.ogg'}]:
                with self.subTest(change=change), self.assertRaises(ValueError):
                    check_bundle(*self.files(root, change_row=change))

    def test_pack_changed_during_preflight_cannot_receive_a_matching_receipt(self):
        with tempfile.TemporaryDirectory() as tmp:
            core, pack, catalogue = self.files(Path(tmp))
            original_read = checker.read_entry
            changed = False
            def mutate_after_metadata(archive, name, maximum):
                nonlocal changed
                data = original_read(archive, name, maximum)
                if name == 'pack.mcmeta' and not changed:
                    changed = True
                    with zipfile.ZipFile(pack, 'a') as writer:
                        writer.comment = b'Changed while validation was running'
                return data
            with mock.patch.object(checker, 'read_entry', side_effect=mutate_after_metadata):
                with self.assertRaisesRegex(ValueError, 'changed'):
                    check_bundle(core, pack, catalogue)

    def test_stale_audio_and_duplicate_zip_or_json_entries_fail(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            paths = self.files(root, extra={'assets/cobbleraids_worldboss/sounds/worldboss/v1/stale.ogg': AUDIO})
            with self.assertRaisesRegex(ValueError, 'unreferenced'):
                check_bundle(*paths)
            core, pack, catalogue = self.files(root)
            with warnings.catch_warnings():
                warnings.simplefilter('ignore', UserWarning)
                with zipfile.ZipFile(pack, 'a') as z:
                    z.writestr('assets/cobbleraids_worldboss/sounds.json', '{}')
            with self.assertRaisesRegex(ValueError, 'Duplicate'):
                check_bundle(core, pack, catalogue)
            core, pack, catalogue = self.files(root)
            with zipfile.ZipFile(core, 'w') as z:
                z.writestr('worldboss_voice/manifest.json', '{"version":1,"version":1,"recordings":[]}')
            with self.assertRaisesRegex(ValueError, 'Duplicate'):
                check_bundle(core, pack, catalogue)


if __name__ == '__main__':
    unittest.main()
