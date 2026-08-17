package org;

import org.config.DataBaseConfig;
import org.hibernate.SessionFactory;
import org.hibernate.Session;
import org.parallel.ParallelExecutor;
import org.schema.DependencyGraph;
import org.schema.SchemaDiscovery;

import java.sql.Connection;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
    //hibenate hql(hibernate query language )
    //jdbc koristi jdbc drivere
public class Main {
    public static void main(String[] args) throws InterruptedException {
        Scanner scanner = new Scanner(System.in);

        System.out.print("Tip baze (mysql/postgresql): ");
        String dbType = scanner.nextLine();

        System.out.print("Host (npr. localhost): ");
        String host = scanner.nextLine();

        System.out.print("Port (npr. 3306): ");
        String port = scanner.nextLine();

        System.out.print("Naziv baze: ");
        String dbName = scanner.nextLine();

        System.out.print("Korisnicko ime: ");
        String username = scanner.nextLine();

        System.out.print("Lozinka: ");
        String password = scanner.nextLine();

        System.out.print("Broj redova po tabeli (npr. 10000): ");
        int rowCount = Integer.parseInt(scanner.nextLine());

        System.out.println("\nPovezujem se...");

        try {
            DataBaseConfig dbConfig = new DataBaseConfig(
                    host, port, dbName, username, password, dbType
            );
            SessionFactory factory = dbConfig.buildSessionFactory();
            try {
                System.out.println("Uspjesno povezan!\n");

                List<List<String>> levels;
                try (Session discoverySession = factory.openSession()) {
                    Connection conn = dbConfig.buildConnection();
                    SchemaDiscovery discovery = new SchemaDiscovery(conn, dbName);
                    DependencyGraph graph = new DependencyGraph();

                    List<String> tabele = discovery.getTableNames();
                    Map<String, Set<String>> dependencies = discovery.buildDependencyMap(tabele);
                    levels = graph.computeLevels(dependencies);

                    System.out.println("Redoslijed punjenja:");
                    for (int i = 0; i < levels.size(); i++) {
                        System.out.println("  Nivo " + i + ": " + levels.get(i));
                    }
                }

                System.out.println("\nPocinje paralelno punjenje...");
                long ukupnoStart = System.currentTimeMillis();

                ParallelExecutor executor = new ParallelExecutor(dbConfig, rowCount);
                executor.execute(levels);

                long ukupnoEnd = System.currentTimeMillis();
                System.out.println("\nUkupno trajanje: " + (ukupnoEnd - ukupnoStart) + "ms");
            } finally {
                factory.close();
            }

        } catch (Exception e) {
            System.out.println("Greska: " + e.getMessage());
            e.printStackTrace();
        }
    }
}