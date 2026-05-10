package project.clique.problem;

import java.util.ArrayList;
import java.util.List;

public class BronKerboschAlgorithm {

    // stores the biggest group found so far
    private List<Integer> maxClique;

    // prepares lists and starts the search
    public List<Integer> findMaximumClique(Graph graph) {
        int n = graph.getVertices();
        maxClique = new ArrayList<>();

        List<Integer> candidates = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            candidates.add(i);
        }

        bronKerbosch(new ArrayList<>(), candidates, new ArrayList<>(), graph);
        return new ArrayList<>(maxClique);
    }

    // recursive function to find cliques
    private void bronKerbosch(List<Integer> clique,
                              List<Integer> candidates,
                              List<Integer> excluded,
                              Graph graph) {

        // update the best result if we find a larger group
        if (candidates.isEmpty() && excluded.isEmpty()) {
            if (clique.size() > maxClique.size()) {
                maxClique = new ArrayList<>(clique);
            }
            return;
        }

        // stop early if the current path cannot beat the best
        if (clique.size() + candidates.size() <= maxClique.size()) {
            return;
        }

        List<Integer> snapshot = new ArrayList<>(candidates);

        for (Integer v : snapshot) {
            List<Integer> newCandidates = new ArrayList<>();
            List<Integer> newExcluded = new ArrayList<>();

            // find connections for the next recursion level
            for (Integer u : candidates) {
                if (graph.hasEdge(v, u)) newCandidates.add(u);
            }
            for (Integer u : excluded) {
                if (graph.hasEdge(v, u)) newExcluded.add(u);
            }

            List<Integer> newClique = new ArrayList<>(clique);
            newClique.add(v);

            bronKerbosch(newClique, newCandidates, newExcluded, graph);

            candidates.remove(v);
            excluded.add(v);
        }
    }
}