import unittest
from copy import deepcopy
from worldboss_calibration_report import summarize


def sample(remaining=900000, current=40000000, damage=None):
    return dict(event='event-a', fingerprint='a'*64, phase='ACTIVE', recoveries=0,
                roster=['a','b','c','d','e'], remaining_ms=remaining, max_units=40000000,
                current_units=current, damage_units=damage or {}, test_mode=True)


class CalibrationReportTest(unittest.TestCase):
    def test_rate_uses_all_five_opening_players_and_clock_time_including_idle_players(self):
        result=summarize([sample(),sample(840000,39000000,{'a':1000000})])
        self.assertEqual(200,result['per_opening_player_dpm'])
        self.assertEqual(1000,result['shared_damage_hp'])
        self.assertEqual(1,result['damage_contributors'])
        self.assertFalse(result['production_calibration'])
        self.assertNotIn('calibrations',result)

    def test_mixed_events_rules_rosters_holds_and_recovery_are_rejected(self):
        pair=[sample(),sample(840000,39000000,{'a':1000000})]
        for key,value in [('event','other'),('fingerprint','b'*64),('roster',['a']*5),
                          ('phase','REGROUP'),('recoveries',1),('max_units',50000000),('test_mode',False)]:
            with self.subTest(key=key):
                changed=deepcopy(pair);changed[-1][key]=value
                with self.assertRaises(ValueError):summarize(changed)

    def test_bad_accounting_rollback_overkill_and_short_windows_cannot_produce_a_rate(self):
        valid=[sample(),sample(840000,39000000,{'a':1000000})]
        variants=[]
        for key,value in [('remaining_ms',899999),('current_units',-1),('damage_units',{'a':999999}),
                          ('damage_units',{'unknown':1000000}),('max_units',float('nan'))]:
            pair=deepcopy(valid);pair[-1][key]=value;variants.append(pair)
        variants.append([valid[1],valid[0]])
        variants.append([sample(880000,39000000,{'a':1000000}),sample(800000,39500000,{'a':500000})])
        variants.append([valid[0],sample(870000,39500000,{'a':500000}),sample(840000,39000000,{'a':400000,'b':600000})])
        variants.append([valid[0],sample(840000,0,{'a':40000000})])
        for pair in variants:
            with self.subTest(pair=pair):
                with self.assertRaises(ValueError):summarize(pair)

    def test_zero_damage_is_a_measured_result_not_a_positive_reference(self):
        result=summarize([sample(),sample(840000)])
        self.assertEqual(0,result['per_opening_player_dpm'])
        self.assertEqual(0,result['damage_contributors'])


if __name__=='__main__':unittest.main()
