package com.insurance.agent.ai.configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import lombok.extern.slf4j.Slf4j;

@Configuration
@Slf4j
public class AppConfiguration {

	@Bean
	@Primary
	public RestTemplate restTemplate() {
		return new RestTemplate();
	}

	@Bean
	@Primary
	public ObjectMapper objectMapper() {
		ObjectMapper mapper = new ObjectMapper();
		mapper.registerModule(new JavaTimeModule());
		mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
		return mapper;
	}

	@Bean(name = "virtualThreads", destroyMethod = "close")
	public ExecutorService virtualThreadExecutor() {

		log.info("Starting Virtual Thread Executor");

		ThreadFactory threadFactory = Thread.ofVirtual().name("ai-agent-vt-", 0)
				.uncaughtExceptionHandler((thread, exception) -> {
					log.error("Unhandled exception in thread [{} - {}]", thread.threadId(), thread.getName(),
							exception);
				}).factory();

		return Executors.newThreadPerTaskExecutor(threadFactory);
	}
}
