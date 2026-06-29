# Flood-Rescue-Route-Planner

CCS/CSC4202 Design and Analysis of Algorithms — Group 5
Fan Haoqi (227259) · Zhao Yunuo (227225) · Nikia Zahra Wisnuputri (218593)

## 1. Problem Scenario

Meranti River District in Selangor is hit by a flash flood after continuous heavy rain. Several temporary shelters urgently need medical kits, especially cold-chain medicine that must arrive before it expires. Some roads are completely blocked by the flood, while others are slower than usual due to floodwater, debris, and rescue traffic.

First Call has only one rescue vehicle. The question: in what order should the vehicle visit all urgent shelters using only open roads, so the entire round trip (including the return to base) takes the least possible time?

**Why this matters:** A poorly planned route wastes time and fuel, and shelters further down the route receive medical supplies late — risking the cold-chain time limit. Because lives are affected, the team needs the actual optimal route, backed by algorithmic proof rather than guesswork.

**Input:** A weighted undirected graph `G = (V, E)`. Vertices are locations (command center, shelters, junctions); edges are usable roads with travel-time weights in minutes. Blocked roads are excluded. A start vertex `s` (command center) and a set `R` of urgent shelters are given.

**Output:** The minimum-time route that starts at `s`, visits every shelter in `R`, and returns to `s`, along with the total travel time.

**Sample network used for testing:**
- 7 locations: Command Center, Clinic Junction, Shelter Alpha, Bridge Point, Shelter Bravo, School Hall, Shelter Charlie
- 11 usable roads, 1 blocked road (Command Center ↔ Shelter Alpha)
- 3 urgent shelters: Shelter Alpha, Shelter Bravo, Shelter Charlie
- Expected result: 47 minutes, optimal order Shelter Alpha → Shelter Charlie → Shelter Bravo (reverse order equally optimal, since the graph is undirected)

## 2. Why This Algorithm

| Approach | Strengths | Weaknesses | Suitability |
|---|---|---|---|
| Sorting | Very fast | Cannot optimize visiting order | Low |
| Divide & Conquer | Breaks problem into parts | Heavy overlapping subproblems | Low |
| Greedy (Nearest Neighbor) | Simple & fast, O(k²) | Often gives suboptimal routes | Medium |
| Pure Graph Algorithms (Dijkstra alone) | Correct shortest paths | Cannot decide best visiting order | Medium |
| **Dijkstra + Held-Karp DP** | **Guarantees optimal solution** | Exponential in k (but k stays small) | **High** |

Sorting can rank shelters by urgency or distance but cannot reason about how shelters relate to each other. Divide and conquer struggles because route subproblems overlap — the best way to finish the remaining stops always depends on the vehicle's current location, and the same (shelters-left, current-location) state can recur from different splits. Greedy nearest-neighbor is fast but only looks one step ahead, so an early "closest" choice can force a costly detour later. Pure graph algorithms compute accurate point-to-point distances but don't decide the order of multiple stops.

**Our choice:** Dijkstra (for accurate shortest times between key locations, with blocked roads removed) combined with Held-Karp dynamic programming (to find the best visiting order). This is the only approach reviewed that guarantees the globally optimal route while staying aware of the real road network.

## 3. Algorithm Design

The road network is represented as a weighted undirected graph. Blocked roads are excluded.

1. Run Dijkstra's algorithm from the command center and from each urgent shelter to compute shortest travel times between all key locations.
2. Apply Held-Karp dynamic programming over shelter subsets to find the exact minimum-time visiting order.
3. Follow the parent table to reconstruct the optimal route.

**DP state:**
```text
dp[mask][j] = minimum time to start at the command center,
              visit exactly the shelters in mask, and end at shelter j
```

**Recurrence:**
```text
dp[mask][j] = min over all i in mask, i != j of:
              dp[mask without j][i] + dist(shelter i, shelter j)
```

**Base case:**
```text
dp[{starting shelter}][starting shelter] = dist(command center, starting shelter)
```

**Final answer:**
```text
answer = min over all j of: dp[full mask][j] + dist(j, command center)
```

### Pseudocode

```text
function SOLVE(graph, commandCenter, shelters):
    remove blocked roads from graph
    dist = matrix of shortest times between commandCenter and every shelter,
           and between every pair of shelters, via Dijkstra

    k = number of shelters
    dp = table of size [2^k][k], initialized to infinity
    parent = table of size [2^k][k]

    for each shelter j:
        mask = 1 << j
        dp[mask][j] = dist[commandCenter][j]

    for mask from 1 to (2^k - 1):
        for each j in mask:
            if dp[mask][j] is infinity: continue
            for each i not in mask:
                newMask = mask | (1 << i)
                candidate = dp[mask][j] + dist[j][i]
                if candidate < dp[newMask][i]:
                    dp[newMask][i] = candidate
                    parent[newMask][i] = j

    fullMask = (2^k - 1)
    best = infinity, bestJ = -1
    for each j:
        candidate = dp[fullMask][j] + dist[j][commandCenter]
        if candidate < best:
            best = candidate
            bestJ = j

    route = RECONSTRUCT(parent, fullMask, bestJ)
    return route, best
```

## 4. Requirements

- Java 17 or later
- No third-party libraries

## 5. Project Structure

```text
src/FloodRescueRoutePlanner.java   Algorithm and console demonstration
src/PlannerSelfTest.java           Executable self-tests
data/sample-network.txt            Demonstration road network
README.md                          Instructions and algorithm summary
```

## 6. Compile

From the project folder:

```powershell
javac -d build src\FloodRescueRoutePlanner.java src\PlannerSelfTest.java
```

## 7. Run the Tests

```powershell
java -cp build PlannerSelfTest
```

Expected output:

```text
All planner self-tests passed (7 tests).
```

## 8. Run the Demonstration

```powershell
java -cp build FloodRescueRoutePlanner
```

Expected output:

```text
Flood Rescue Route Planner
Optimal route: Command Center -> Shelter Bravo -> Shelter Charlie -> Shelter Alpha -> Command Center
Minimum total travel time: 47 minutes
```

The reverse route, Command Center -> Shelter Alpha -> Shelter Charlie -> Shelter Bravo -> Command Center, is equally optimal because the road graph is undirected.

## 9. Correctness Summary

**Dijkstra correctness:** All road travel times are positive, so Dijkstra correctly computes shortest-path distances between the command center and all shelters, and between every pair of shelters.

**DP correctness (by induction on subset size):**
- *Base case* (`|mask| = 1`): `dp[1 << j][j] = dist[commandCenter][j]`, the direct shortest path from the command center — correct.
- *Inductive hypothesis:* Assume that for every mask with fewer than `m` shelters, `dp[mask][*]` stores the optimal time.
- *Inductive step* (`|mask| = m`): Any valid path ending at `j` must arrive from some previous shelter `i` in the mask. By the inductive hypothesis, `dp[mask without j][i]` is already optimal. Adding the correct edge cost `dist[i][j]` and taking the minimum over all possible `i` yields the optimal value for the current state.

**Final step:** The algorithm tries every possible last shelter `j` and adds the shortest return distance `dist[j][commandCenter]`. The minimum among these is the globally optimal tour, since every possible ending shelter is considered and the return trip is correctly computed by Dijkstra.

## 10. Complexity Analysis

Let `V` be the number of locations, `E` the number of usable roads, and `k` the number of urgent shelters.

- **Dijkstra preprocessing:** run `k + 1` times (once from the command center, once from each shelter); using a binary heap, each run is `O((V + E) log V)`. Total: `O(k · E log V)`.
- **Dynamic programming:** `2^k` possible masks, each considering up to `k` choices for `j` and `k` choices for `i`. Total: `O(k² · 2^k)`.
- **Route reconstruction:** `O(k)`.
- **Total time complexity:** `O(k · E log V + k² · 2^k)`.
- **Space complexity:** `O(V + E + k · 2^k)`.

**Best, average, and worst case** all share the same asymptotic bound, because the algorithm always fills the entire DP table and enumerates all subsets regardless of the numeric distance values — there is no early termination or input-dependent pruning.

For the sample instance (`k = 3`), the algorithm runs in negligible time. In practice, `k` stays small in rescue scenarios, keeping the algorithm feasible.
