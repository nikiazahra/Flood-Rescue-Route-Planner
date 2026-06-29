import java.util.List;

public class PlannerSelfTest {
    public static void main(String[] args) {
        testSampleShortestPaths();
        testSampleOptimalRoute();
        testNoShelters();
        testSingleShelter();
        testDisconnectedShelter();
        testDuplicateShelterRejected();
        testInvalidRoadRejected();
        System.out.println("All planner self-tests passed (7 tests).");
    }

    static void testSampleShortestPaths() {
        long[] distances = FloodRescueRoutePlanner.dijkstra(
            FloodRescueRoutePlanner.createSampleGraph(), 0);

        assertEquals(0, distances[0], "Start distance should be zero.");
        assertEquals(13, distances[2],
            "Shortest time to Shelter Alpha should be 13 minutes.");
        assertEquals(14, distances[4],
            "Shortest time to Shelter Bravo should be 14 minutes.");

        String[] names = {
            "Command Center", "Clinic Junction", "Shelter Alpha",
            "Bridge Point", "Shelter Bravo", "School Hall", "Shelter Charlie"
        };
        String formatted = FloodRescueRoutePlanner.formatRoute(
            List.of(0, 2, 6, 4, 0), names);
        assertTrue(formatted.equals(
                "Command Center -> Shelter Alpha -> Shelter Charlie"
                    + " -> Shelter Bravo -> Command Center"),
            "The route formatter should use location names and arrows.");
    }

    static void testSampleOptimalRoute() {
        List<List<FloodRescueRoutePlanner.Edge>> graph = sampleGraph();
        FloodRescueRoutePlanner.Result result =
            FloodRescueRoutePlanner.findOptimalShelterRoute(
                graph, 0, new int[] {2, 4, 6});

        assertTrue(result.feasible(), "The sample route should be feasible.");
        assertEquals(47, result.totalMinutes(),
            "The optimal sample round trip should take 47 minutes.");

        List<Integer> route = result.route();
        assertTrue(!route.isEmpty(), "The optimal route should not be empty.");
        assertEquals(5, route.size(),
            "The compressed route should contain the start, three shelters, and return.");
        assertEquals(0, route.get(0),
            "The route should begin at the command center.");
        assertEquals(0, route.get(route.size() - 1),
            "The route should return to the command center.");
        assertEquals(1, occurrenceCount(route, 2),
            "The route should visit Shelter Alpha exactly once.");
        assertEquals(1, occurrenceCount(route, 4),
            "The route should visit Shelter Bravo exactly once.");
        assertEquals(1, occurrenceCount(route, 6),
            "The route should visit Shelter Charlie exactly once.");

        long routeMinutes = 0;
        for (int i = 0; i < route.size() - 1; i++) {
            long[] distances = FloodRescueRoutePlanner.dijkstra(graph, route.get(i));
            routeMinutes += distances[route.get(i + 1)];
        }
        assertEquals(result.totalMinutes(), routeMinutes,
            "The shortest-path cost between consecutive important locations "
                + "should equal the reported total.");
    }

    static void testNoShelters() {
        FloodRescueRoutePlanner.Result result =
            FloodRescueRoutePlanner.findOptimalShelterRoute(
                sampleGraph(), 0, new int[0]);

        assertTrue(result.feasible(), "A route with no shelters should be feasible.");
        assertEquals(0, result.totalMinutes(),
            "A route with no shelters should take zero minutes.");
        assertTrue(result.route().equals(List.of(0, 0)),
            "A route with no shelters should start and end at the command center.");
    }

    static void testSingleShelter() {
        List<List<FloodRescueRoutePlanner.Edge>> graph =
            FloodRescueRoutePlanner.createGraph(2);
        FloodRescueRoutePlanner.addRoad(graph, 0, 1, 7);

        FloodRescueRoutePlanner.Result result =
            FloodRescueRoutePlanner.findOptimalShelterRoute(
                graph, 0, new int[] {1});

        assertTrue(result.feasible(), "A connected single shelter should be feasible.");
        assertEquals(14, result.totalMinutes(),
            "A single shelter should include the return journey.");
        assertTrue(result.route().equals(List.of(0, 1, 0)),
            "A single-shelter route should visit it and return.");
    }

    static void testDisconnectedShelter() {
        List<List<FloodRescueRoutePlanner.Edge>> graph =
            FloodRescueRoutePlanner.createGraph(3);
        FloodRescueRoutePlanner.addRoad(graph, 0, 1, 5);

        FloodRescueRoutePlanner.Result result =
            FloodRescueRoutePlanner.findOptimalShelterRoute(
                graph, 0, new int[] {1, 2});

        assertTrue(!result.feasible(),
            "A disconnected required shelter should be infeasible.");
        assertEquals(FloodRescueRoutePlanner.INF, result.totalMinutes(),
            "An infeasible route should use the INF cost.");
        assertTrue(result.route().isEmpty(),
            "An infeasible route should not contain a partial route.");
    }

    static void testDuplicateShelterRejected() {
        List<List<FloodRescueRoutePlanner.Edge>> graph = sampleGraph();
        assertThrows(IllegalArgumentException.class,
            () -> FloodRescueRoutePlanner.findOptimalShelterRoute(
                graph, 0, new int[] {2, 4, 2}),
            "Duplicate shelters should be rejected.");
    }

    static void testInvalidRoadRejected() {
        List<List<FloodRescueRoutePlanner.Edge>> graph =
            FloodRescueRoutePlanner.createGraph(3);

        assertThrows(IllegalArgumentException.class,
            () -> FloodRescueRoutePlanner.addRoad(graph, -1, 1, 5),
            "A road with an invalid vertex should be rejected.");
        assertThrows(IllegalArgumentException.class,
            () -> FloodRescueRoutePlanner.addRoad(graph, 1, 1, 5),
            "A self-loop road should be rejected.");
        assertThrows(IllegalArgumentException.class,
            () -> FloodRescueRoutePlanner.addRoad(graph, 0, 1, 0),
            "A road with non-positive travel time should be rejected.");
    }

    static void assertEquals(long expected, long actual, String message) {
        if (expected != actual) {
            throw new AssertionError(
                message + " Expected " + expected + " but got " + actual + ".");
        }
    }

    static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    static void assertThrows(
        Class<? extends Throwable> expected, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expected.isInstance(actual)) {
                return;
            }
            throw new AssertionError(
                message + " Expected " + expected.getSimpleName()
                    + " but got " + actual.getClass().getSimpleName() + ".",
                actual);
        }
        throw new AssertionError(
            message + " Expected " + expected.getSimpleName() + " to be thrown.");
    }

    static List<List<FloodRescueRoutePlanner.Edge>> sampleGraph() {
        List<List<FloodRescueRoutePlanner.Edge>> graph =
            FloodRescueRoutePlanner.createGraph(7);
        FloodRescueRoutePlanner.addRoad(graph, 0, 1, 6);
        FloodRescueRoutePlanner.addRoad(graph, 0, 3, 9);
        FloodRescueRoutePlanner.addRoad(graph, 1, 2, 7);
        FloodRescueRoutePlanner.addRoad(graph, 1, 3, 4);
        FloodRescueRoutePlanner.addRoad(graph, 1, 5, 12);
        FloodRescueRoutePlanner.addRoad(graph, 2, 4, 10);
        FloodRescueRoutePlanner.addRoad(graph, 3, 4, 5);
        FloodRescueRoutePlanner.addRoad(graph, 3, 5, 8);
        FloodRescueRoutePlanner.addRoad(graph, 4, 6, 6);
        FloodRescueRoutePlanner.addRoad(graph, 5, 6, 7);
        FloodRescueRoutePlanner.addRoad(graph, 2, 6, 14);
        return graph;
    }

    private static long occurrenceCount(List<Integer> values, int target) {
        return values.stream().filter(value -> value == target).count();
    }
}
