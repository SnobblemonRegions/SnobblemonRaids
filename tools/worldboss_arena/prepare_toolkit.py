"""Install only the reviewed local subset of the user-supplied worldgen ZIP."""
import argparse,hashlib,json,zipfile
from pathlib import Path

FILES={
    'README.txt':'c672afef0dc47a9f69d4e6f0e93e3d500577a57d2cecf2bdd29e6263830c8f8e',
    'tools/dungeonkit/kit.py':'93029a62c7c6dadece32b546517ab6c017964e2d5498a3554b106ad243047bca',
    'tools/nbt.py':'4f24103d9d64ecbf635272cb67cdd94e9c5a8f4d8442ad9cec2b6fcb8be3bf8f',
    'tools/preview.py':'06b851342454f6f71078f8805841c61b4d7cb7d377e1967de321fd2304d1b674',
    'tools/render3d.py':'e6b8216f5b4734de5c3f0580ec669825778f11609ce66a527ae7576c17765de9',
}

def main():
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('archive',type=Path);args=parser.parse_args()
    data=args.archive.read_bytes()
    if hashlib.sha256(data).hexdigest()!='a9dd7cbe558b36d0d4a0b0de08001660b77c96d02a25d2dbf13fb73768d49026':
        raise SystemExit('Archive differs from the reviewed user-supplied toolkit; inspect it before updating hashes.')
    payloads={}
    with zipfile.ZipFile(args.archive) as archive:
        for source,expected in FILES.items():
            payload=archive.read('ascension-worldgen-tools/'+source)
            if hashlib.sha256(payload).hexdigest()!=expected:raise SystemExit('Source hash mismatch: '+source)
            payloads[Path(source).name]=payload
    target=Path(__file__).resolve().parent/'vendor';target.mkdir(exist_ok=True)
    for name,payload in payloads.items():(target/name).write_bytes(payload)
    (target/'provenance.json').write_text(json.dumps(dict(archive=args.archive.name,
        sha256=hashlib.sha256(data).hexdigest(),files=[dict(source=k,sha256=v) for k,v in FILES.items()],
        usage='Unmodified user-supplied subset; distribution license not established; local design tooling only.'),indent=2)+'\n')
    print('PASS: five reviewed toolkit files installed locally; no archive drivers executed.')

if __name__=='__main__':main()
