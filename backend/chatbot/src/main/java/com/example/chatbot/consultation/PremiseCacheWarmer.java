package com.example.chatbot.consultation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@Profile("chatbot")
public class PremiseCacheWarmer {

    private static final Logger log = LoggerFactory.getLogger(PremiseCacheWarmer.class);
    private final PremiseRagService premiseRag;

    public PremiseCacheWarmer(PremiseRagService premiseRag) {
        this.premiseRag = premiseRag;
    }

    @Async("premiseCacheExecutor")
    public void warm() {
        try {
            premiseRag.prewarmPremiseEmbeddings();
        } catch (RuntimeException exception) {
            log.warn("Premise embedding cache prewarm failed ({}).", exception.getClass().getSimpleName());
        }
    }
}
