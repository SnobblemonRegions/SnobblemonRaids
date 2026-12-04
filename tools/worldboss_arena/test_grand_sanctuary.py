"""Grand architecture retains playable geometry and the finished v04 fixture contract."""
import unittest
import grand_sanctuary as grand
import finish_sanctuary as detail
import build_sanctuary as base

class GrandSanctuaryTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):cls.d,cls.before=grand.build()
    def test_grand_shell_preserves_court_routes_observers_and_phase_fixtures(self):detail.validate(self.d)
    def test_cathedral_spires_are_tall_and_all_new_structure_stays_inside_export(self):
        self.assertEqual('minecraft:gold_block',self.d.get(base.C-27,base.FEET+65,base.C-111))
        self.assertEqual('minecraft:gold_block',self.d.get(base.C+27,base.FEET+65,base.C-111))
        self.assertEqual(self.d.a.shape,self.before.shape)
    def test_gate_is_open_at_player_height_across_the_causeway(self):
        for z in range(74,120):
            for x in range(-5,6):
                for y in range(8):self.assertEqual('minecraft:air',self.d.get(base.C+x,base.FEET+y,base.C+z))
    def test_rose_window_has_a_real_recess_and_luminous_backing(self):
        self.assertEqual('minecraft:ochre_froglight',self.d.get(base.C,base.FEET+28,base.C-112))
        self.assertEqual('minecraft:gold_block',self.d.get(base.C,base.FEET+28,base.C-110))
        self.assertEqual('minecraft:air',self.d.get(base.C,base.FEET+28,base.C-106))

if __name__=='__main__':unittest.main()
