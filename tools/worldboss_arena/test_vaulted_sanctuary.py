"""The architectural polish must preserve the entire playable and phase fixture contract."""
import math,unittest
import numpy as np
import build_sanctuary as base
import ceremonial_sanctuary as previous
import vaulted_sanctuary as vaulted
import finish_sanctuary as detail
import fall_safe_sanctuary as safe
import ornate_balustrades as ornate

class VaultedSanctuaryTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):cls.d,cls.before=vaulted.build()
    def test_playable_clearance_and_closed_guards_are_preserved(self):
        detail.validate(self.d);safe.validate(self.d,ornate.FULL)
        self.assertFalse((safe.walk_reachable(self.d)&~safe.footprint()).any())
    def test_entire_guard_and_observer_geometry_is_unchanged(self):
        mask=safe.boundary(safe.footprint())
        np.testing.assert_array_equal(self.d.a[base.FEET:base.FEET+5,mask],self.before[base.FEET:base.FEET+5,mask])
        np.testing.assert_array_equal(self.d.a[:,base.C-17:base.C+18,base.C-90:base.C-76],
                                      self.before[:,base.C-17:base.C+18,base.C-90:base.C-76])
    def test_gallery_centres_have_foundation_clear_opening_and_closed_pointed_head(self):
        for degrees in vaulted.GALLERIES:
            a=math.radians(degrees);x,z=round(110*math.cos(a)),round(110*math.sin(a))
            for y in [-3,-2,-1,0,1]:self.assertNotEqual('minecraft:air',self.d.get(base.C+x,base.FEET+y,base.C+z))
            for y in [4,8,12]:self.assertEqual('minecraft:air',self.d.get(base.C+x,base.FEET+y,base.C+z))
            self.assertNotEqual('minecraft:air',self.d.get(base.C+x,base.FEET+18,base.C+z))
    def test_cathedral_window_tracery_is_recessed_and_light_backings_remain(self):
        for x in [-15,-6,6,15]:
            self.assertEqual('minecraft:gilded_blackstone',self.d.get(base.C+x,base.FEET+8,base.C-111))
            self.assertEqual('minecraft:ochre_froglight',self.d.get(base.C+x,base.FEET+8,base.C-112))
            for dx in [-1,1]:self.assertIn('stained_glass',self.d.get(base.C+x+dx,base.FEET+8,base.C-111))
    def test_arch_openings_are_clear_through_all_old_wall_layers(self):
        for degrees in vaulted.GALLERIES:
            a=math.radians(degrees)
            for r in range(104,117):
                for u in [-6,-3,0,3,6]:
                    x,z=round(r*math.cos(a)-u*math.sin(a)),round(r*math.sin(a)+u*math.cos(a))
                    for y in [4,6,8]:
                        self.assertEqual('minecraft:air',self.d.get(base.C+x,base.FEET+y,base.C+z),(degrees,r,u,y))
    def test_cathedral_approach_stays_unobstructed(self):
        for x in [-20,-18,-16,0,6,15]:
            for z in [-99,-97,-95]:
                for y in range(3,21):self.assertEqual('minecraft:air',self.d.get(base.C+x,base.FEET+y,base.C+z))
    def test_floor_light_cells_and_support_are_unchanged(self):
        for x,z in previous.lights():
            for y in [-2,-1]:self.assertEqual(self.d.get(base.C+x,base.FEET+y,base.C+z),
                                               self.d.pal[int(self.before[base.FEET+y,base.C+z,base.C+x])])

if __name__=='__main__':unittest.main()
