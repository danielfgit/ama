"""Independent brute-force solver (Bellman-Ford relaxation, no BFS queue).

Board: squares 0..8, index = row*3 + col, col a..c = 0..2, row 1..3 = 0..2.
State: tuple of 9 chars, '.' for empty, else piece letter (R D T A C).
"""
import itertools
import os
import sys

# Written without access to the core code (phase 3 independent check, docs/SEGUIMIENTO.md).
# Input and output live in the git-ignored tmp/verify/ folder at the repository root.
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
CASES = os.path.join(ROOT, "tmp", "verify", "cases.txt")
OUT = os.path.join(ROOT, "tmp", "verify", "brute.txt")

KING = [(dx, dy) for dx in (-1, 0, 1) for dy in (-1, 0, 1) if (dx, dy) != (0, 0)]
ORTHO = [(1, 0), (-1, 0), (0, 1), (0, -1)]
DIAG = [(1, 1), (1, -1), (-1, 1), (-1, -1)]
KNIGHT = [(1, 2), (2, 1), (-1, 2), (-2, 1), (1, -2), (2, -1), (-1, -2), (-2, -1)]


def on(c, r):
    return 0 <= c < 3 and 0 <= r < 3


def targets(board, sq):
    """Squares the piece on sq can move to (empty squares only)."""
    p = board[sq]
    c, r = sq % 3, sq // 3
    out = []
    if p in ("R", "C"):
        for dc, dr in (KING if p == "R" else KNIGHT):
            nc, nr = c + dc, r + dr
            if on(nc, nr) and board[nr * 3 + nc] == ".":
                out.append(nr * 3 + nc)
    else:
        dirs = {"D": ORTHO + DIAG, "T": ORTHO, "A": DIAG}[p]
        for dc, dr in dirs:
            nc, nr = c + dc, r + dr
            while on(nc, nr) and board[nr * 3 + nc] == ".":
                out.append(nr * 3 + nc)
                nc, nr = nc + dc, nr + dr
    return out


def successors(board):
    res = []
    for sq in range(9):
        if board[sq] != ".":
            for t in targets(board, sq):
                b = list(board)
                b[t], b[sq] = b[sq], "."
                res.append(tuple(b))
    return res


def parse(pos):
    b = ["."] * 9
    for tok in pos.split():
        p, col, row = tok[0], tok[1], tok[2]
        assert p in "RDTAC", tok
        sq = (int(row) - 1) * 3 + "abc".index(col)
        assert b[sq] == ".", "two pieces on one square: " + pos
        b[sq] = p
    return tuple(b)


def sq(name):
    return (int(name[1]) - 1) * 3 + "abc".index(name[0])


def board_of(**kw):
    b = ["."] * 9
    for k, v in kw.items():
        b[sq(k)] = v
    return tuple(b)


def self_checks():
    checks = []

    def chk(name, cond):
        checks.append((name, cond))

    names = lambda lst: sorted("abc"[s % 3] + str(s // 3 + 1) for s in lst)
    chk("knight on b2 has no moves", targets(board_of(b2="C"), sq("b2")) == [])
    chk("knight on a1 alone -> b3, c2", names(targets(board_of(a1="C"), sq("a1"))) == ["b3", "c2"])
    chk("knight jumps over pieces (a1 with b1,b2,a2 full)",
        names(targets(board_of(a1="C", b1="T", b2="T", a2="A"), sq("a1"))) == ["b3", "c2"])
    chk("rook a1 blocked by b1: only a2,a3",
        names(targets(board_of(a1="T", b1="R"), sq("a1"))) == ["a2", "a3"])
    chk("rook a1 alone: a2,a3,b1,c1",
        names(targets(board_of(a1="T"), sq("a1"))) == ["a2", "a3", "b1", "c1"])
    chk("bishop a1 blocked by b2: no moves", targets(board_of(a1="A", b2="R"), sq("a1")) == [])
    chk("bishop a1 alone: b2,c3", names(targets(board_of(a1="A"), sq("a1"))) == ["b2", "c3"])
    chk("queen b2 alone: 8 squares", len(targets(board_of(b2="D"), sq("b2"))) == 8)
    chk("queen a1 alone: 6 squares", len(targets(board_of(a1="D"), sq("a1"))) == 6)
    chk("king a1 with a2 occupied: b1,b2",
        names(targets(board_of(a1="R", a2="C"), sq("a1"))) == ["b1", "b2"])
    # no move to occupied square, over a full sample of states
    ok = True
    for perm in set(itertools.permutations("RDTAC....")):
        for s in range(9):
            if perm[s] != ".":
                for t in targets(perm, s):
                    if perm[t] != ".":
                        ok = False
    chk("no move ever lands on an occupied square (all RDTAC placements)", ok)
    # reversibility sanity: every move can be undone in one move
    rev = True
    for perm in list(set(itertools.permutations("RDTAC....")))[:2000]:
        for n in successors(perm):
            if perm not in successors(n):
                rev = False
    chk("every move is reversible (sample)", rev)
    return checks


GRAPH = {}


def graph_for(multiset):
    if multiset in GRAPH:
        return GRAPH[multiset]
    states = sorted(set(itertools.permutations(multiset + "." * (9 - len(multiset)))))
    index = {s: i for i, s in enumerate(states)}
    adj = [[index[n] for n in successors(s)] for s in states]
    GRAPH[multiset] = (states, index, adj)
    return GRAPH[multiset]


INF = float("inf")


def solve(start, target):
    ms = "".join(sorted(p for p in start if p != "."))
    if ms != "".join(sorted(p for p in target if p != ".")):
        return None
    states, index, adj = graph_for(ms)
    n = len(states)
    dist = [INF] * n
    dist[index[target]] = 0
    changed = True
    while changed:
        changed = False
        for s in range(n):
            nb = adj[s]
            if not nb:
                continue
            m = min([dist[x] for x in nb]) + 1
            if m < dist[s]:
                dist[s] = m
                changed = True
    d = dist[index[start]]
    return None if d == INF else d


def main():
    checks = self_checks()
    for name, ok in checks:
        print(("PASS " if ok else "FAIL ") + name)
    if not all(ok for _, ok in checks):
        # A broken self-check means the solver cannot be trusted: stop before the long run.
        sys.exit("self-checks failed: no results written")
    lines = [l.rstrip("\n") for l in open(CASES, encoding="utf-8")]
    results = []
    for i, line in enumerate(lines):
        if not line.strip():
            continue
        a, b = line.split(";")
        r = solve(parse(a), parse(b))
        results.append((i, r))
    with open(OUT, "w", encoding="utf-8") as f:
        for i, r in results:
            f.write("%d %s\n" % (i, "none" if r is None else r))
    vals = [r for _, r in results if r is not None]
    print("cases", len(results), "none", sum(1 for _, r in results if r is None),
          "max", max(vals) if vals else None, "zeros", vals.count(0),
          "multisets", len(GRAPH))


if __name__ == "__main__":
    main()
