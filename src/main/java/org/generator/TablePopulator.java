package org.generator;

import org.generator.DataGenerator;
import org.schema.SchemaDiscovery;

import java.sql.*;
import java.util.*;

public class TablePopulator {

    private Connection connection;
    private SchemaDiscovery discovery;
    private DataGenerator generator;
    private static final int BATCH_SIZE = 100;

    public TablePopulator(Connection connection, SchemaDiscovery discovery) {
        this.connection = connection;
        this.discovery = discovery;
        this.generator = new DataGenerator();
    }

    public void populate(String tableName, int rowCount) throws SQLException {
        System.out.println("[START] Tabela: " + tableName +
                " | Vrijeme: " + new Timestamp(System.currentTimeMillis()));

        long startTime = System.currentTimeMillis();

        // Uzmi kolone i FK za ovu tabelu
        Map<String, String> columns = discovery.getColumns(tableName);
        Map<String, String> foreignKeys = discovery.getForeignKeys(tableName);

        // Za svaku FK kolonu ucitaj postojece ID-eve iz roditeljske tabele
        Map<String, List<Object>> fkValues = new HashMap<>();
        for (Map.Entry<String, String> fk : foreignKeys.entrySet()) {
            String fkColumn = fk.getKey();
            String parentTable = fk.getValue();
            fkValues.put(fkColumn, loadExistingIds(parentTable));
        }

        // Izgradi INSERT upit
        String sql = buildInsertSql(tableName, columns);
        boolean initialAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < rowCount; i++) {
                int paramIndex = 1;

                for (Map.Entry<String, String> col : columns.entrySet()) {
                    String colName = col.getKey();
                    String colType = col.getValue();

                    // Preskoči auto-increment ID kolone
                    if (colName.equalsIgnoreCase("id")) {
                        continue;
                    }

                    Object value;
                    if (fkValues.containsKey(colName)) {
                        // FK kolona - uzmi random postojeci ID
                        value = generator.randomFkValue(fkValues.get(colName));
                    } else {
                        // Obicna kolona - generisi vrijednost
                        value = generator.generateValue(colName, colType);
                    }

                    ps.setObject(paramIndex++, value);
                }

                ps.addBatch();

                // Svakih BATCH_SIZE redova, posalji u bazu
                if ((i + 1) % BATCH_SIZE == 0) {
                    ps.executeBatch();
                    connection.commit();
                    ps.clearBatch();
                }
            }

            // Posalji ostatak
            ps.executeBatch();
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(initialAutoCommit);
        }

        long endTime = System.currentTimeMillis();
        System.out.println("[END]   Tabela: " + tableName +
                " | Vrijeme: " + new Timestamp(endTime) +
                " | Trajanje: " + (endTime - startTime) + "ms");
    }

    // Ucitaj sve postojece ID-eve iz tabele (za FK)
    private List<Object> loadExistingIds(String tableName) throws SQLException {
        List<Object> ids = new ArrayList<>();
        Statement stmt = connection.createStatement();
        ResultSet rs = stmt.executeQuery("SELECT id FROM " + tableName);
        while (rs.next()) {
            ids.add(rs.getObject(1));
        }
        rs.close();
        stmt.close();
        return ids;
    }

    // Izgradi INSERT SQL bez id kolone
    private String buildInsertSql(String tableName, Map<String, String> columns) {
        StringBuilder cols = new StringBuilder();
        StringBuilder placeholders = new StringBuilder();

        for (String colName : columns.keySet()) {
            if (colName.equalsIgnoreCase("id")) continue;
            if (cols.length() > 0) {
                cols.append(", ");
                placeholders.append(", ");
            }
            cols.append(colName);
            placeholders.append("?");
        }

        return "INSERT INTO " + tableName +
                " (" + cols + ") VALUES (" + placeholders + ")";
    }
}