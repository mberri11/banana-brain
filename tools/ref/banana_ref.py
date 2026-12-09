"""Banana Brain — reference model. Kotlin must reproduce golden.json exactly (JVM unit test).
Run: python banana_ref.py > golden.json
"""
import json
from rng import fnv1a64, SplitMix64

COLS, ROWS, SLOT = 5, 7, 64

def board(rng, n):
    slots = list(range(35))
    for i in range(34, 0, -1):
        j = rng.next_int(i + 1)
        slots[i], slots[j] = slots[j], slots[i]
    tiles = []
    for k in range(1, n + 1):
        dx = rng.next_int(9) - 4; dy = rng.next_int(9) - 4; rot = rng.next_int(31) - 15
        s = slots[k - 1]
        tiles.append({'number': k, 'slot': s, 'dx': dx, 'dy': dy, 'rot': rot,
                      'cx': (s % 5) * SLOT + 32 + dx, 'cy': (s // 5) * SLOT + 32 + dy})
    return tiles

def daily(date_iso):
    rng = SplitMix64(fnv1a64(date_iso))
    return [board(rng, n) for n in (5, 6, 7, 8, 9)]

def recall_seconds(n):            # 2.0 + 1.2·N
    return round(2.0 + 1.2 * n, 1)

def slot_dp(play_w, play_h):      # small-phone fallback
    s = min(64.0, play_w / 5, play_h / 7)
    return s, max(48.0, s * 0.875)

# ---- endless state machine (pure) ----
class Endless:
    def __init__(self, mode='ENDLESS'):
        self.mode, self.n, self.lives, self.state, self.best = mode, 4, 3, 'MEMORIZE', 0
        self.second_chance_used = False
    def clear(self):
        self.best = max(self.best, self.n); self.n = min(self.n + 1, 35); self.state = 'MEMORIZE'
    def fail(self):
        self.lives -= 1
        self.state = 'MEMORIZE' if self.lives > 0 else 'GAME_OVER'
    def second_chance(self):
        assert self.state == 'GAME_OVER' and not self.second_chance_used and self.mode != 'DAILY'
        self.second_chance_used = True; self.lives = 1; self.state = 'MEMORIZE'

LEDGER = {'daily_open': 2, 'new_best': 1, 'beat_kiki': 5, 'daily_complete': 3,
          'ad_reward_first': 3, 'ad_reward_next': 2, 'steal': -2, 'second_chance': -3,
          'unlock_blitz': -10, 'unlock_reverse': -10, 'outfit': -8}

def golden():
    g = {'fnv1a64': {d: fnv1a64(d) for d in ('', 'a', '2026-12-03', '2027-01-01')},
         'splitmix_first5_seed42': [], 'daily': {}, 'recall_seconds': {n: recall_seconds(n) for n in range(4, 16)},
         'slot_dp': {'320x448': slot_dp(320, 448), '280x392': slot_dp(280, 392), '240x350': slot_dp(240, 350)}}
    r = SplitMix64(42); g['splitmix_first5_seed42'] = [r.next() for _ in range(5)]
    r = SplitMix64(42); g['nextInt35_first10_seed42'] = [r.next_int(35) for _ in range(10)]
    for d in ('2026-12-03', '2027-01-01'):
        g['daily'][d] = daily(d)
    # state machine trace: clear 4,5 ; fail twice at 6 ; clear 6 ; fail → game over → second chance → fail
    e = Endless(); trace = []
    for ev in ['clear', 'clear', 'fail', 'fail', 'clear', 'fail', 'second_chance', 'fail']:
        getattr(e, ev)(); trace.append([ev, e.n, e.lives, e.state, e.best])
    g['endless_trace'] = trace
    return g

if __name__ == '__main__':
    print(json.dumps(golden(), indent=1))
