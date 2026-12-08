package com.example.shared.presentation.controller;

import java.io.IOException;
import java.io.Writer;
import java.net.ConnectException;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.net.http.HttpTimeoutException;
import java.nio.file.AccessDeniedException;
import java.nio.file.NoSuchFileException;
import java.util.NoSuchElementException;
import java.util.concurrent.CancellationException;

/** Shared, stable HTTP responses for exceptions handled by API controllers. */
public final class ApiExceptionResponse {

    public static ApiExceptionResponse fromException(Exception exception) {
        Description description = describe(exception);
        return new ApiExceptionResponse(description.statusCode(), "text/plain; charset=utf-8",
                description.code() + ": " + description.message());
    }

    public void write(Writer writer) throws IOException {
        writer.write(body);
    }

    private final int statusCode;
    private final String contentType;
    private final String body;

    private ApiExceptionResponse(int statusCode, String contentType, String body) {
        this.statusCode = statusCode;
        this.contentType = contentType;
        this.body = body;
    }

    public int statusCode() { return statusCode; }
    public String contentType() { return contentType; }
    public String body() { return body; }

    private static Description describe(Exception exception) {
        if (exception instanceof CancellationException || exception instanceof InterruptedException
                || exception instanceof HttpTimeoutException) {
            return new Description(408, "REQUEST_CANCELLED", "The request was cancelled.");
        }
        if (exception instanceof NoSuchElementException || exception instanceof NoSuchFileException
                || exception instanceof java.io.FileNotFoundException) {
            return new Description(404, "RESOURCE_NOT_FOUND", "The requested resource was not found.");
        }
        if (exception instanceof SecurityException || exception instanceof AccessDeniedException) {
            return new Description(403, "FORBIDDEN",
                    "You are not allowed to perform this action.");
        }
        if (exception instanceof IOException || exception instanceof ConnectException
                || exception instanceof UnknownHostException || exception instanceof SocketException) {
            return new Description(503, "DEPENDENCY_UNAVAILABLE",
                    "A required service is temporarily unavailable.");
        }
        if (exception instanceof IllegalArgumentException) {
            return new Description(400, "INVALID_REQUEST", "The request contains invalid data.");
        }
        if (exception instanceof IllegalStateException) {
            return new Description(409, "OPERATION_CONFLICT",
                    "The request conflicts with the current state.");
        }
        return new Description(500, "INTERNAL_SERVER_ERROR",
                "An unexpected error occurred. Please try again later.");
    }

    private record Description(int statusCode, String code, String message) {
    }
}
