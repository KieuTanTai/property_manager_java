package com.example.shared.configuration;

import com.example.shared.model.helper.IdentityRulesModel;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@AutoConfiguration
@EnableConfigurationProperties(IdentityRulesModel.class)
public class SharedIdentityConfiguration { }
