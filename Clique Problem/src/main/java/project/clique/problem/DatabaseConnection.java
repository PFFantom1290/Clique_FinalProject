package project.clique.problem;

import java.sql.*;
import java.util.*;

public class DatabaseConnection {

    private final String host;
    private final int    port;
    private final String database;
    private final String user;
    private final String password;

    private Connection connection;

    // setup connection parameters
    public DatabaseConnection(String host, int port,
                              String database, String user, String password) {
        this.host     = host;
        this.port     = port;
        this.database = database;
        this.user     = user;
        this.password = password;
    }

    // default connection for xampp
    public DatabaseConnection(String database) {
        this("localhost", 3306, database, "root", "");
    }

    // opening the database connection
    public void connect() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver not found.", e);
        }

        String url = String.format(
                "jdbc:mysql://%s:%d/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                host, port, database);

        connection = DriverManager.getConnection(url, user, password);
    }

    // closing the database connection
    public void close() {
        if (connection != null) {
            try { connection.close(); } catch (SQLException ignored) {}
            connection = null;
        }
    }

    // getting people list from database
    public Map<Integer, String> getPeople() throws SQLException {
        requireConnection();
        Map<Integer, String> people = new LinkedHashMap<>();
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name FROM people ORDER BY id")) {
            while (rs.next()) {
                people.put(rs.getInt("id"), rs.getString("name").trim());
            }
        }
        return people;
    }

    // getting friendship list from database
    public Map<Integer, Set<Integer>> getFriendships() throws SQLException {
        requireConnection();
        Map<Integer, Set<Integer>> adj = new HashMap<>();

        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery("SELECT person_id, friend_id FROM friendships")) {

            while (rs.next()) {
                int u = rs.getInt("person_id");
                int v = rs.getInt("friend_id");

                adj.computeIfAbsent(u, k -> new HashSet<>()).add(v);
                adj.computeIfAbsent(v, k -> new HashSet<>()).add(u);
            }
        }
        return adj;
    }

    // check if connected
    private void requireConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            throw new SQLException("No active connection. Call connect() first.");
        }
    }

    public boolean isConnected() {
        try { return connection != null && !connection.isClosed(); }
        catch (SQLException e) { return false; }
    }
}