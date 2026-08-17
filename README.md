# Parallel Database Population Tool

A Java tool that connects to an existing MySQL or PostgreSQL database, automatically discovers its schema (tables, columns, foreign keys), computes a safe fill order via topological sort, and populates every table with fake data **in parallel**, respecting foreign-key dependencies — while measuring how long the whole process takes. Built for the *Computer Systems Performance* course to study the effect of parallelism on bulk data generation.

## Table of Contents

- [How It Works](#how-it-works)
- [Prerequisites](#prerequisites)
- [Setup](#setup)
- [Running](#running)
- [Project Structure](#project-structure)

## How It Works

1. **Schema discovery** (`SchemaDiscovery`) — connects via JDBC and reads table names, columns, and foreign keys from the database's metadata (`information_schema` on PostgreSQL, `DatabaseMetaData` on MySQL).
2. **Dependency resolution** (`DependencyGraph`) — runs Kahn's topological sort over the foreign-key graph, grouping tables into levels where every table in a level can be populated independently of the others in that same level (all their FK parents are in earlier levels).
3. **Parallel population** (`ParallelExecutor` + `TablePopulator`) — for each level, spins up a fixed thread pool (4 threads) where each thread opens its own JDBC connection and inserts rows into one table using batched `PreparedStatement` inserts (batch size 100). Foreign-key columns are filled with random IDs sampled from the already-populated parent table.
4. **Fake data generation** (`DataGenerator`) — uses [JavaFaker](https://github.com/DiUS/java-faker) to produce realistic values based on column name (`email`, `first_name`, `city`, `price`, `date`, ...) or, failing that, the SQL column type (`VARCHAR`, `INT`, `DECIMAL`, `TIMESTAMP`, `BOOL`, ...).
5. **Persistence layer** (`DataBaseConfig`) — builds both a raw JDBC `Connection` (used for schema discovery and inserts) and a Hibernate `SessionFactory` (configured with the right dialect/driver per database type and a JDBC batch size of 100).

The whole run is timed end-to-end so you can compare how the population time scales with row count, table count, and dependency depth.

## Prerequisites

- Java 26 (JDK)
- Maven
- A running MySQL or PostgreSQL instance with the target database schema already created (tables + foreign keys, no data required)

## Setup

```bash
cd prsProjekat
mvn clean install
```

Dependencies (pulled automatically by Maven): Hibernate Core, JavaFaker, PostgreSQL JDBC driver, MySQL Connector/J.

## Running

```bash
mvn compile exec:java -Dexec.mainClass=org.Main
```

The program prompts interactively for connection and run parameters:

| Prompt | Description | Example |
|---|---|---|
| Tip baze (mysql/postgresql) | Target database type | `postgresql` |
| Host | Database host | `localhost` |
| Port | Database port | `5432` |
| Naziv baze | Database name | `mydb` |
| Korisnicko ime | Database username | `postgres` |
| Lozinka | Database password | — |
| Broj redova po tabeli | Rows to generate per table | `10000` |

Output shows the computed dependency levels, per-table start/end timestamps and duration as each table is populated, and the total elapsed time for the run.

## Project Structure

```
prsProjekat/
├── pom.xml
└── src/main/java/org/
    ├── Main.java                    # Entry point — collects input, orchestrates the run
    ├── config/
    │   └── DataBaseConfig.java      # JDBC connection + Hibernate SessionFactory setup
    ├── schema/
    │   ├── SchemaDiscovery.java     # Reads tables/columns/foreign keys via JDBC metadata
    │   └── DependencyGraph.java     # Kahn's algorithm — computes parallel-safe fill levels
    ├── generator/
    │   ├── DataGenerator.java       # Fake value generation (JavaFaker) per column name/type
    │   └── TablePopulator.java      # Batched inserts for one table
    └── parallel/
        └── ParallelExecutor.java    # Thread pool execution per dependency level
```

## Author

Created as a project for the Computer Systems Performance course.
