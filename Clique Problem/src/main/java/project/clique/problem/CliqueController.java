package project.clique.problem;

import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CliqueController {

    // ui elements from the fxml file
    @FXML private Canvas    graphCanvas;
    @FXML private TextArea  resultsArea;
    @FXML private Label     statusLabel;
    @FXML private RadioButton addVertexMode;
    @FXML private RadioButton addEdgeMode;

    // lists to store graph data
    private final List<double[]>  positions      = new ArrayList<>();
    private final List<String>    labels         = new ArrayList<>();
    private final List<int[]>     edges          = new ArrayList<>();
    private final List<Integer>   cliqueVertices = new ArrayList<>();

    private boolean isVertexMode = true;
    private int     selectedVertex = -1;

    // colors and sizes for drawing
    private static final double R         = 24;
    private static final Color  COLOR_BG  = Color.rgb(240, 244, 255);
    private static final Color  COLOR_GRID= Color.rgb(215, 222, 240);
    private static final Color  COLOR_NODE= Color.rgb(55, 100, 200);
    private static final Color  COLOR_SEL = Color.rgb(240, 160, 20);
    private static final Color  COLOR_CLQ = Color.rgb(40, 168, 60);
    private static final Color  COLOR_EDGE= Color.rgb(110, 130, 175);

    // setup the ui on start
    @FXML
    public void initialize() {
        ToggleGroup group = new ToggleGroup();
        addVertexMode.setToggleGroup(group);
        addEdgeMode.setToggleGroup(group);
        addVertexMode.setSelected(true);
        redraw();
    }

    // handle mouse clicks on the canvas
    @FXML
    private void onCanvasClicked(MouseEvent event) {
        double mx = event.getX();
        double my = event.getY();

        if (isVertexMode) {
            addVertexAt(mx, my);
        } else {
            handleEdgeClick(mx, my);
        }
    }

    // add a new point to the graph
    private void addVertexAt(double x, double y) {
        for (double[] pos : positions) {
            if (distance(x, y, pos[0], pos[1]) < R * 2.2) return;
        }

        int idx = positions.size();
        String label = String.valueOf((char) ('A' + idx % 26)) + (idx < 26 ? "" : String.valueOf(idx / 26 + 1));
        labels.add(label);
        positions.add(new double[]{x, y});
        cliqueVertices.clear();

        redraw();
        statusLabel.setText("Vertices: " + positions.size() + "  |  Edges: " + edges.size());
    }

    // select points to create lines
    private void handleEdgeClick(double x, double y) {
        int clicked = vertexAt(x, y);
        if (clicked == -1) return;

        if (selectedVertex == -1) {
            selectedVertex = clicked;
            statusLabel.setText("'" + labels.get(clicked) + "' selected - now click another");
            redraw();
        } else {
            if (selectedVertex != clicked && !edgeExists(selectedVertex, clicked)) {
                edges.add(new int[]{selectedVertex, clicked});
                cliqueVertices.clear();
            }
            selectedVertex = -1;
            redraw();
            statusLabel.setText("Vertices: " + positions.size() + "  |  Edges: " + edges.size());
        }
    }

    // switch to adding points mode
    @FXML
    private void setAddVertexMode() {
        isVertexMode = true;
        selectedVertex = -1;
        statusLabel.setText("Click to place a vertex.");
        redraw();
    }

    // switch to adding lines mode
    @FXML
    private void setAddEdgeMode() {
        isVertexMode = false;
        selectedVertex = -1;
        statusLabel.setText("Click two vertices to connect them.");
        redraw();
    }

    // load the example social circle
    @FXML
    private void loadSocialNetwork() {
        positions.clear();
        labels.clear();
        edges.clear();
        cliqueVertices.clear();
        selectedVertex = -1;

        String[] names = {"Alice", "Bob", "Carol", "Dave", "Eve", "Frank", "Grace"};
        double cx = graphCanvas.getWidth()  / 2.0;
        double cy = graphCanvas.getHeight() / 2.0;
        double radius = Math.min(cx, cy) - 65;

        for (int i = 0; i < names.length; i++) {
            double angle = 2 * Math.PI * i / names.length - Math.PI / 2;
            positions.add(new double[]{cx + radius * Math.cos(angle), cy + radius * Math.sin(angle)});
            labels.add(names[i]);
        }

        int[][] friendships = {
                {0,1},{0,2},{0,3},{1,2},{1,3},{2,3},{3,4},{3,5},{4,5},{4,6},{5,6}
        };
        for (int[] f : friendships) edges.add(f);

        redraw();
        resultsArea.setText("Social network example loaded.");
        statusLabel.setText("Data loaded. Run an algorithm.");
    }

    // run the simple slow search
    @FXML
    private void runBruteForce() {
        if (positions.size() < 2) return;
        Graph graph = buildGraph();

        long t0 = System.nanoTime();
        List<Integer> clique = CliqueAlgorithm.findMaximumClique(graph);
        long elapsed = System.nanoTime() - t0;

        updateClique(clique);
        showResult("Brute Force", clique, graph, elapsed);
    }

    // run the fast improved search
    @FXML
    private void runBronKerbosch() {
        if (positions.size() < 2) return;
        Graph graph = buildGraph();

        long t0 = System.nanoTime();
        BronKerboschAlgorithm bk = new BronKerboschAlgorithm();
        List<Integer> clique = bk.findMaximumClique(graph);
        long elapsed = System.nanoTime() - t0;

        updateClique(clique);
        showResult("Bron-Kerbosch", clique, graph, elapsed);
    }

    // delete everything from the screen
    @FXML
    private void clearGraph() {
        positions.clear();
        labels.clear();
        edges.clear();
        cliqueVertices.clear();
        selectedVertex = -1;
        resultsArea.clear();
        statusLabel.setText("Graph cleared.");
        redraw();
    }

    // draw the entire graph on canvas
    private void redraw() {
        GraphicsContext gc = graphCanvas.getGraphicsContext2D();
        double w = graphCanvas.getWidth();
        double h = graphCanvas.getHeight();

        gc.setFill(COLOR_BG);
        gc.fillRect(0, 0, w, h);

        gc.setFill(COLOR_GRID);
        for (int x = 20; x < w; x += 30) {
            for (int y = 20; y < h; y += 30) {
                gc.fillOval(x - 1.5, y - 1.5, 3, 3);
            }
        }

        Set<String> cliqueEdgeKeys = new HashSet<>();
        for (int i = 0; i < cliqueVertices.size(); i++) {
            for (int j = i + 1; j < cliqueVertices.size(); j++) {
                int a = cliqueVertices.get(i), b = cliqueVertices.get(j);
                cliqueEdgeKeys.add(Math.min(a, b) + "-" + Math.max(a, b));
            }
        }

        for (int[] edge : edges) {
            double[] p1 = positions.get(edge[0]);
            double[] p2 = positions.get(edge[1]);
            String key = Math.min(edge[0], edge[1]) + "-" + Math.max(edge[0], edge[1]);

            if (cliqueEdgeKeys.contains(key)) {
                gc.setStroke(COLOR_CLQ);
                gc.setLineWidth(4.0);
            } else {
                gc.setStroke(COLOR_EDGE);
                gc.setLineWidth(1.8);
            }
            gc.strokeLine(p1[0], p1[1], p2[0], p2[1]);
        }

        for (int i = 0; i < positions.size(); i++) {
            drawVertex(gc, i);
        }

        if (!cliqueVertices.isEmpty()) {
            drawLegend(gc);
        }
    }

    // draw a single circle with a name
    private void drawVertex(GraphicsContext gc, int i) {
        double[] pos = positions.get(i);
        boolean inClique  = cliqueVertices.contains(i);
        boolean isSelected = (i == selectedVertex);

        gc.setFill(Color.rgb(0, 0, 0, 0.13));
        gc.fillOval(pos[0] - R + 3, pos[1] - R + 4, R * 2, R * 2);

        Color fill = inClique ? COLOR_CLQ : isSelected ? COLOR_SEL : COLOR_NODE;
        gc.setFill(fill);
        gc.fillOval(pos[0] - R, pos[1] - R, R * 2, R * 2);

        gc.setStroke(Color.WHITE);
        gc.setLineWidth(2.5);
        gc.strokeOval(pos[0] - R, pos[1] - R, R * 2, R * 2);

        String name = labels.get(i);
        String display = name.length() > 4 ? name.substring(0, 3) + "." : name;
        double fontSize = display.length() <= 2 ? 14 : (display.length() <= 4 ? 11 : 9);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, fontSize));

        double tx = pos[0] - display.length() * fontSize * 0.30;
        double ty = pos[1] + fontSize * 0.38;
        gc.fillText(display, tx, ty);
    }

    // draw the small info box
    private void drawLegend(GraphicsContext gc) {
        gc.setFill(Color.rgb(40, 168, 60, 0.14));
        gc.fillRoundRect(10, 10, 230, 54, 12, 12);
        gc.setStroke(COLOR_CLQ);
        gc.setLineWidth(1.8);
        gc.strokeRoundRect(10, 10, 230, 54, 12, 12);

        gc.setFill(COLOR_CLQ);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 13));
        gc.fillText("Maximum Clique (size " + cliqueVertices.size() + ")", 20, 32);

        StringBuilder sb = new StringBuilder("{ ");
        for (int i = 0; i < cliqueVertices.size(); i++) {
            sb.append(labels.get(cliqueVertices.get(i)));
            if (i < cliqueVertices.size() - 1) sb.append(", ");
        }
        sb.append(" }");

        gc.setFont(Font.font("Arial", 12));
        gc.fillText(sb.toString(), 20, 52);
    }

    // create a graph object from data
    private Graph buildGraph() {
        int n = positions.size();
        Graph g = new Graph(n);
        for (int i = 0; i < n; i++) g.setLabel(i, labels.get(i));
        for (int[] e : edges) {
            if (e[0] < n && e[1] < n) g.addEdge(e[0], e[1]);
        }
        return g;
    }

    // update the results and refresh screen
    private void updateClique(List<Integer> clique) {
        cliqueVertices.clear();
        cliqueVertices.addAll(clique);
        redraw();
    }

    // print the results in the text area
    private void showResult(String algorithmName, List<Integer> clique, Graph graph, long nanos) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== ").append(algorithmName).append(" ===\n\n");
        sb.append("Size : ").append(clique.size()).append("\n");
        sb.append("People : { ");
        for (int i = 0; i < clique.size(); i++) {
            sb.append(graph.getLabel(clique.get(i)));
            if (i < clique.size() - 1) sb.append(", ");
        }
        sb.append(" }\n");
        sb.append(String.format("Time : %.4f ms%n", nanos / 1_000_000.0));
        resultsArea.setText(sb.toString());
    }

    // find which point was clicked
    private int vertexAt(double x, double y) {
        for (int i = 0; i < positions.size(); i++) {
            double[] p = positions.get(i);
            if (distance(x, y, p[0], p[1]) <= R) return i;
        }
        return -1;
    }

    // check if a line already exists
    private boolean edgeExists(int u, int v) {
        for (int[] e : edges) {
            if ((e[0] == u && e[1] == v) || (e[0] == v && e[1] == u)) return true;
        }
        return false;
    }

    // math helper for distance
    private double distance(double x1, double y1, double x2, double y2) {
        double dx = x1 - x2, dy = y1 - y2;
        return Math.sqrt(dx * dx + dy * dy);
    }
}