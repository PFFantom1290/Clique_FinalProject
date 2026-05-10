package project.clique.problem;

import java.util.ArrayList;
import java.util.List;

public class CliqueAlgorithm {

    // checks if everyone in the group is connected
    public static boolean isClique(List<Integer> subset, Graph graph) {
        for (int i = 0; i < subset.size(); i++) {
            for (int j = i + 1; j < subset.size(); j++) {
                if (!graph.hasEdge(subset.get(i), subset.get(j))) {
                    return false;
                }
            }
        }
        return true;
    }

    // finds the biggest group by checking all options
    public static List<Integer> findMaximumClique(Graph graph) {
        int n = graph.getVertices();
        List<Integer> bestClique = new ArrayList<>();

        // loop through every possible combination
        for (int mask = 1; mask < (1 << n); mask++) {
            List<Integer> subset = new ArrayList<>();

            for (int i = 0; i < n; i++) {
                if ((mask & (1 << i)) != 0) {
                    subset.add(i);
                }
            }

            // keep the largest group found so far
            if (isClique(subset, graph) && subset.size() > bestClique.size()) {
                bestClique = new ArrayList<>(subset);
            }
        }

        return bestClique;
    }
}