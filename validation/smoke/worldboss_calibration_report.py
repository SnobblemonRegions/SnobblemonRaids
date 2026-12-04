"""Read-only benchmark arithmetic. Never emits an installable production calibration."""
from decimal import Decimal


def summarize(samples):
    if len(samples)<2:raise ValueError('At least two acknowledged samples required')
    first,last=samples[0],samples[-1]
    identity=('event','fingerprint','roster','recoveries','max_units','test_mode')
    if len(set(first['roster']))!=len(first['roster']) or not 5<=len(first['roster'])<=50:
        raise ValueError('Expected five to fifty distinct opening players')
    for entry in samples:
        if entry['phase']!='ACTIVE' or entry['recoveries']!=0 or entry['test_mode'] is not True:
            raise ValueError('Uninterrupted reward-free active clock required')
        if any(entry[key]!=first[key] for key in identity):raise ValueError('Sample identity or rules changed')
        numbers=[entry['remaining_ms'],entry['max_units'],entry['current_units'],*entry['damage_units'].values()]
        if any(type(value) is not int or value<0 for value in numbers):raise ValueError('Invalid clock or fixed-health units')
        if entry['max_units']<=0 or entry['current_units']<=0 or entry['current_units']>entry['max_units']:
            raise ValueError('Fixed health outside pool')
        if not set(entry['damage_units']).issubset(first['roster']):raise ValueError('Unexpected damage contributor')
        if sum(entry['damage_units'].values())+entry['current_units']!=entry['max_units']:
            raise ValueError('Damage ledger disagrees with shared pool')
    for before,after in zip(samples,samples[1:]):
        if after['remaining_ms']>before['remaining_ms'] or after['current_units']>before['current_units']:
            raise ValueError('Clock or health rolled back')
        if any(after['damage_units'].get(player,0)<units for player,units in before['damage_units'].items()):
            raise ValueError('Contribution receipt rolled back')
    elapsed=first['remaining_ms']-last['remaining_ms']
    if elapsed<60000:raise ValueError('At least sixty active-clock seconds required')
    damage=first['current_units']-last['current_units']
    rate=Decimal(damage)*60000/(1000*elapsed*len(first['roster']))
    return dict(scope='synthetic one-Pokemon cohort benchmark; not production balance approval',
                production_calibration=False,active_clock_ms=elapsed,shared_damage_hp=damage/1000,
                opening_players=len(first['roster']),
                damage_contributors=sum(v>first['damage_units'].get(k,0) for k,v in last['damage_units'].items()),
                per_opening_player_dpm=float(rate.quantize(Decimal('.001'))))
