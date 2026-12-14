"""Private generated-tone packaging checks; VOICE_FFMPEG enables real Vorbis integration."""
import hashlib
import json
import os
from pathlib import Path
import tempfile
import unittest
import zipfile

from build_voice_registry_fixture import build_fixture

SCRIPT = {'id': 'distortion_entrance_first_v2', 'sha256': 'b' * 64, 'duration': 14000}


class RegistryFixtureTest(unittest.TestCase):
    def inputs(self, root, recordings=None):
        jar = root / 'shipping.jar'
        with zipfile.ZipFile(jar, 'w') as z:
            z.writestr('com/cobbleraids/worldboss/WorldBossVoicePack.class', b'unchanged-bytecode-fixture')
            z.writestr('worldboss_voice/', b'')
            z.writestr('worldboss_voice/manifest.json', json.dumps({'version': 1, 'recordings': recordings or []}))
        catalogue = root / 'catalogue.json'
        catalogue.write_text(json.dumps([SCRIPT]), encoding='utf-8')
        return jar, catalogue

    def test_existing_output_and_populated_release_inputs_are_never_overwritten(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            jar, catalogue = self.inputs(root)
            output = root / 'existing'
            output.mkdir()
            sentinel = output / 'keep.txt'
            sentinel.write_text('preserve')
            with self.assertRaises(FileExistsError):
                build_fixture(jar, catalogue, output, SCRIPT['id'], 'unused-encoder')
            self.assertEqual('preserve', sentinel.read_text())
            jar, catalogue = self.inputs(root, [{'script': 'already-approved'}])
            with self.assertRaisesRegex(ValueError, 'empty'):
                build_fixture(jar, catalogue, root / 'private', SCRIPT['id'], 'unused-encoder')
            self.assertFalse((root / 'private').exists())

    def test_ambiguous_catalogue_and_unsafe_script_fail_before_output(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            jar, catalogue = self.inputs(root)
            catalogue.write_text(json.dumps([SCRIPT, SCRIPT]), encoding='utf-8')
            with self.assertRaisesRegex(ValueError, 'unique'):
                build_fixture(jar, catalogue, root / 'private', SCRIPT['id'], 'unused-encoder')
            catalogue.write_text(json.dumps([SCRIPT]), encoding='utf-8')
            with self.assertRaisesRegex(ValueError, 'script'):
                build_fixture(jar, catalogue, root / 'private', '../escape', 'unused-encoder')
            self.assertFalse((root / 'private').exists())

    @unittest.skipUnless(os.environ.get('VOICE_FFMPEG'), 'Set VOICE_FFMPEG for real Vorbis fixture generation')
    def test_real_tone_fixture_preserves_shipping_jar_and_every_nonvoice_entry(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            jar, catalogue = self.inputs(root)
            original = jar.read_bytes()
            audit = build_fixture(jar, catalogue, root / 'private', SCRIPT['id'], os.environ['VOICE_FFMPEG'])
            self.assertEqual(original, jar.read_bytes())
            with zipfile.ZipFile(root / 'private/core-registry-fixture.jar') as z:
                self.assertEqual(b'unchanged-bytecode-fixture', z.read('com/cobbleraids/worldboss/WorldBossVoicePack.class'))
                manifest = json.loads(z.read('worldboss_voice/manifest.json'))
                row = manifest['recordings'][0]
                audio = z.read('worldboss_voice/' + row['file'])
                self.assertTrue(audio.startswith(b'OggS'))
                self.assertEqual(hashlib.sha256(audio).hexdigest(), row['sha256'])
                self.assertIn('synthetic', row['performer'].lower())
                self.assertIn('QA', row['license'])
                self.assertEqual(SCRIPT['sha256'], row['script_sha256'])
                self.assertEqual(3000, row['duration_ms'])
            self.assertFalse(audit['release_approved'])
            self.assertTrue(audit['nonvoice_entries_unchanged'])
            self.assertEqual(1, audit['synthetic_recordings'])


if __name__ == '__main__':
    unittest.main()
