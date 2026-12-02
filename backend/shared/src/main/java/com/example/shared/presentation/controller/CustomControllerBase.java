package com.example.shared.presentation.controller;

import com.example.shared.logging.ILogPool;
import org.slf4j.Logger;

/**
 * Common request logging hooks for Spring MVC controllers.
 */
public abstract class CustomControllerBase {

    private final Logger logger;
    private final ILogPool logPool;
    private final String module;
    private final String layer;

    protected CustomControllerBase(Logger logger, ILogPool logPool, String module, String layer) {
        this.logger = logger;
        this.logPool = logPool;
        this.module = module;
        this.layer = layer;
    }

    protected void requestStarted(String action) {
        String message = "Request started for " + action + ".";
        logger.debug("{}::{} - {}", layer, action, message);
        logPool.add(module, layer, "", action, "Debug", message, null);
    }

    protected void requestCompleted(String action, int statusCode) {
        String level = statusCode >= 400 ? "Warning" : "Information";
        String message = "Request completed for " + action + " with HTTP " + statusCode + ".";
        if (statusCode >= 400) {
            logger.warn("{}::{} - {}", layer, action, message); 
        }else {
            logger.info("{}::{} - {}", layer, action, message);
        }
        logPool.add(module, layer, "", action, level, message, null);
    }

    protected void requestFailed(String action, Throwable exception) {
        logger.error("{}::{} - Request failed for {}.", layer, action, exception);
        logPool.add(module, layer, "", action, "Error", "Request failed for " + action + ".", exception);
    }
}
