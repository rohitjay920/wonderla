package com.wonderla.adapter.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.modelmapper.ModelMapper;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.web.reactive.function.client.WebClient;

import static org.modelmapper.config.Configuration.AccessLevel.PRIVATE;
import static org.modelmapper.convention.NamingConventions.JAVABEANS_ACCESSOR;

@Configuration
public class ApplicationConfigurations {

    @Bean
    public WebClient webClient() {
        return WebClient.builder().codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(50 * 1024 * 1024)).build();
    }

    @Bean
    public FilterRegistrationBean<ApiKeyFilterImp> apiKeyFilter(Environment environment) {
        FilterRegistrationBean<ApiKeyFilterImp> registration = new FilterRegistrationBean<>();
        registration.setFilter(new ApiKeyFilterImp(environment));
        registration.addUrlPatterns("/api/v1/transform/**");
        return registration;
    }

    @Bean
    ModelMapper getModelMapper() {
        ModelMapper modelMapper = new ModelMapper();
        modelMapper.getConfiguration()
                .setSkipNullEnabled(true)
                .setCollectionsMergeEnabled(false)
                .setFieldMatchingEnabled(true)
                .setFieldAccessLevel(PRIVATE)
                .setSourceNamingConvention(JAVABEANS_ACCESSOR);
        return modelMapper;
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

}
