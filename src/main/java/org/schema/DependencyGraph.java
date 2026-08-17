package org.schema;

import java.util.*;

public class DependencyGraph {

    // Kahn-ov algoritam topoloskog sortiranja
    // Ulaz: mapa tabela -> lista tabela od kojih zavisi
    // Izlaz: lista nivoa (svaki nivo je lista tabela koje se mogu puniti paralelno)
    public List<List<String>> computeLevels(Map<String, Set<String>> dependencies) {

        // Kopiraj da ne mijenjamo original
        Map<String, Set<String>> deps = new HashMap<>();
        for (Map.Entry<String, Set<String>> entry : dependencies.entrySet()) {
            deps.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }

        List<List<String>> levels = new ArrayList<>();

        while (!deps.isEmpty()) {
            // Pronadji sve tabele koje trenutno nemaju zavisnosti
            List<String> currentLevel = new ArrayList<>();
            for (Map.Entry<String, Set<String>> entry : deps.entrySet()) {
                if (entry.getValue().isEmpty()) {
                    currentLevel.add(entry.getKey());
                }
            }

            // Ako nema tabela bez zavisnosti, a jos ima tabela -> ciklicna zavisnost
            if (currentLevel.isEmpty()) {
                System.out.println("UPOZORENJE: Ciklicna zavisnost detektovana!");
                System.out.println("Preostale tabele: " + deps.keySet());
                break;
            }

            // Dodaj nivo u rezultat
            levels.add(currentLevel);

            // Ukloni obradjene tabele iz mape i iz zavisnosti ostalih
            for (String table : currentLevel) {
                deps.remove(table);
            }
            for (Set<String> remaining : deps.values()) {
                remaining.removeAll(currentLevel);
            }
        }

        return levels;
    }
}