import unittest,json,re
from pathlib import Path
class EntranceArchitectureTest(unittest.TestCase):
 def test_every_authored_socket_and_face_is_retained_in_the_client_track(self):
  core=Path(__file__).resolve().parents[2]
  authored=json.loads((core/'docs/worldboss-arena/2026-11-28/phase-light-sockets.json').read_text())
  text=(core/'radar-client/src/main/java/com/cobbleraids/veilclient/EntranceArchitecture.java').read_text()
  actual=[tuple(map(int,m)) for m in re.findall(r'new Socket\((-?\d+),(-?\d+),(-?\d+),(-?\d+),(-?\d+),(\d+)\)',text)]
  expected=[(p['x'],p['y'],p['z'],p['x']-p['backingX'],p['z']-p['backingZ'],min(i//18,5)) for i,p in enumerate(authored)]
  self.assertEqual(expected,actual)
  self.assertEqual(126,len(actual))
if __name__=='__main__':unittest.main()
