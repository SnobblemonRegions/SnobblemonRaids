"""Decode/export integration checks. Set VOICE_FFMPEG to a Rubber Band-enabled binary."""
import hashlib
import os
from pathlib import Path
import struct
import tempfile
import unittest
import wave

from render_worldboss_voice import render


@unittest.skipUnless(os.environ.get('VOICE_FFMPEG'), 'Set VOICE_FFMPEG for real decoder/export tests')
class VoiceExportTest(unittest.TestCase):
    def test_wav_export_keeps_source_and_uses_distinct_temporary_paths(self):
        with tempfile.TemporaryDirectory(prefix='giratina-voice-test-') as directory:
            root = Path(directory).resolve()
            source = root / 'source.wav'
            with wave.open(str(source), 'wb') as audio:
                audio.setnchannels(1)
                audio.setsampwidth(2)
                audio.setframerate(16000)
                import math
                audio.writeframes(b''.join(struct.pack('<h', int(4000 * math.sin(i * 0.17))) for i in range(16000)))
            original = hashlib.sha256(source.read_bytes()).hexdigest()
            output = root / 'candidate.wav'
            receipt = render(source, output, 'feminine', os.environ['VOICE_FFMPEG'])
            with wave.open(str(output), 'rb') as result:
                self.assertEqual(48000, result.getframerate())
                self.assertEqual(2, result.getnchannels())
                self.assertGreater(result.getnframes(), 48000)
            self.assertEqual(original, hashlib.sha256(source.read_bytes()).hexdigest())
            self.assertFalse(receipt['production_approved'])
            self.assertFalse(list(root.glob('.voice-*')))
            held = root / 'too-long.wav'
            with self.assertRaisesRegex(ValueError, 'beyond'):
                render(source, held, 'feminine', os.environ['VOICE_FFMPEG'], 0.1)
            self.assertFalse(held.exists())
            self.assertFalse(list(root.glob('.voice-*')))

    def test_receipt_path_cannot_overwrite_a_source_with_an_unusual_extension(self):
        with tempfile.TemporaryDirectory(prefix='giratina-receipt-test-') as directory:
            root = Path(directory).resolve()
            source = root / 'candidate.ogg.receipt.json'
            with wave.open(str(source), 'wb') as audio:
                audio.setnchannels(1)
                audio.setsampwidth(2)
                audio.setframerate(16000)
                import math
                audio.writeframes(b''.join(struct.pack('<h', int(4000 * math.sin(i * 0.17))) for i in range(16000)))
            original = source.read_bytes()
            with self.assertRaisesRegex(ValueError, 'receipt'):
                render(source, root / 'candidate.ogg', 'feminine', os.environ['VOICE_FFMPEG'])
            self.assertEqual(original, source.read_bytes())
            self.assertFalse((root / 'candidate.ogg').exists())


if __name__ == '__main__':
    unittest.main()
