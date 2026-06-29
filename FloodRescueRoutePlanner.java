import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;

public class FloodRescueRoutePlanner {
    public static final long INF = Long.MAX_VALUE / 4;
    private static final int MAX_SHELTERS = 20;

    public record Edge(int to, int minutes) {}

    public record State(int node, long distance) implements Comparable<State> {
        @Override
        public int compareTo(State other) {
            return Long.compare(distance, other.distance);
        }
    }

    public record Result(long totalMinutes, List<Integer> route) {
        public Result {
            route = List.copyOf(route);
        }

        public boolean feasible() {
            return totalMinutes < INF;
        }
    }

    public static List<List<Edge>> createGraph(int vertexCount) {
        if (vertexCount <= 0) {
            throw new IllegalArgumentException("Vertex count must be positive.");
        }
        List<List<Edge>> graph = new ArrayList<>(vertexCount);
        for (int i = 0; i < vertexCount; i++) {
            graph.add(new ArrayList<>());
        }
        return graph;
    }

    public static void addRoad(
        List<List<Edge>> graph, int from, int to, int minutes) {
        validateGraph(graph);
        validateVertex(graph, from, "Road start");
        validateVertex(graph, to, "Road end");
        if (from == to) {
            throw new IllegalArgumentException("A road cannot be a self-loop.");
        }
        if (minutes <= 0) {
            throw new IllegalArgumentException("Travel time must be positive.");
        }
        graph.get(from).add(new Edge(to, minutes));
        graph.get(to).add(new Edge(from, minutes));
    }

    public static long[] dijkstra(List<List<Edge>> graph, int source) {
        validateGraph(graph);
        validateVertex(graph, source, "Source");

        long[] distances = new long[graph.size()];
        Arrays.fill(distances, INF);
        distances[source] = 0;

        PriorityQueue<State> queue = new PriorityQueue<>();
        queue.add(new State(source, 0));

        while (!queue.isEmpty()) {
            State current = queue.poll();
            if (current.distance() != distances[current.node()]) {
                continue;
            }

            for (Edge edge : graph.get(current.node())) {
                validateStoredEdge(graph, edge);
                long candidate = safeAdd(current.distance(), edge.minutes());
                if (candidate < distances[edge.to()]) {
                    distances[edge.to()] = candidate;
                    queue.add(new State(edge.to(), candidate));
                }
            }
        }
        return distances;
    }

    public static Result findOptimalShelterRoute(
        List<List<Edge>> graph, int start, int[] shelters) {
        validateGraph(graph);
        validateVertex(graph, start, "Start");
        Objects.requireNonNull(shelters, "Shelter array cannot be null.");

        int shelterCount = shelters.length;
        if (shelterCount > MAX_SHELTERS) {
            throw new IllegalArgumentException(
                "At most " + MAX_SHELTERS + " shelters are supported.");
        }

        boolean[] seen = new boolean[graph.size()];
        for (int shelter : shelters) {
            validateVertex(graph, shelter, "Shelter");
            if (shelter == start) {
                throw new IllegalArgumentException(
                    "The command center cannot also be an urgent shelter.");
            }
            if (seen[shelter]) {
                throw new IllegalArgumentException(
                    "Duplicate shelter index: " + shelter);
            }
            seen[shelter] = true;
        }

        if (shelterCount == 0) {
            return new Result(0, List.of(start, start));
        }

        long[][] importantDistances = new long[shelterCount + 1][];
        importantDistances[0] = dijkstra(graph, start);
        for (int i = 0; i < shelterCount; i++) {
            if (importantDistances[0][shelters[i]] >= INF) {
                return infeasibleResult();
            }
            importantDistances[i + 1] = dijkstra(graph, shelters[i]);
        }

        int stateCount = 1 << shelterCount;
        int fullMask = stateCount - 1;
        long[][] dp = new long[stateCount][shelterCount];
        int[][] parent = new int[stateCount][shelterCount];
        for (int mask = 0; mask < stateCount; mask++) {
            Arrays.fill(dp[mask], INF);
            Arrays.fill(parent[mask], -1);
        }

        for (int shelterIndex = 0; shelterIndex < shelterCount; shelterIndex++) {
            dp[1 << shelterIndex][shelterIndex] =
                importantDistances[0][shelters[shelterIndex]];
        }

        for (int mask = 1; mask <= fullMask; mask++) {
            for (int last = 0; last < shelterCount; last++) {
                if ((mask & (1 << last)) == 0 || dp[mask][last] >= INF) {
                    continue;
                }
                for (int next = 0; next < shelterCount; next++) {
                    if ((mask & (1 << next)) != 0) {
                        continue;
                    }
                    long leg = importantDistances[last + 1][shelters[next]];
                    long candidate = safeAdd(dp[mask][last], leg);
                    int nextMask = mask | (1 << next);
                    if (candidate < dp[nextMask][next]) {
                        dp[nextMask][next] = candidate;
                        parent[nextMask][next] = last;
                    }
                }
            }
        }

        long bestCost = INF;
        int bestLast = -1;
        for (int last = 0; last < shelterCount; last++) {
            long returnLeg = importantDistances[last + 1][start];
            long candidate = safeAdd(dp[fullMask][last], returnLeg);
            if (candidate < bestCost) {
                bestCost = candidate;
                bestLast = last;
            }
        }

        if (bestLast < 0 || bestCost >= INF) {
            return infeasibleResult();
        }

        LinkedList<Integer> shelterOrder = new LinkedList<>();
        int mask = fullMask;
        int current = bestLast;
        while (current >= 0) {
            shelterOrder.addFirst(shelters[current]);
            int previous = parent[mask][current];
            mask ^= 1 << current;
            current = previous;
        }

        List<Integer> route = new ArrayList<>(shelterCount + 2);
        route.add(start);
        route.addAll(shelterOrder);
        route.add(start);
        return new Result(bestCost, route);
    }

    public static List<List<Edge>> createSampleGraph() {
        List<List<Edge>> graph = createGraph(7);
        addRoad(graph, 0, 1, 6);
        addRoad(graph, 0, 3, 9);
        addRoad(graph, 1, 2, 7);
        addRoad(graph, 1, 3, 4);
        addRoad(graph, 1, 5, 12);
        addRoad(graph, 2, 4, 10);
        addRoad(graph, 3, 4, 5);
        addRoad(graph, 3, 5, 8);
        addRoad(graph, 4, 6, 6);
        addRoad(graph, 5, 6, 7);
        addRoad(graph, 2, 6, 14);
        return graph;
    }

    public static String formatRoute(List<Integer> route, String[] names) {
        Objects.requireNonNull(route, "Route cannot be null.");
        Objects.requireNonNull(names, "Location names cannot be null.");
        List<String> routeNames = new ArrayList<>(route.size());
        for (int vertex : route) {
            if (vertex < 0 || vertex >= names.length || names[vertex] == null) {
                throw new IllegalArgumentException(
                    "Route contains a vertex without a valid name: " + vertex);
            }
            routeNames.add(names[vertex]);
        }
        return String.join(" -> ", routeNames);
    }

    public static void main(String[] args) {
        String[] names = {
            "Command Center",
            "Clinic Junction",
            "Shelter Alpha",
            "Bridge Point",
            "Shelter Bravo",
            "School Hall",
            "Shelter Charlie"
        };
        int[] urgentShelters = {2, 4, 6};
        Result result = findOptimalShelterRoute(
            createSampleGraph(), 0, urgentShelters);

        System.out.println("Flood Rescue Route Planner");
        if (!result.feasible()) {
            System.out.println("No feasible rescue route found.");
            return;
        }
        System.out.println("Optimal route: " + formatRoute(result.route(), names));
        System.out.println(
            "Minimum total travel time: " + result.totalMinutes() + " minutes");
    }

    private static Result infeasibleResult() {
        return new Result(INF, Collections.emptyList());
    }

    private static long safeAdd(long left, long right) {
        if (left >= INF || right >= INF || left > INF - right) {
            return INF;
        }
        return left + right;
    }

    private static void validateGraph(List<List<Edge>> graph) {
        Objects.requireNonNull(graph, "Graph cannot be null.");
        if (graph.isEmpty()) {
            throw new IllegalArgumentException("Graph must contain a vertex.");
        }
        for (List<Edge> edges : graph) {
            Objects.requireNonNull(edges, "Adjacency lists cannot be null.");
        }
    }

    private static void validateVertex(
        List<List<Edge>> graph, int vertex, String label) {
        if (vertex < 0 || vertex >= graph.size()) {
            throw new IllegalArgumentException(
                label + " vertex is outside the graph: " + vertex);
        }
    }

    private static void validateStoredEdge(List<List<Edge>> graph, Edge edge) {
        Objects.requireNonNull(edge, "Graph edges cannot be null.");
        validateVertex(graph, edge.to(), "Stored edge");
        if (edge.minutes() <= 0) {
            throw new IllegalArgumentException(
                "Stored edge travel time must be positive.");
        }
    }
}
