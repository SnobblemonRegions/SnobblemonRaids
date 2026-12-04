import math
import unittest
from worldboss_capacity_layout import seats

class CapacityLayoutTest(unittest.TestCase):
    def test_ten_and_thirty_fighters_have_distinct_level_seats_away_from_showpiece_and_edges(self):
        for count in [10,30]:
            rows=seats(count)
            self.assertEqual(count,len(rows));self.assertEqual(count,len({(x,z) for x,z,yaw in rows}))
            for x,z,yaw in rows:
                self.assertTrue(28<=math.hypot(x-1024.5,z-1024.5)<=57)
                self.assertTrue(math.isfinite(yaw))
            self.assertTrue(all(math.hypot(a[0]-b[0],a[1]-b[1])>=16 for i,a in enumerate(rows) for b in rows[i+1:]))
    def test_unsupported_attendance_does_not_silently_reuse_positions(self):
        for count in [0,5,11,50,True]:
            with self.assertRaises(ValueError):seats(count)

if __name__=='__main__':unittest.main()
