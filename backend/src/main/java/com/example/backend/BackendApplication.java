package com.example.backend;

import java.io.BufferedWriter;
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
import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.TRUNCATE_EXISTING;
import static java.nio.file.StandardOpenOption.WRITE;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts every backend service from the Maven reactor as an independent JVM. */
@SpringBootApplication
public final class BackendApplication {
    private static final Map<String, List<PortBinding>> SERVICES = new LinkedHashMap<>();
    private static final Map<String, Process> CHILDREN = new LinkedHashMap<>();
    private static final String DEFAULT_INTERNAL_GATEWAY_API_KEY = "local-development-internal-gateway-key";
    private static Path processManifest;
    private static BufferedWriter runLog;

    static {
        SERVICES.put("identity", List.of(new PortBinding(7048, "https"), new PortBinding(5143, "http")));
        SERVICES.put("chatbot", List.of(new PortBinding(8001, "http")));
        SERVICES.put("premise", List.of(new PortBinding(7081, "https"), new PortBinding(5038, "http")));
        SERVICES.put("payment", List.of(new PortBinding(5144, "http")));
        SERVICES.put("contract", List.of(new PortBinding(7255, "https"), new PortBinding(5218, "http")));
        SERVICES.put("ticketandnotification", List.of(new PortBinding(7092, "https"), new PortBinding(5000, "http")));
        SERVICES.put("gateway", List.of(new PortBinding(7002, "https"), new PortBinding(5116, "http")));
    }

    private BackendApplication() { }

    public static void main(String[] args) throws Exception {
        Path root = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        if (!Files.isRegularFile(root.resolve("pom.xml")) || !Files.isDirectory(root.resolve("gateway"))) {
            throw new IllegalStateException("Run this launcher from the backend project root.");
        }

        Path logPath = root.resolve("backend-run.log");
        runLog = Files.newBufferedWriter(logPath, java.nio.charset.StandardCharsets.UTF_8,
                CREATE, TRUNCATE_EXISTING, WRITE);
        log("RUN_START launcherPid=" + ProcessHandle.current().pid() + " logFile=" + logPath);
        processManifest = root.resolve(".backend-module-processes");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                stopChildren();
            } finally {
                closeRunLog();
            }
        }, "backend-shutdown"));
        try {
            stopRecordedModuleProcesses();
            stopOrphanedModuleProcesses(root);
            buildServiceJars(root);
            startServices(root);
            monitorChildren();
        } catch (Exception ex) {
            log("RUN_FAILED type=" + ex.getClass().getSimpleName() + " reason=" + ex.getMessage());
            throw ex;
        }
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
                        log("STOPPING_RECORDED_PROCESS pid=" + process.pid());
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

        Path workerJar = root.resolve("ticketandnotification").resolve("target")
                .resolve("ticketandnotification-0.0.1-SNAPSHOT-worker.jar").toAbsolutePath().normalize();
        String expectedWorkerJar = workerJar.toString().toLowerCase(java.util.Locale.ROOT);
        ProcessHandle.allProcesses().forEach(process -> process.info().commandLine().ifPresent(commandLine -> {
            String command = commandLine.toLowerCase(java.util.Locale.ROOT);
            if (process.pid() != ProcessHandle.current().pid() && command.contains("-jar")
                    && command.contains(expectedWorkerJar)) {
                orphans.add(process);
            }
        }));

        for (ProcessHandle orphan : orphans) {
            log("STOPPING_ORPHAN pid=" + orphan.pid());
            stopProcessTree(orphan);
        }
    }

    private static void buildServiceJars(Path root) throws IOException, InterruptedException {
        List<String> args = List.of(
                "-pl", "gateway,identity,premise,contract,ticketandnotification,payment,chatbot", "-am", "clean", "package",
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
        log("BUILD_START");
        int exitCode = new ProcessBuilder(command).directory(root.toFile()).inheritIO().start().waitFor();
        if (exitCode != 0) {
            log("BUILD_FAILED exitCode=" + exitCode);
            throw new IllegalStateException("Maven could not package the backend services (exit code " + exitCode + ").");
        }
        log("BUILD_COMPLETE");
    }

    private static void startServices(Path root) throws IOException, InterruptedException {
        for (Map.Entry<String, List<PortBinding>> service : SERVICES.entrySet()) {
            String name = service.getKey();
            List<PortBinding> ports = service.getValue();
            Path serviceDir = root.resolve(name);
            Path jar = serviceDir.resolve("target").resolve(name + "-0.0.1-SNAPSHOT.jar");
            if (!Files.isRegularFile(jar)) {
                throw new IllegalStateException("Packaged service JAR was not created: " + jar);
            }

            List<String> command = new ArrayList<>(List.of("java", "-jar", jar.toString()));
            if (name.equals("chatbot")) command.add("--spring.profiles.active=chatbot");
            command.add("--server.port=" + ports.get(0).port());
            ProcessBuilder builder = new ProcessBuilder(command).directory(serviceDir.toFile()).inheritIO();
            Map<String, String> env = builder.environment();
            env.putIfAbsent("RABBITMQ_HOST", "localhost");
            env.putIfAbsent("RABBITMQ_PORT", "5672");
            env.putIfAbsent("INTERNAL_GATEWAY_API_KEY", System.getenv().getOrDefault(
                    "INTERNAL_GATEWAY_API_KEY", "local-development-internal-gateway-key"));
            env.put("SPRING_DOCKER_COMPOSE_ENABLED", "false");
            passInternalGatewayKey(name, env, System.getenv());
            String internalKey = effectiveInternalGatewayKey(System.getenv());
            if (name.equals("premise") || name.equals("contract") || name.equals("payment")) env.put("INTERNAL_API_KEY", internalKey);
            if (name.equals("premise")) {
                env.put("PREMISE_HTTP_PORT", "5038");
                env.putIfAbsent("CHATBOT_BASE_URL", "http://localhost:8001");
            }
            if (name.equals("chatbot")) {
                env.put("IDENTITY_INTERNAL_AUTHORIZATION_URL", "http://localhost:5143/internal/auth/authorize");
            }
            if (name.equals("contract")) {
                env.put("PREMISE_BASE_URL", "http://localhost:5038");
                env.put("PAYMENT_BASE_URL", "http://localhost:5144");
            }
            if (name.equals("gateway")) {
                env.put("MODULE_IDENTITY_URL", "http://localhost:5143");
                env.put("MODULE_CONTRACT_URL", "http://localhost:5218");
                env.put("MODULE_PREMISE_URL", "http://localhost:5038");
                env.put("MODULE_TICKET_NOTIFICATION_URL", "http://localhost:5000");
                env.put("MODULE_PAYMENT_URL", "http://localhost:5144");
            }
            Process process = builder.start();
            CHILDREN.put(name, process);
            saveProcessManifest();
            log("PROCESS_STARTED service=" + name + " pid=" + process.pid()
                    + " ports=" + formatPorts(ports));
            for (PortBinding port : ports) {
                waitForPort(name, port.port(), process);
            }
            log("SERVICE_READY service=" + name + " pid=" + process.pid()
                    + " ports=" + formatPorts(ports));
        }
        startTicketEventWorkers(root);
        log("RUN_READY message=\"All backend modules are running. Press Ctrl+C to stop them.\"");
    }

    private static void startTicketEventWorkers(Path root) throws IOException, InterruptedException {
        Path workerJar = root.resolve("ticketandnotification").resolve("target")
                .resolve("ticketandnotification-0.0.1-SNAPSHOT-worker.jar");
        if (!Files.isRegularFile(workerJar)) {
            throw new IllegalStateException("Packaged ticket event worker JAR was not created: " + workerJar);
        }
        int workerCount = Integer.parseInt(System.getenv().getOrDefault("TICKET_EVENTS_WORKER_PROCESSES", "2"));
        if (workerCount < 0) throw new IllegalArgumentException("TICKET_EVENTS_WORKER_PROCESSES cannot be negative.");
        for (int index = 1; index <= workerCount; index++) {
            String name = "ticket-event-worker-" + index;
            List<String> command = List.of("java", "-jar", workerJar.toAbsolutePath().toString());
            ProcessBuilder builder = new ProcessBuilder(command)
                    .directory(workerJar.getParent().getParent().getParent().toFile())
                    .inheritIO();
            Map<String, String> env = builder.environment();
            env.putIfAbsent("RABBITMQ_HOST", "localhost");
            env.putIfAbsent("RABBITMQ_PORT", "5672");
            env.put("TICKET_EVENTS_WORKER_ID", name);
            env.put("SPRING_DOCKER_COMPOSE_ENABLED", "false");
            Process process = builder.start();
            CHILDREN.put(name, process);
            saveProcessManifest();
            log("PROCESS_STARTED service=" + name + " pid=" + process.pid() + " queue=tickets.events.worker");
            TimeUnit.SECONDS.sleep(2);
            if (!process.isAlive()) {
                log("PROCESS_START_FAILED service=" + name + " pid=" + process.pid()
                        + " exitCode=" + process.exitValue());
                throw new IllegalStateException(name + " stopped during startup (exit code " + process.exitValue() + ").");
            }
        }
    }

    private static void waitForPort(String service, int port, Process process) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(120);
        while (System.nanoTime() < deadline) {
            if (!process.isAlive()) {
                log("PROCESS_START_FAILED service=" + service + " pid=" + process.pid()
                        + " port=" + port + " exitCode=" + process.exitValue());
                throw new IllegalStateException(service + " stopped during startup (exit code " + process.exitValue() + ").");
            }
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress("127.0.0.1", port), 500);
                return;
            } catch (IOException ignored) {
                TimeUnit.MILLISECONDS.sleep(500);
            }
        }
        log("PORT_START_FAILED service=" + service + " port=" + port);
        throw new IllegalStateException(service + " did not start listening on port " + port + " within 120 seconds.");
    }

    private static void monitorChildren() throws InterruptedException {
        while (true) {
            for (Map.Entry<String, Process> child : CHILDREN.entrySet()) {
                Process process = child.getValue();
                if (!process.isAlive()) {
                    log("PROCESS_EXITED_UNEXPECTEDLY service=" + child.getKey()
                            + " pid=" + process.pid() + " exitCode=" + process.exitValue());
                    throw new IllegalStateException(child.getKey() + " module stopped unexpectedly (exit code " + process.exitValue() + ").");
                }
            }
            TimeUnit.SECONDS.sleep(1);
        }
    }

    private static void stopChildren() {
        boolean allStopped = true;
        log("SHUTDOWN_START");
        for (Map.Entry<String, Process> child : CHILDREN.entrySet()) {
            String service = child.getKey();
            Process process = child.getValue();
            long pid = process.pid();
            if (process.isAlive()) {
                log("PROCESS_STOPPING service=" + service + " pid=" + pid);
                try {
                    stopProcessTree(process.toHandle());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    process.destroyForcibly();
                    allStopped = false;
                    log("PROCESS_STOP_INTERRUPTED service=" + service + " pid=" + pid);
                } catch (RuntimeException ex) {
                    allStopped = false;
                    log("PROCESS_STOP_FAILED service=" + service + " pid=" + pid
                            + " reason=" + ex.getMessage());
                }
            }

            for (PortBinding port : SERVICES.getOrDefault(service, List.of())) {
                boolean closed = waitForPortClosed(port.port());
                log((closed ? "PORT_CLOSED" : "PORT_STILL_LISTENING")
                        + " service=" + service + " port=" + port.port()
                        + " protocol=" + port.protocol() + " managedPid=" + pid);
                if (!closed) allStopped = false;
            }
        }

        log("SHUTDOWN_COMPLETE allManagedProcessesStopped=" + allStopped);
        if (allStopped && processManifest != null) {
            try {
                Files.deleteIfExists(processManifest);
            } catch (IOException ex) {
                log("MANIFEST_DELETE_FAILED reason=" + ex.getMessage());
            }
        }
    }

    private static boolean waitForPortClosed(int port) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            if (!isPortListening(port)) return true;
            try {
                TimeUnit.MILLISECONDS.sleep(200);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return !isPortListening(port);
            }
        }
        return !isPortListening(port);
    }

    private static boolean isPortListening(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 300);
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    private static String formatPorts(List<PortBinding> ports) {
        return ports.stream()
                .map(port -> port.port() + "/" + port.protocol())
                .toList()
                .toString();
    }

    static void passInternalGatewayKey(
            String serviceName, Map<String, String> serviceEnvironment, Map<String, String> launcherEnvironment) {
        if (serviceName.equals("identity") || serviceName.equals("gateway") || serviceName.equals("contract")
                || serviceName.equals("ticketandnotification") || serviceName.equals("chatbot")) {
            serviceEnvironment.put("INTERNAL_GATEWAY_API_KEY", effectiveInternalGatewayKey(launcherEnvironment));
        }
    }

    private static String effectiveInternalGatewayKey(Map<String, String> launcherEnvironment) {
        return launcherEnvironment.getOrDefault("INTERNAL_GATEWAY_API_KEY", DEFAULT_INTERNAL_GATEWAY_API_KEY);
    }

    private static synchronized void log(String message) {
        String line = Instant.now() + " " + message;
        System.out.println(line);
        if (runLog == null) return;
        try {
            runLog.write(line);
            runLog.newLine();
            runLog.flush();
        } catch (IOException ex) {
            System.err.println("Could not write backend run log: " + ex.getMessage());
        }
    }

    private static synchronized void closeRunLog() {
        if (runLog == null) return;
        try {
            runLog.close();
        } catch (IOException ex) {
            System.err.println("Could not close backend run log: " + ex.getMessage());
        } finally {
            runLog = null;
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

    private record PortBinding(int port, String protocol) { }
}
