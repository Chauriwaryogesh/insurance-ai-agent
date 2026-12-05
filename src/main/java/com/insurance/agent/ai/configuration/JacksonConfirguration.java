package com.insurance.agent.ai.configuration;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.cfg.DateTimeFeature;

@Configuration
public class JacksonConfirguration {

	@Bean
	public JsonMapperBuilderCustomizer jsonCustomizer() {
		return builder -> builder.disable(DateTimeFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
				.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
	}
}