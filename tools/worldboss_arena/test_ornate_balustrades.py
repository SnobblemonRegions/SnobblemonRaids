import unittest
import numpy as np
import ornate_balustrades as ornate
import fall_safe_sanctuary as safe
import finish_sanctuary as detail
import build_sanctuary as base

class OrnateBalustradeTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):cls.d,cls.before=ornate.build()
    def test_sculpted_shell_preserves_full_collision_and_gameplay_clearances(self):
        safe.validate(self.d,ornate.FULL);detail.validate(self.d)
        self.assertFalse((safe.walk_reachable(self.d)&~safe.footprint()).any())
    def test_court_and_landing_no_longer_use_clear_glass_sheets(self):
        for z,x in np.argwhere(safe.boundary(safe.footprint())):
            for y in [1,2]:self.assertNotEqual('minecraft:glass',self.d.get(x,base.FEET+y,z))
    def test_observer_center_keeps_a_clear_tall_sight_window(self):
        for y in [6,7,8]:self.assertEqual('minecraft:glass',self.d.get(base.C-77,base.FEET+y,base.C))
        self.assertIn('slab',self.d.get(base.C-77,base.FEET+9,base.C))
    def test_ground_level_ornaments_never_replace_the_raised_observer_walking_floor(self):
        np.testing.assert_array_equal(self.d.a[base.FEET+4,base.C-17:base.C+18,base.C-89:base.C-76],
                                      self.before[base.FEET+4,base.C-17:base.C+18,base.C-89:base.C-76])

if __name__=='__main__':unittest.main()
