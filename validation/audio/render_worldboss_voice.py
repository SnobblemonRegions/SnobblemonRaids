"""Offline Giratina audition renderer; never modifies the shipping voice manifest."""
from __future__ import annotations
import argparse
import hashlib
import json
import math
import os
from pathlib import Path
import shutil
import subprocess
import uuid
import wave


def render(source: Path, output: Path, preset_name: str, ffmpeg: str, max_seconds: float | None = None) -> dict:
    source = source.resolve(strict=True)
    output = output.resolve()
    if source == output:
        raise ValueError('Source and output must differ')
    receipt_target = output.with_suffix(output.suffix + '.receipt.json').resolve()
    if source == receipt_target:
        raise ValueError('Source and receipt output must differ')
    if output.suffix.lower() not in {'.wav', '.mp3', '.ogg'}:
        raise ValueError('Output must be WAV, MP3 or Ogg/Vorbis')
    if max_seconds is not None and (not math.isfinite(max_seconds) or max_seconds <= 0):
        raise ValueError('Maximum duration must be positive and finite')
    manifest = json.loads(Path(__file__).with_name('worldboss_voice_presets.json').read_text())
    if preset_name not in manifest['presets']:
        raise ValueError('Unknown voice preset')
    preset = manifest['presets'][preset_name]
    graph = preset['filter_graph']
    output.parent.mkdir(parents=True, exist_ok=True)
    # Explicit temporary files remain inside the resolved output parent. No directory deletion.
    token = uuid.uuid4().hex
    scratch = output.parent / ('.voice-' + token + '-master.wav')
    encoded = output.parent / ('.voice-' + token + '-encoded' + output.suffix)
    receipt_tmp = output.parent / ('.voice-' + token + '.json')
    codec = {'.wav': ['-c:a', 'pcm_s16le'], '.mp3': ['-c:a', 'libmp3lame', '-b:a', '192k'], '.ogg': ['-c:a', 'libvorbis', '-q:a', '6']}[output.suffix.lower()]
    def run(args: list[str]) -> subprocess.CompletedProcess:
        result = subprocess.run([ffmpeg, '-hide_banner', '-nostdin', *args], capture_output=True, text=True, timeout=120)
        if result.returncode:
            raise ValueError('FFmpeg rejected audio processing: ' + result.stderr[-1600:])
        return result
    try:
        run(['-y', '-loglevel', 'error', '-i', str(source), '-filter_complex', graph, '-map', '[out]', '-c:a', 'pcm_s16le', str(scratch)])
        with wave.open(str(scratch), 'rb') as audio:
            duration = audio.getnframes() / audio.getframerate()
            channels, rate, frames = audio.getnchannels(), audio.getframerate(), audio.getnframes()
        if frames == 0 or rate != 48000 or channels != 2:
            raise ValueError('Invalid decoded audition format')
        if max_seconds is not None and duration > max_seconds:
            raise ValueError(f'Take is {duration:.3f}s, beyond {max_seconds:.3f}s budget; no truncation or tempo change applied')
        run(['-y', '-loglevel', 'error', '-i', str(scratch), *codec, str(encoded)])
        # Measure the encoded deliverable, including lossy-codec peak overshoot.
        check = run(['-i', str(encoded), '-af', 'loudnorm=I=-18:TP=-1.5:LRA=9:print_format=json', '-f', 'null', '-'])
        start, end = check.stderr.rfind('{'), check.stderr.rfind('}')
        stats = json.loads(check.stderr[start:end + 1])
        peak = float(stats['input_tp'])
        if not math.isfinite(peak) or peak > -1:
            raise ValueError(f'Encoded true peak {peak} dBTP exceeds -1 dBTP headroom')
        receipt = {
            'version': 1, 'preset': preset_name,
            'source_sha256': hashlib.sha256(source.read_bytes()).hexdigest(),
            'preset_sha256': hashlib.sha256(graph.encode()).hexdigest(),
            'output_sha256': hashlib.sha256(encoded.read_bytes()).hexdigest(),
            'decoded_master_frames': frames, 'decoded_master_duration_ms': round(duration * 1000),
            'sample_rate': rate, 'channels': channels, 'encoded_loudness': stats,
            'production_approved': False,
            'remaining': ['listening review', 'phrase/subtitle alignment', 'redistribution evidence', 'native playback verification'],
        }
        receipt_tmp.write_text(json.dumps(receipt, indent=2) + '\n', encoding='utf-8')
        os.replace(encoded, output)
        os.replace(receipt_tmp, receipt_target)
        return receipt
    finally:
        for path in (scratch, encoded, receipt_tmp):
            path.unlink(missing_ok=True)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--input', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--preset', choices=['feminine', 'monster'], default='feminine')
    parser.add_argument('--ffmpeg', default=shutil.which('ffmpeg'))
    parser.add_argument('--max-seconds', type=float)
    args = parser.parse_args()
    if not args.ffmpeg:
        parser.error('Provide --ffmpeg; an existing Rubber Band-enabled FFmpeg build is required')
    try:
        result = render(args.input, args.output, args.preset, args.ffmpeg, args.max_seconds)
    except (OSError, ValueError, subprocess.TimeoutExpired) as error:
        parser.exit(1, str(error) + '\n')
    print(json.dumps(result, indent=2))


if __name__ == '__main__':
    main()
