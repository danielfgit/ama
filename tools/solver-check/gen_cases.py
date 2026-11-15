"""Generates random start;target cases for the phase 3 solver check (fixed seed, piece maxima of GUIA.md 2)."""
import os
import random

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
OUT_DIR = os.path.join(ROOT, "tmp", "verify")

rng = random.Random(20261115)
MAX = {'R': 1, 'D': 1, 'T': 2, 'A': 2, 'C': 2}
SQ = [c + r for r in '123' for c in 'abc']


def pieces(n):
    while True:
        p = [rng.choice('RDTAC') for _ in range(n)]
        if all(p.count(k) <= MAX[k] for k in MAX):
            return p


def place(p):
    s = rng.sample(SQ, len(p))
    return ' '.join(k + q for k, q in zip(p, s))


lines = []
for i in range(600):
    n = 5 if i < 500 else rng.choice([2, 3, 4])
    p = pieces(n)
    a = place(p)
    b = a if i % 100 == 7 else place(p)
    lines.append(f"{a};{b}")
os.makedirs(OUT_DIR, exist_ok=True)
with open(os.path.join(OUT_DIR, "cases.txt"), "w", encoding="utf-8") as f:
    f.write('\n'.join(lines) + '\n')
print(len(lines))
