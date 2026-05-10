package project.clique.problem;

import java.util.ArrayList;
import java.util.List;

public class Graph {

    private final int vertices;
    private final boolean[][] adjacencyMatrix;
    private final List<String> vertexLabels;

    // setup the graph size
    public Graph(int vertices) {
        this.vertices = vertices;
        this.adjacencyMatrix = new boolean[vertices][vertices];
        this.vertexLabels = new ArrayList<>();

        for (int i = 0; i < vertices; i++) {
            vertexLabels.add(String.valueOf((char) ('A' + i)));
        }
    }

    // add a line between points
    public void addEdge(int u, int v) {
        if (u < 0 || v < 0 || u >= vertices || v >= vertices || u == v) return;
        adjacencyMatrix[u][v] = true;
        adjacencyMatrix[v][u] = true;
    }

    // check if a connection exists
    public boolean hasEdge(int u, int v) {
        if (u < 0 || v < 0 || u >= vertices || v >= vertices) return false;
        return adjacencyMatrix[u][v];
    }

    public int getVertices() {
        return vertices;
    }

    // get the point name
    public String getLabel(int v) {
        return vertexLabels.get(v);
    }

    // set the point name
    public void setLabel(int v, String label) {
        vertexLabels.set(v, label);
    }
}