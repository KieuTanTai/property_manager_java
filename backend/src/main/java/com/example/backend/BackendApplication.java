package com.example.backend;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts every backend service from the Maven reactor as an independent JVM. */
@SpringBootApplication
public final class BackendApplication {
    private static final Map<String, Integer> SERVICES = new LinkedHashMap<>();
    private static final Map<String, Process> CHILDREN = new LinkedHashMap<>();
    private static Path processManifest;

    static {
        SERVICES.put("identity", 7048);
        SERVICES.put("premise", 7081);
        SERVICES.put("contract", 7255);
        SERVICES.put("ticketandnotification", 7092);
        SERVICES.put("gateway", 7002);
    }

    private BackendApplication() { }

    public static void main(String[] args) throws Exception {
        Path root = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        if (!Files.isRegularFile(root.resolve("pom.xml")) || !Files.isDirectory(root.resolve("gateway"))) {
            throw new IllegalStateException("Run this launcher from the backend project root.");
        }

        processManifest = root.resolve(".backend-module-processes");
        Runtime.getRuntime().addShutdownHook(new Thread(BackendApplication::stopChildren, "backend-shutdown"));
        stopRecordedModuleProcesses();
        stopOrphanedModuleProcesses(root);
        buildServiceJars(root);
        startServices(root);
        monitorChildren();
    }

    private static void stopRecordedModuleProcesses() throws IOException, InterruptedException {
        if (processManifest == null || !Files.isRegularFile(processManifest)) return;
        for (String line : Files.readAllLines(processManifest)) {
            String[] fields = line.split("\\|", 2);
            if (fields.length != 2) continue;
            try {
                long pid = Long.parseLong(fields[0]);
                Instant startedAt = Instant.parse(fields[1]);
                ProcessHandle.of(pid).filter(ProcessHandle::isAlive).filter(process -> process.info().startInstant()
                        .map(startedAt::equals).orElse(false)).ifPresent(process -> {
                    try {
                        System.out.printf("Stopping previously recorded backend process (PID %d)%n", process.pid());
                        stopProcessTree(process);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("Interrupted while stopping backend process " + process.pid(), ex);
                    }
                });
            } catch (NumberFormatException | java.time.format.DateTimeParseException ignored) {
                // Ignore malformed or obsolete manifest rows.
            }
        }
        Files.deleteIfExists(processManifest);
    }

    private static void saveProcessManifest() throws IOException {
        if (processManifest == null) return;
        List<String> lines = new ArrayList<>();
        for (Process process : CHILDREN.values()) {
            process.toHandle().info().startInstant().ifPresent(startedAt ->
                    lines.add(process.pid() + "|" + startedAt));
        }
        Files.write(processManifest, lines);
    }

    /** Stop module JVMs left behind when the launcher was force-killed. */
    private static void stopOrphanedModuleProcesses(Path root) throws InterruptedException {
        List<ProcessHandle> orphans = new ArrayList<>();
        for (String name : SERVICES.keySet()) {
            Path jar = root.resolve(name).resolve("target").resolve(name + "-0.0.1-SNAPSHOT.jar")
                    .toAbsolutePath().normalize();
            String expectedJar = jar.toString().toLowerCase(java.util.Locale.ROOT);
            ProcessHandle.allProcesses().forEach(process -> process.info().commandLine().ifPresent(commandLine -> {
                String command = commandLine.toLowerCase(java.util.Locale.ROOT);
                if (process.pid() != ProcessHandle.current().pid()
                        && command.contains("-jar")
                        && command.contains(expectedJar)) {
                    orphans.add(process);
                }
            }));
        }

        for (ProcessHandle orphan : orphans) {
            System.out.printf("Stopping leftover backend module process (PID %d)%n", orphan.pid());
            stopProcessTree(orphan);
        }
    }

    private static void buildServiceJars(Path root) throws IOException, InterruptedException {
        List<String> args = List.of(
                "-pl", "gateway,identity,premise,contract,ticketandnotification", "-am", "clean", "package",
                "-DskipTests", "-Dmaven.test.skip=true", "-Dmaven.compiler.fork=true");
        List<String> command = new ArrayList<>();
        if (isWindows()) {
            command.add("cmd.exe");
            command.add("/c");
            command.add("mvn");
        } else {
            command.add("mvn");
        }
        command.addAll(args);
        System.out.println("Building backend services before startup...");
        int exitCode = new ProcessBuilder(command).directory(root.toFile()).inheritIO().start().waitFor();
        if (exitCode != 0) {
            throw new IllegalStateException("Maven could not package the backend services (exit code " + exitCode + ").");
        }
    }

    private static void startServices(Path root) throws IOException, InterruptedException {
        for (Map.Entry<String, Integer> service : SERVICES.entrySet()) {
            String name = service.getKey();
            Path serviceDir = root.resolve(name);
            Path jar = serviceDir.resolve("target").resolve(name + "-0.0.1-SNAPSHOT.jar");
            if (!Files.isRegularFile(jar)) {
                throw new IllegalStateException("Packaged service JAR was not created: " + jar);
            }

            List<String> command = new ArrayList<>(List.of("java", "-jar", jar.toString()));
            if (service.getValue() > 0) {
                command.add("--server.port=" + service.getValue());
            }
            ProcessBuilder builder = new ProcessBuilder(command).directory(serviceDir.toFile()).inheritIO();
            Map<String, String> env = builder.environment();
            env.put("RABBITMQ_HOST_NAME", "localhost");
            env.put("RABBITMQ_PORT", "5672");
            env.put("RABBITMQ_USER_NAME", "myuser");
            env.put("RABBITMQ_PASSWORD", "secret");
            env.put("SPRING_DOCKER_COMPOSE_ENABLED", "false");
            String internalKey = System.getenv().getOrDefault("INTERNAL_GATEWAY_API_KEY", "local-development-internal-gateway-key");
            if (name.equals("identity") || name.equals("gateway") || name.equals("contract") || name.equals("ticketandnotification")) {
                env.put("INTERNAL_GATEWAY_API_KEY", internalKey);
            }
            if (name.equals("premise") || name.equals("contract")) env.put("INTERNAL_API_KEY", internalKey);
            if (name.equals("premise")) env.put("PREMISE_HTTP_PORT", "5038");
            if (name.equals("contract")) env.put("PREMISE_BASE_URL", "http://localhost:5038");
            if (name.equals("gateway")) {
                env.put("MODULE_IDENTITY_URL", "http://localhost:5143");
                env.put("MODULE_CONTRACT_URL", "http://localhost:5218");
                env.put("MODULE_PREMISE_URL", "http://localhost:5038");
                env.put("MODULE_TICKET_NOTIFICATION_URL", "http://localhost:5000");
            }
            Process process = builder.start();
            CHILDREN.put(name, process);
            saveProcessManifest();
            System.out.printf("Started %s (PID %d)%n", name, process.pid());
            if (name.equals("identity") || name.equals("premise") || name.equals("contract") || name.equals("ticketandnotification") || name.equals("gateway")) {
                waitForPort(name, service.getValue(), process);
            }
        }
        System.out.println("All backend module processes have been launched. Press Ctrl+C to stop them.");
    }

    private static void waitForPort(String service, int port, Process process) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(120);
        while (System.nanoTime() < deadline) {
            if (!process.isAlive()) throw new IllegalStateException(service + " stopped during startup (exit code " + process.exitValue() + ").");
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress("127.0.0.1", port), 500);
                return;
            } catch (IOException ignored) {
                TimeUnit.MILLISECONDS.sleep(500);
            }
        }
        throw new IllegalStateException(service + " did not start listening on port " + port + " within 120 seconds.");
    }

    private static void monitorChildren() throws InterruptedException {
        while (true) {
            for (Map.Entry<String, Process> child : CHILDREN.entrySet()) {
                Process process = child.getValue();
                if (!process.isAlive()) {
                    throw new IllegalStateException(child.getKey() + " module stopped unexpectedly (exit code " + process.exitValue() + ").");
                }
            }
            TimeUnit.SECONDS.sleep(1);
        }
    }

    private static void stopChildren() {
        boolean allStopped = true;
        for (Process process : CHILDREN.values()) {
            if (!process.isAlive()) continue;
            System.out.printf("Stopping backend module process (PID %d)%n", process.pid());
            try {
                stopProcessTree(process.toHandle());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                process.destroyForcibly();
                allStopped = false;
            } catch (RuntimeException ex) {
                System.err.printf("Could not stop backend module process PID %d: %s%n", process.pid(), ex.getMessage());
                allStopped = false;
            }
        }
        if (allStopped && processManifest != null) {
            try {
                Files.deleteIfExists(processManifest);
            } catch (IOException ex) {
                System.err.println("Could not remove backend process manifest: " + ex.getMessage());
            }
        }
    }

    private static void stopProcessTree(ProcessHandle process) throws InterruptedException {
        if (!process.isAlive()) return;
        if (isWindows()) {
            try {
                Process killer = new ProcessBuilder("taskkill.exe", "/PID", Long.toString(process.pid()), "/T", "/F")
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start();
                if (!killer.waitFor(10, TimeUnit.SECONDS)) killer.destroyForcibly();
            } catch (IOException ex) {
                System.err.printf("taskkill failed for process PID %d: %s%n", process.pid(), ex.getMessage());
                process.destroyForcibly();
            }
        } else {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly();
        }
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (process.isAlive() && System.nanoTime() < deadline) TimeUnit.MILLISECONDS.sleep(100);
        if (process.isAlive()) {
            process.destroyForcibly();
            deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (process.isAlive() && System.nanoTime() < deadline) TimeUnit.MILLISECONDS.sleep(100);
        }
        if (process.isAlive()) {
            throw new IllegalStateException("Process PID " + process.pid() + " did not stop.");
        }
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }
}
