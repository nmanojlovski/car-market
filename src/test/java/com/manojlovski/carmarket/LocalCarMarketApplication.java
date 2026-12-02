package com.manojlovski.carmarket;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * Runs the app on http://localhost:8080 with its own embedded PostgreSQL, so no database needs to be installed.
 * Data is kept in the .local-db folder between runs; delete that folder to start with an empty database.
 * The "local" profile also adds a few demo cars (see {@link DemoData}).
 * <p>
 * Start it from your IDE (Run on this class), or with: ./mvnw spring-boot:test-run
 */
public class LocalCarMarketApplication {

    private static final File DATA_DIRECTORY = new File(".local-db");

    public static void main(String[] args) throws IOException {
        stopDatabaseLeftFromKilledRun();
        EmbeddedPostgres postgres = EmbeddedPostgres.builder()
                .setDataDirectory(DATA_DIRECTORY)
                .setCleanDataDirectory(false)
                // Embedded PostgreSQL turns these off by default because test databases are thrown away.
                // This one keeps your data, so turn crash safety back on.
                .setServerConfig("fsync", "on")
                .setServerConfig("synchronous_commit", "on")
                .start();

        // The port is picked anew on every run. Printed so you can connect a database tool to it, for example
        // to make yourself an admin (see the README).
        System.out.println("Local database: jdbc:postgresql://localhost:" + postgres.getPort()
                + "/postgres (user postgres, no password)");

        System.setProperty("spring.datasource.url", postgres.getJdbcUrl("postgres", "postgres"));
        System.setProperty("spring.datasource.username", "postgres");
        System.setProperty("spring.datasource.password", "");
        System.setProperty("spring.profiles.active", "local");
        // Devtools restarts re-run the main method, which would try to start the database a second time
        System.setProperty("spring.devtools.restart.enabled", "false");

        CarMarketApplication.main(args);
    }

    // The database is stopped when the app shuts down normally. If the app was killed instead (closing the
    // terminal, a forced stop in the IDE), it keeps running and holds .local-db, so the next start would fail.
    // Stop it the clean way, with the pg_ctl that sits next to the running postgres executable.
    private static void stopDatabaseLeftFromKilledRun() {
        File pidFile = new File(DATA_DIRECTORY, "postmaster.pid");
        if (!pidFile.exists()) {
            return;
        }
        try {
            long pid = Long.parseLong(Files.readAllLines(pidFile.toPath()).get(0).trim());
            String postgresExecutable = ProcessHandle.of(pid)
                    .flatMap(process -> process.info().command())
                    .filter(command -> command.contains("embedded-pg"))
                    .orElse(null);
            if (postgresExecutable == null) {
                return;
            }
            System.out.println("Stopping the database left running by a previous run (PID " + pid + ")");
            String pgCtl = Path.of(postgresExecutable)
                    .resolveSibling(postgresExecutable.endsWith(".exe") ? "pg_ctl.exe" : "pg_ctl").toString();
            new ProcessBuilder(pgCtl, "stop", "-D", DATA_DIRECTORY.getPath(), "-m", "fast")
                    .inheritIO()
                    .start()
                    .waitFor(30, TimeUnit.SECONDS);
        } catch (IOException | RuntimeException e) {
            // Leave it to PostgreSQL to report what is wrong with the data folder
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
