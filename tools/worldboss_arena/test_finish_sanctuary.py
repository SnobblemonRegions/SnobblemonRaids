"""Finished geometry must keep the actual gameplay and phase fixtures intact."""
import unittest
import finish_sanctuary as finish
import build_sanctuary as base
import finish_architecture as previous

class FinishSanctuaryTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):cls.d,cls.before=finish.build()
    def test_ward_walk_and_observer_stands_stay_clear(self):finish.validate(self.d)
    def test_phase_panes_and_permanent_backings_are_preserved(self):
        for s in previous.sockets():
            for x,z in [(s['x'],s['z']),(s['backingX'],s['backingZ'])]:
                point=(base.FEET+s['y'],base.C+z,base.C+x)
                self.assertEqual(self.d.a[point],self.before[point])
    def test_fighting_court_changes_are_flush_and_do_not_remove_support(self):
        import numpy as np
        xs=np.arange(base.SIZE)[None,:]-base.C;zs=np.arange(base.SIZE)[:,None]-base.C
        court=xs*xs+zs*zs<=70**2
        self.assertTrue((self.d.a[base.FLOOR][court]!=0).all())
        self.assertTrue((self.d.a[base.FEET:base.FEET+8][:,court]==0).all())
    def test_arrival_reveal_retains_broad_level_path_and_headroom(self):
        for z in range(74,120):
            for x in range(-5,6):
                self.assertNotEqual('minecraft:air',self.d.get(base.C+x,base.FLOOR,base.C+z))
                for y in range(8):self.assertEqual('minecraft:air',self.d.get(base.C+x,base.FEET+y,base.C+z))
    def test_rear_arcade_has_continuous_ground_courses_and_foundations(self):
        import math
        for z in range(-112,113):
            for x in range(-112,113):
                r=math.hypot(x,z);degrees=math.degrees(math.atan2(z,x))
                if 108<=r<=111 and (-172<=degrees<30 or 143<=degrees<172):
                    for y in [-1,0,1]:self.assertNotEqual('minecraft:air',self.d.get(base.C+x,base.FEET+y,base.C+z))

if __name__=='__main__':unittest.main()
