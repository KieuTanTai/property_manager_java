package com.example.shared.logging;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.stream.Collectors;

public class LogPool implements ILogPool {

    private final ConcurrentLinkedQueue<LogEntry> entries = new ConcurrentLinkedQueue<>();
    private final Object flushLock = new Object();

    @Override
    public void add(String module, String layer, String file, String member,
            String level, String message, Throwable exception) {
        entries.add(new LogEntry(OffsetDateTime.now(ZoneOffset.UTC), module, file, layer, member,
                level, message, exception == null ? null : exception.getClass().getSimpleName()));
    }

    @Override
    public List<LogEntry> fetch() {
        return new ArrayList<>(entries);
    }

    public int size() {
        return entries.size();
    }

    @Override
    public int flush(Path directory, String module) throws IOException {
        synchronized (flushLock) {
            List<LogEntry> selected = entries.stream()
                    .filter(entry -> entry.module().equalsIgnoreCase(module)).toList();
            if (selected.isEmpty()) {
                return 0;
            }
            Files.createDirectories(directory);
            Path file = directory.resolve(module.toLowerCase() + "_" + LocalDate.now(ZoneOffset.UTC) + ".jsonl");
            String jsonLines = selected.stream().map(LogPool::toJson).collect(Collectors.joining(System.lineSeparator(), "", System.lineSeparator()));
            Files.writeString(file, jsonLines, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            entries.removeAll(selected);
            return selected.size();
        }
    }

    private static String toJson(LogEntry entry) {
        return "{\"timestamp\":\"" + escape(entry.timestamp().toString())
                + "\",\"module\":\"" + escape(entry.module()) + "\",\"file\":\"" + escape(entry.file())
                + "\",\"layer\":\"" + escape(entry.layer()) + "\",\"member\":\"" + escape(entry.member())
                + "\",\"level\":\"" + escape(entry.level()) + "\",\"message\":\"" + escape(entry.message())
                + "\",\"exception\":" + (entry.exception() == null ? "null" : "\"" + escape(entry.exception()) + "\"") + "}";
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }
}
