package org.generator;

import com.github.javafaker.Faker;

import java.sql.Date;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;

public class DataGenerator {

    private Faker faker = new Faker();
    private Random random = new Random();

    // Na osnovu naziva kolone i tipa, generisi odgovarajucu vrijednost
    public Object generateValue(String columnName, String columnType) {
        String col = columnName.toLowerCase();
        String type = columnType.toUpperCase();

        // --- Prema nazivu kolone ---
        if (col.contains("email")) return faker.internet().emailAddress();
        if (col.contains("first_name") || col.equals("ime")) return faker.name().firstName();
        if (col.contains("last_name") || col.equals("prezime")) return faker.name().lastName();
        if (col.contains("street") || col.contains("adresa")) return faker.address().streetAddress();
        if (col.contains("city") || col.contains("grad")) return faker.address().city();
        if (col.contains("name") || col.contains("naziv") || col.contains("naslov")) return faker.commerce().productName();
        if (col.contains("description") || col.contains("opis")) return faker.lorem().sentence();
        if (col.contains("price") || col.contains("cijena") || col.contains("plata")) {
            return faker.number().randomDouble(2, 1, 1000);
        }
        if (col.contains("quantity") || col.contains("kolicina")) return random.nextInt(100) + 1;
        if (col.contains("date") || col.contains("datum")) {
            return new Timestamp(faker.date().past(365, TimeUnit.DAYS).getTime());
        }

        // --- Prema tipu kolone ---
        if (type.contains("VARCHAR") || type.contains("CHAR") || type.contains("TEXT")) {
            return faker.lorem().word();
        }
        if (type.contains("INT")) return random.nextInt(10000) + 1;
        if (type.contains("DECIMAL") || type.contains("DOUBLE") || type.contains("FLOAT")) {
            return faker.number().randomDouble(2, 1, 1000);
        }
        if (type.contains("DATE") || type.contains("DATETIME") || type.contains("TIMESTAMP")) {
            return new Timestamp(faker.date().past(365, TimeUnit.DAYS).getTime());
        }
        if (type.contains("BIT") || type.contains("BOOL")) {
            return random.nextBoolean();
        }

        // Default
        return faker.lorem().word();
    }

    // Generisi random FK vrijednost - uzima random ID iz liste postojecih ID-eva
    public Object randomFkValue(List<Object> existingIds) {
        if (existingIds == null || existingIds.isEmpty()) return 1;
        return existingIds.get(random.nextInt(existingIds.size()));
    }
}