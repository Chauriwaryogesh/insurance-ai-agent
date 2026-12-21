package com.insurance.agent.ai.service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.insurance.agent.ai.entity.AiModelsEntity;
import com.insurance.agent.ai.repository.IAiModelsRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class AiModelRouterService {

	private static final String COOLDOWN_PREFIX = "ai:model:down:";
	private static final Duration COOLDOWN_TTL = Duration.ofMinutes(2);

	private final IAiModelsRepository modelRepo;
	private final StringRedisTemplate redisTemplate;

	@Value("${spring.ai.google.genai.chat.options.model:gemini-3.5-flash-lite}")
	private String defaultModel;

	@Cacheable(value = "aiModelConfigCache", key = "'activeModels'")
	public List<String> getConfiguredModels() {
		List<String> models = modelRepo.findByIsActiveAndDeletedFlagOrderByPriorityAsc("Y", "N").stream()
				.map(AiModelsEntity::getModelName).toList();
		return models.isEmpty() ? List.of(defaultModel) : new ArrayList<>(models);
	}

	/**
	 * Returns healthy models first (skipping Redis-cooled-down ones); falls back to
	 * all if every model is down.
	 */
	public List<String> getOrderedAvailableModels() {
		List<String> all = getConfiguredModels();
		List<String> healthy = all.stream().filter(m -> !isInCooldown(m)).toList();
		return healthy.isEmpty() ? all : healthy;
	}

	public boolean isInCooldown(String modelName) {
		try {
			return Boolean.TRUE.equals(redisTemplate.hasKey(COOLDOWN_PREFIX + modelName));
		} catch (Exception e) {
			return false;
		}
	}

	public void markModelDown(String modelName, String reason) {
		try {
			redisTemplate.opsForValue().set(COOLDOWN_PREFIX + modelName, reason, COOLDOWN_TTL);
			log.warn("[MODEL-ROUTER] Cooldown set for model={} ({}s) | reason={}", modelName, COOLDOWN_TTL.toSeconds(),
					reason);
		} catch (Exception e) {
			log.debug("[MODEL-ROUTER] Redis cooldown write skipped: {}", e.getMessage());
		}
	}

	public boolean isRetryableModelError(Throwable ex) {
		Throwable curr = ex;
		while (curr != null) {
			if (curr instanceof java.util.concurrent.TimeoutException)
				return true;
			String msg = curr.getMessage() != null ? curr.getMessage().toLowerCase() : "";
			if (msg.contains("503") || msg.contains("unavailable") || msg.contains("high demand") || msg.contains("429")
					|| msg.contains("resource_exhausted") || msg.contains("overloaded") || msg.contains("timed out")) {
				return true;
			}
			curr = curr.getCause();
		}
		return false;
	}
}
