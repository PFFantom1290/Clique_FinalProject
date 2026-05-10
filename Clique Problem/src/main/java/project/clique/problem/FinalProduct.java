package project.clique.problem;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

// main class for finding and showing groups from the database
public class FinalProduct extends Application {

    // setup group colors
    private static final Color[] GROUP_COLORS = {
            Color.rgb( 46, 134, 193), Color.rgb( 39, 174,  96),
            Color.rgb(211,  84,   0), Color.rgb(142,  68, 173),
            Color.rgb(192,  57,  43), Color.rgb( 23, 165, 137),
            Color.rgb(211, 158,   0), Color.rgb( 52, 152, 219),
            Color.rgb(231,  76,  60), Color.rgb( 26, 188, 156),
    };

    // database connection settings
    private String dbName = "social_network";
    private String dbHost = "localhost";
    private int    dbPort = 3306;
    private String dbUser = "root";
    private String dbPass = "";

    // variables to store graph data
    private Map<Integer, String>       people;
    private Map<Integer, Set<Integer>> friendships;
    private List<Integer>              personIds;
    private Graph                      graph;
    private List<List<Integer>>        allGroups = new ArrayList<>();
    private final Map<Integer, double[]> vertexPos = new LinkedHashMap<>();

    // ui components
    private Canvas   canvas;
    private TextArea outputArea;
    private Label    statusLabel;
    private VBox     legendBox;

    // start the javafx application
    @Override
    public void start(Stage stage) {
        parseArgs(getParameters().getRaw());
        stage.setTitle("Clique Group Finder - Team 5 | AUK SDT 202");

        BorderPane root = buildLayout();
        stage.setScene(new Scene(root, 1100, 680));
        stage.setResizable(false);
        stage.show();

        loadAndRun();
    }

    // handle command line arguments
    private void parseArgs(List<String> args) {
        if (args.size() >= 1) dbName = args.get(0);
        if (args.size() >= 2) dbHost = args.get(1);
        if (args.size() >= 3) { try { dbPort = Integer.parseInt(args.get(2)); } catch (NumberFormatException ignored) {} }
        if (args.size() >= 4) dbUser = args.get(3);
        if (args.size() >= 5) dbPass = args.get(4);
    }

    // create the screen layout
    private BorderPane buildLayout() {
        VBox header = new VBox(3);
        header.setPadding(new Insets(12, 20, 12, 20));
        header.setStyle("-fx-background-color: #1A3060;");
        Label title = new Label("Clique Group Finder - social_network DB");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 20));
        title.setTextFill(Color.WHITE);
        Label sub = new Label("SDT 202 - Team 5: Ivan Havrylenko, Denys Konovalov - AUK Spring 2026");
        sub.setFont(Font.font("Arial", 11));
        sub.setTextFill(Color.web("#8AACEE"));
        header.getChildren().addAll(title, sub);

        canvas = new Canvas(680, 590);
        StackPane canvasWrap = new StackPane(canvas);
        canvasWrap.setStyle("-fx-background-color: #EEF2FF;");

        VBox panel = new VBox(10);
        panel.setPadding(new Insets(14));
        panel.setPrefWidth(400);
        panel.setStyle("-fx-background-color: white;" +
                "-fx-border-color: #D0D8F0; -fx-border-width: 0 0 0 1;");

        Label panelTitle = new Label("Clique Groups");
        panelTitle.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        panelTitle.setTextFill(Color.web("#1A3060"));

        outputArea = new TextArea();
        outputArea.setEditable(false);
        outputArea.setFont(Font.font("Courier New", 11));
        outputArea.setPrefHeight(340);
        outputArea.setStyle("-fx-control-inner-background: #F8F9FF;");

        statusLabel = new Label("Connecting...");
        Button reload = new Button("Reload from Database");
        reload.setMaxWidth(Double.MAX_VALUE);
        reload.setStyle("-fx-background-color:#1A3060;-fx-text-fill:white;-fx-padding:9;");
        reload.setOnAction(e -> loadAndRun());

        legendBox = new VBox(5);
        ScrollPane legScroll = new ScrollPane(legendBox);
        legScroll.setMaxHeight(120);

        panel.getChildren().addAll(panelTitle, outputArea, statusLabel, reload, new Label("Legend"), legScroll);

        BorderPane root = new BorderPane();
        root.setTop(header);
        root.setCenter(canvasWrap);
        root.setRight(panel);
        return root;
    }

    // load data and run the algorithm
    private void loadAndRun() {
        statusLabel.setText("Connecting...");
        outputArea.clear();
        legendBox.getChildren().clear();

        DatabaseConnection db = new DatabaseConnection(dbHost, dbPort, dbName, dbUser, dbPass);
        try {
            db.connect();
            people      = db.getPeople();
            friendships = db.getFriendships();

            buildGraph();

            allGroups = findAllMaximalCliques();
            allGroups.sort((a, b) -> b.size() != a.size() ? Integer.compare(b.size(), a.size()) : Integer.compare(a.get(0), b.get(0)));

            printGroups();
            computeVertexPositions();
            drawGraph();
            buildLegend();

            statusLabel.setText("Users: " + people.size() + " | Groups: " + allGroups.size());
        } catch (SQLException e) {
            statusLabel.setText("Error: " + e.getMessage());
            drawErrorScreen(e.getMessage());
        } finally {
            db.close();
        }
    }

    // setup the graph structure
    private void buildGraph() {
        personIds = new ArrayList<>(people.keySet());
        Collections.sort(personIds);
        int n = personIds.size();
        graph = new Graph(n);

        Map<Integer, Integer> idToIdx = new HashMap<>();
        for (int i = 0; i < n; i++) {
            int pid = personIds.get(i);
            idToIdx.put(pid, i);
            graph.setLabel(i, people.get(pid));
        }

        for (Map.Entry<Integer, Set<Integer>> entry : friendships.entrySet()) {
            int aIdx = idToIdx.getOrDefault(entry.getKey(), -1);
            if (aIdx < 0) continue;
            for (int friendId : entry.getValue()) {
                int bIdx = idToIdx.getOrDefault(friendId, -1);
                if (bIdx >= 0) graph.addEdge(aIdx, bIdx);
            }
        }
    }

    // find all groups using the algorithm
    private List<List<Integer>> findAllMaximalCliques() {
        List<List<Integer>> raw = new ArrayList<>();
        int n = personIds.size();
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < n; i++) all.add(i);
        bk(new ArrayList<>(), all, new ArrayList<>(), raw);

        List<List<Integer>> result = new ArrayList<>();
        for (List<Integer> group : raw) {
            List<Integer> ids = group.stream().map(personIds::get).sorted().collect(Collectors.toList());
            result.add(ids);
        }
        return result;
    }

    // recursive algorithm steps
    private void bk(List<Integer> clique, List<Integer> cands, List<Integer> excl, List<List<Integer>> result) {
        if (cands.isEmpty() && excl.isEmpty()) {
            if (clique.size() >= 2) result.add(new ArrayList<>(clique));
            return;
        }
        List<Integer> snap = new ArrayList<>(cands);
        for (Integer v : snap) {
            bk(
                    append(clique, v),
                    cands.stream().filter(u -> graph.hasEdge(v, u)).collect(Collectors.toList()),
                    excl.stream().filter(u -> graph.hasEdge(v, u)).collect(Collectors.toList()),
                    result
            );
            cands.remove(v);
            excl.add(v);
        }
    }

    private static List<Integer> append(List<Integer> list, int v) {
        List<Integer> r = new ArrayList<>(list);
        r.add(v);
        return r;
    }

    // show results as text
    private void printGroups() {
        StringBuilder sb = new StringBuilder();
        sb.append("CLIQUE GROUPS - ").append(dbName).append("\n\n");

        if (allGroups.isEmpty()) {
            sb.append("No groups found.");
        } else {
            for (int g = 0; g < allGroups.size(); g++) {
                List<Integer> grp = allGroups.get(g);
                String names = grp.stream().map(id -> people.getOrDefault(id, "id" + id)).collect(Collectors.joining(", "));
                sb.append("Group ").append(g + 1).append(":\n");
                sb.append("  IDs   : ").append(grp).append("\n");
                sb.append("  Names : [").append(names).append("]\n");
                sb.append("  Size  : ").append(grp.size()).append("\n\n");
            }
        }
        outputArea.setText(sb.toString());
    }

    // setup node positions in a random circle
    private void computeVertexPositions() {
        vertexPos.clear();
        int n = personIds.size();
        double cx = 340, cy = 295, r = 240;

        List<Integer> displayOrder = new ArrayList<>(personIds);
        Collections.shuffle(displayOrder, new Random(42));

        for (int i = 0; i < n; i++) {
            double angle = 2 * Math.PI * i / n - Math.PI / 2;
            vertexPos.put(displayOrder.get(i), new double[]{cx + r * Math.cos(angle), cy + r * Math.sin(angle)});
        }
    }

    // draw the circles and lines
    private void drawGraph() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double W = canvas.getWidth(), H = canvas.getHeight();
        gc.setFill(Color.rgb(238, 242, 255));
        gc.fillRect(0, 0, W, H);

        Map<Integer, Integer> pgIdx = new HashMap<>();
        for (int g = 0; g < allGroups.size(); g++)
            for (int pid : allGroups.get(g)) pgIdx.put(pid, g);

        Map<String, Integer> cliqueEdgeGroup = new HashMap<>();
        for (int g = 0; g < allGroups.size(); g++) {
            List<Integer> grp = allGroups.get(g);
            for (int i = 0; i < grp.size(); i++)
                for (int j = i + 1; j < grp.size(); j++) {
                    String k = Math.min(grp.get(i), grp.get(j)) + "-" + Math.max(grp.get(i), grp.get(j));
                    cliqueEdgeGroup.put(k, g);
                }
        }

        Set<String> drawn = new HashSet<>();
        for (Map.Entry<Integer, Set<Integer>> entry : friendships.entrySet()) {
            int a = entry.getKey();
            for (int b : entry.getValue()) {
                if (a >= b) continue;
                String k = Math.min(a, b) + "-" + Math.max(a, b);
                if (drawn.contains(k)) continue;
                drawn.add(k);

                double[] pa = vertexPos.get(a), pb = vertexPos.get(b);
                if (pa == null || pb == null) continue;

                if (cliqueEdgeGroup.containsKey(k)) {
                    gc.setStroke(GROUP_COLORS[cliqueEdgeGroup.get(k) % GROUP_COLORS.length]);
                    gc.setLineWidth(2.8);
                } else {
                    gc.setStroke(Color.rgb(130, 150, 200, 0.30));
                    gc.setLineWidth(1.0);
                }
                gc.strokeLine(pa[0], pa[1], pb[0], pb[1]);
            }
        }

        final double R = 19;
        for (int pid : personIds) {
            double[] p = vertexPos.get(pid);
            int gi = pgIdx.getOrDefault(pid, -1);
            gc.setFill(gi >= 0 ? GROUP_COLORS[gi % GROUP_COLORS.length] : Color.rgb(110, 120, 155));
            gc.fillOval(p[0] - R, p[1] - R, R * 2, R * 2);
            gc.setStroke(Color.WHITE);
            gc.strokeOval(p[0] - R, p[1] - R, R * 2, R * 2);

            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Arial", FontWeight.BOLD, 9));
            gc.setTextAlign(TextAlignment.CENTER);
            String name = people.getOrDefault(pid, "?");
            gc.fillText(name.length() > 5 ? name.substring(0, 4) + "." : name, p[0], p[1] + 4);
        }
    }

    // draw error screen
    private void drawErrorScreen(String msg) {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.rgb(238, 242, 255));
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        gc.setFill(Color.RED);
        gc.fillText("Could not connect to MySQL", canvas.getWidth() / 2, canvas.getHeight() / 2);
    }

    // create the side legend
    private void buildLegend() {
        legendBox.getChildren().clear();
        for (int g = 0; g < allGroups.size(); g++) {
            HBox row = new HBox(8);
            row.getChildren().addAll(new Circle(6, GROUP_COLORS[g % GROUP_COLORS.length]), new Label("G" + (g + 1) + ": " + allGroups.get(g)));
            legendBox.getChildren().add(row);
        }
    }

    // main launch method
    public static void main(String[] args) {
        launch(args);
    }
}