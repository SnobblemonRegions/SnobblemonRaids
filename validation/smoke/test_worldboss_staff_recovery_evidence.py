import unittest
from worldboss_staff_recovery_evidence import validate_staff_regroup

class StaffRegroupTest(unittest.TestCase):
 def setUp(self):
  self.held=dict(event='e',fingerprint='f',phase='HELD',recoveries=0,remaining_ms=700000,current_units=71475000,max_units=80000000,roster=['a','b'],test_mode=True,journal_sequence=81)
  self.regroup=dict(self.held,phase='REGROUP',journal_sequence=82)
 def test_staff_resume_preserves_automatic_recovery_budget(self):
  validate_staff_regroup(self.held,self.regroup)
 def test_stale_acknowledgement_is_not_regroup_evidence(self):
  for update in [dict(phase='HELD'),dict(journal_sequence=81)]:
   with self.subTest(update=update),self.assertRaises(ValueError):validate_staff_regroup(self.held,dict(self.regroup,**update))
 def test_state_and_identity_changes_fail(self):
  for key,value in [('recoveries',1),('current_units',1),('remaining_ms',1),('max_units',1),('roster',['a']),('event','other'),('fingerprint','other'),('test_mode',False)]:
   with self.subTest(key=key),self.assertRaises(ValueError):validate_staff_regroup(self.held,dict(self.regroup,**{key:value}))

if __name__=='__main__':unittest.main()
