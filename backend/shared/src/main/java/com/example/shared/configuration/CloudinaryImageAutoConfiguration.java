package com.example.shared.configuration;

import com.example.shared.storage.CloudinaryImageStorage;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;

@AutoConfiguration
@ConditionalOnClass(RestClient.class)
@EnableConfigurationProperties(CloudinaryProperties.class)
public class CloudinaryImageAutoConfiguration {
    @Bean
    CloudinaryImageStorage cloudinaryImageStorage(RestClient.Builder builder, CloudinaryProperties properties) {
        return new CloudinaryImageStorage(builder, properties);
    }
}
