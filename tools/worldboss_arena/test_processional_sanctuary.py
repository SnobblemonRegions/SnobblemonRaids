import unittest,math
import numpy as np
import build_sanctuary as base
import processional_sanctuary as entrance
import finish_sanctuary as detail
import fall_safe_sanctuary as safe
import ornate_balustrades as ornate

class ProcessionalSanctuaryTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):cls.d,cls.before=entrance.build()
    def test_all_playable_contracts_and_containment_still_pass(self):
        detail.validate(self.d);safe.validate(self.d,ornate.FULL)
        self.assertFalse((safe.walk_reachable(self.d)&~safe.footprint()).any())
    def test_arrival_route_stays_level_supported_and_eight_blocks_clear(self):
        for z in range(74,123):
            for x in range(-5,6):
                self.assertNotEqual('minecraft:air',self.d.get(base.C+x,base.FLOOR,base.C+z))
                for y in range(8):self.assertEqual('minecraft:air',self.d.get(base.C+x,base.FEET+y,base.C+z))
    def test_full_guard_columns_and_observer_are_unchanged(self):
        edge=safe.boundary(safe.footprint())
        np.testing.assert_array_equal(self.d.a[base.FEET:base.FEET+5,edge],self.before[base.FEET:base.FEET+5,edge])
        np.testing.assert_array_equal(self.d.a[:,base.C-17:base.C+18,base.C-90:base.C-76],
                                      self.before[:,base.C-17:base.C+18,base.C-90:base.C-76])
    def test_rift_window_has_real_backing_glass_and_masonry(self):
        for y in [47,48,50,51]:
            self.assertEqual('minecraft:ochre_froglight',self.d.get(base.C,base.FEET+y,base.C+96))
            self.assertIn('stained_glass',self.d.get(base.C,base.FEET+y,base.C+97))
        self.assertEqual('minecraft:stone_bricks',self.d.get(base.C+4,base.FEET+49,base.C+98))
    def test_foyer_fall_return_candidates_keep_clear_headroom(self):
        for z in [92,96,100,104,108,112,116]:
            for x in [0,-2,2,-4,4]:
                for y in [0,1,2]:self.assertEqual('minecraft:air',self.d.get(base.C+x,base.FEET+y,base.C+z))
    def test_both_gate_tower_cores_are_preserved(self):
        for x in [-18,18]:
            np.testing.assert_array_equal(self.d.a[:,base.C+85:base.C+94,base.C+x-2:base.C+x+3],
                                          self.before[:,base.C+85:base.C+94,base.C+x-2:base.C+x+3])
    def test_window_upper_glazing_is_visible_from_the_level_approach(self):
        start=np.array([.5,1.62,119.5])
        # The deep lower sill can mask the bottom pane from below; the main glazing must read.
        for y in [48,50,51]:
            # Visibility is to the glass's outward face, rather than its hidden block centre.
            target=np.array([.5,y+.5,97.999])
            for t in np.linspace(0,1,400):
                x,yy,z=map(math.floor,start+(target-start)*t)
                if (x,yy,z)==(0,y,97):continue
                self.assertEqual('minecraft:air',self.d.get(base.C+x,base.FEET+yy,base.C+z),(y,x,yy,z))
    def test_rift_window_is_embedded_in_a_continuous_gate_pediment(self):
        for x,y in [(-5,49),(5,49),(0,54),(0,44)]:
            self.assertNotEqual('minecraft:air',self.d.get(base.C+x,base.FEET+y,base.C+98))

if __name__=='__main__':unittest.main()
