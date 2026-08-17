package org.schema;


import javax.xml.crypto.Data;
import java.sql.*;
import java.util.*;


public class SchemaDiscovery {
    //sluzi za izvlacenje metapodatak iz baze
    private Connection connection;
    private String dbName;  // ← dodaj ovo

    public SchemaDiscovery(Connection connection, String dbName) {  // ← dodaj dbName
        this.connection = connection;
        this.dbName = dbName;
    }

    //vracanje liste svih tabela u bazi
    public List<String> getTableNames() throws SQLException {
        List<String> tables = new ArrayList<>();
        String driverName = connection.getMetaData().getDriverName().toLowerCase();

        if (driverName.contains("postgresql")) {
            // PostgreSQL - koristi information_schema
            Statement stmt = connection.createStatement();
            ResultSet rs = stmt.executeQuery(
                    "SELECT table_name FROM information_schema.tables " +
                            "WHERE table_schema = 'public' AND table_type = 'BASE TABLE'"
            );
            while (rs.next()) {
                tables.add(rs.getString("table_name"));
            }
            rs.close();
            stmt.close();
        } else {
            // MySQL - koristi DatabaseMetaData sa nazivom baze
            DatabaseMetaData meta = connection.getMetaData();
            ResultSet rs = meta.getTables(dbName, null, "%", new String[]{"TABLE"});
            while (rs.next()) {
                tables.add(rs.getString("TABLE_NAME"));
            }
            rs.close();
        }

        return tables;
    }
    public Map<String, String> getColumns(String tableName) throws SQLException {
        Map<String, String> columns = new LinkedHashMap<>();
        DatabaseMetaData meta = connection.getMetaData();

        String schema = getSchema();  // ← dodaj helper metodu

        ResultSet rs = meta.getColumns(null, schema, tableName, null);
        while (rs.next()) {
            columns.put(rs.getString("COLUMN_NAME"), rs.getString("TYPE_NAME"));
        }
        rs.close();
        return columns;
    }

    public Map<String, String> getForeignKeys(String tableName) throws SQLException {
        Map<String, String> foreignKeys = new HashMap<>();
        DatabaseMetaData meta = connection.getMetaData();

        ResultSet rs = meta.getImportedKeys(null, getSchema(), tableName);
        while (rs.next()) {
            foreignKeys.put(rs.getString("FKCOLUMN_NAME"), rs.getString("PKTABLE_NAME"));
        }
        rs.close();
        return foreignKeys;
    }

    // Helper metoda
    private String getSchema() throws SQLException {
        String driverName = connection.getMetaData().getDriverName().toLowerCase();
        if (driverName.contains("postgresql")) {
            return "public";
        }
        return dbName;
    }
    // Dodaj na kraj SchemaDiscovery klase:

    public Map<String, Set<String>> buildDependencyMap(List<String> tableNames) throws SQLException {
        Map<String, Set<String>> dependencies = new HashMap<>();

        for (String table : tableNames) {
            // Svaka tabela pocinje sa praznim setom zavisnosti
            dependencies.put(table, new HashSet<>());

            // Dodaj FK zavisnosti
            Map<String, String> fks = getForeignKeys(table);
            for (String parentTable : fks.values()) {
                // Tabela zavisi od parentTable, ali samo ako je parentTable u nasoj listi
                if (tableNames.contains(parentTable)) {
                    dependencies.get(table).add(parentTable);
                }
            }
        }

        return dependencies;
    }

}
