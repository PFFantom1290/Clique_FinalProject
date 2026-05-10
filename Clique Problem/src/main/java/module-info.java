module project.clique.problem {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens project.clique.problem to javafx.fxml;
    exports project.clique.problem;
}