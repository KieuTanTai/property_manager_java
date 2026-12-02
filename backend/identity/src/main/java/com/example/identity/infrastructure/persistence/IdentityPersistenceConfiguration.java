package com.example.identity.infrastructure.persistence;

import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.example.identity.infrastructure.configuration.IdentityRulesProperties;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableCaching
@EnableConfigurationProperties(IdentityRulesProperties.class)
@EntityScan("com.example.identity.models")
@EnableJpaRepositories("com.example.identity.infrastructure.persistence.repository")
public class IdentityPersistenceConfiguration {}
