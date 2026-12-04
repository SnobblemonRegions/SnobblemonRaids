import unittest
import numpy as np
import build_sanctuary as base
import ceremonial_sanctuary as ceremony
import finish_sanctuary as detail
import fall_safe_sanctuary as safe
import ornate_balustrades as ornate

class CeremonialSanctuaryTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):cls.d,cls.before=ceremony.build()
    def test_court_routes_phase_windows_and_guards_remain_safe(self):
        detail.validate(self.d);safe.validate(self.d,ornate.FULL)
        self.assertFalse((safe.walk_reachable(self.d)&~safe.footprint()).any())
    def test_removed_cloister_no_longer_obscures_cathedral_lower_windows(self):
        for x in [-20,-18,-16]:
            for z in [-99,-97,-95]:
                for y in range(3,21):self.assertEqual('minecraft:air',self.d.get(base.C+x,base.FEET+y,base.C+z))
    def test_raised_observer_floor_is_unchanged(self):
        np.testing.assert_array_equal(self.d.a[base.FEET+4,base.C-17:base.C+18,base.C-89:base.C-76],
                                      self.before[base.FEET+4,base.C-17:base.C+18,base.C-89:base.C-76])
    def test_floor_has_no_exposed_random_light_tiles_and_all_new_lights_have_support(self):
        for z in range(-70,71):
            for x in range(-70,71):
                if x*x+z*z<=70**2:self.assertNotIn('froglight',self.d.get(base.C+x,base.FLOOR,base.C+z))
        for x,z in ceremony.lights():
            self.assertEqual('minecraft:gray_stained_glass',self.d.get(base.C+x,base.FLOOR,base.C+z))
            self.assertEqual('minecraft:ochre_froglight',self.d.get(base.C+x,base.FLOOR-1,base.C+z))

if __name__=='__main__':unittest.main()
