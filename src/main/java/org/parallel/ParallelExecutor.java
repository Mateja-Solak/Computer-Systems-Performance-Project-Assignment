package org.parallel;

import org.config.DataBaseConfig;
import org.schema.SchemaDiscovery;
import org.generator.TablePopulator;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class ParallelExecutor {

    private DataBaseConfig dbConfig;  // ← promjena, cuvamo config umjesto konekcije
    private int rowCount;
    private static final int THREAD_COUNT = 4;

    public ParallelExecutor(DataBaseConfig dbConfig, int rowCount) {
        this.dbConfig = dbConfig;
        this.rowCount = rowCount;
    }

    public void execute(List<List<String>> levels) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);

        for (int i = 0; i < levels.size(); i++) {
            List<String> level = levels.get(i);
            System.out.println("\n--- Nivo " + i + " (paralelno): " + level + " ---");

            List<Future<?>> futures = new ArrayList<>();

            for (String tableName : level) {
                Future<?> future = executor.submit(() -> {
                    // Svaka nit otvara svoju konekciju!
                    try (Connection conn = dbConfig.buildConnection()) {
                        SchemaDiscovery discovery = new SchemaDiscovery(conn, dbConfig.getDbName());
                        TablePopulator populator = new TablePopulator(conn, discovery);
                        populator.populate(tableName, rowCount);
                    } catch (Exception e) {
                        System.out.println("Greska pri punjenju tabele "
                                + tableName + ": " + e.getMessage());
                    }
                });
                futures.add(future);
            }

            for (Future<?> future : futures) {
                try {
                    future.get();
                } catch (ExecutionException e) {
                    System.out.println("Greska: " + e.getMessage());
                }
            }

            System.out.println("--- Nivo " + i + " zavrsен ---");
        }

        executor.shutdown();
    }
}