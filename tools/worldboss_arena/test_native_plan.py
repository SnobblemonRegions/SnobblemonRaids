"""Geometry/import regressions for the disposable sanctuary rehearsal."""
import json, math, unittest
from pathlib import Path
import numpy as np
import build_sanctuary as design

class NativePlanTest(unittest.TestCase):
    def test_observer_front_upper_rail_preserves_the_eye_level_view(self):
        d,_=design.make()
        self.assertEqual(d.get(design.C-77,design.FEET+6,design.C),'minecraft:glass')

    def test_observer_marker_satisfies_native_arrival_band(self):
        manifest=json.loads((design.OUT/'arena-manifest.json').read_text())
        distance=math.sqrt(sum(v*v for v in manifest['observer']))
        self.assertGreater(distance,76)
        self.assertLessEqual(distance,86,'native observer arrivals stop at radius R+12')

    def test_twenty_five_observer_stands_have_support_clearance_and_audience_membership(self):
        d,_=design.make()
        for x in [-87,-85,-83,-81,-79]:
            for z in [-12,-6,0,6,12]:
                self.assertLessEqual(math.sqrt(x*x+z*z+25),90)
                self.assertFalse(design.kit.is_air(d.get(design.C+x,design.FEET+4,design.C+z)))
                self.assertTrue(all(design.kit.is_air(d.get(design.C+x,y,design.C+z)) for y in [design.FEET+5,design.FEET+6]))

    def test_cuboids_reconstruct_all_solid_cells_without_overpaint(self):
        from native_import import cuboids
        grid=np.array([[[0,1,1],[2,1,1]],[[0,1,1],[2,0,0]]],dtype=np.int32)
        restored=np.zeros_like(grid)
        for x1,y1,z1,x2,y2,z2,value in cuboids(grid):
            region=restored[y1:y2+1,z1:z2+1,x1:x2+1]
            self.assertTrue((region==0).all());region[:]=value
        np.testing.assert_array_equal(restored,grid)

if __name__=='__main__':unittest.main()
