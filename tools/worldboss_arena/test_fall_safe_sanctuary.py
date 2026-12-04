import unittest
import fall_safe_sanctuary as safety
import build_sanctuary as base

class FallProtectionTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):cls.d,cls.before=safety.build()
    def test_entire_playable_boundary_is_contained_including_bridge_end(self):safety.validate(self.d)
    def test_arrival_landing_has_a_supported_closed_end(self):
        self.assertNotEqual('minecraft:air',self.d.get(base.C,base.FLOOR,base.C+123))
        for y in range(3):self.assertEqual('minecraft:glass' if y else 'minecraft:polished_blackstone_bricks',self.d.get(base.C,base.FEET+y,base.C+123))
    def test_original_observer_view_stays_glass_and_gains_an_extra_guard_row(self):
        self.assertEqual('minecraft:glass',self.d.get(base.C-77,base.FEET+6,base.C))
        self.assertEqual('minecraft:glass',self.d.get(base.C-77,base.FEET+7,base.C))
    def test_no_floor_level_walk_including_diagonals_reaches_outside_the_enclosure(self):
        self.assertFalse((safety.walk_reachable(self.d)&~safety.footprint()).any())

if __name__=='__main__':unittest.main()
