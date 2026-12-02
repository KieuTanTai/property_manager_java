package com.example.shared.logging;

import com.example.shared.logging.LogEntry;

import java.util.List;
import java.io.IOException;
import java.nio.file.Path;

public interface ILogPool {

    void add(String module, String layer, String file, String member,
            String level, String message, Throwable exception);

    List<LogEntry> fetch();

    int flush(Path directory, String module) throws IOException;
}
