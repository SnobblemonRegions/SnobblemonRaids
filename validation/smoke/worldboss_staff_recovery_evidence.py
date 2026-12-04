"""Validate acknowledged staff regroup evidence, distinct from restart recovery."""

def validate_staff_regroup(held, regroup):
 if held.get('phase') != 'HELD' or regroup.get('phase') != 'REGROUP':
  raise ValueError('Staff regroup requires acknowledged HELD then REGROUP states')
 if regroup['journal_sequence'] <= held['journal_sequence']:
  raise ValueError('Staff regroup acknowledgement is stale')
 for key in ('event','fingerprint','recoveries','remaining_ms','current_units','max_units','roster','test_mode'):
  if regroup[key] != held[key]:
   raise ValueError('Staff regroup changed '+key)
