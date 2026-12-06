package com.insurance.agent.ai.redis;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.agent.mcp.enums.ToolDomain;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RequiredArgsConstructor
@Service
@Slf4j
public class RedisChatMemory {

	private static final String HISTORY_KEY_PREFIX = "agent:chat:history:";
	private static final String LAST_DOMAIN_KEY_PREFIX = "agent:chat:last-domain:";
	private static final String ACTIVE_SESSION_KEY_PREFIX = "agent:chat:active-session:";

	private final StringRedisTemplate stringRedisTemplate;
	private final ObjectMapper objectMapper;

	@Value("${agent.chat.memory.max-turns:5}")
	private int maxTurns;

	@Value("${agent.chat.memory.ttl-minutes:60}")
	private long ttlMinutes;

	@Value("${agent.chat.memory.max-assistant-chars:1200}")
	private int maxAssistantChars;

	public record ChatTurnEntry(String role, String content) {
	}

	/**
	 * Fetches up to the last `maxTurns` prompt+response pairs as Spring AI
	 * Messages. Call this BEFORE saving the current user prompt so the prompt is
	 * not sent twice.
	 */
	public List<Message> getLastTurnsAsMessages(String customerNumber) {
		if (!hasText(customerNumber)) {
			return Collections.emptyList();
		}
		String key = historyKey(customerNumber);
		try {
			int maxMessages = Math.max(2, maxTurns * 2);
			List<String> rawEntries = stringRedisTemplate.opsForList().range(key, -maxMessages, -1);
			if (rawEntries == null || rawEntries.isEmpty()) {
				return Collections.emptyList();
			}

			List<Message> messages = new ArrayList<>(rawEntries.size());
			for (String json : rawEntries) {
				ChatTurnEntry entry = objectMapper.readValue(json, ChatTurnEntry.class);
				if (!hasText(entry.content())) {
					continue;
				}
				if ("USER".equalsIgnoreCase(entry.role())) {
					messages.add(new UserMessage(entry.content()));
				} else if ("ASSISTANT".equalsIgnoreCase(entry.role())) {
					messages.add(new AssistantMessage(entry.content()));
				}
			}

			log.info("[REDIS-MEMORY] Loaded {} history messages for customer={}", messages.size(), customerNumber);
			return messages;
		} catch (Exception e) {
			log.warn("[REDIS-MEMORY] Failed reading history for customer={}: {}", customerNumber, e.getMessage());
			return Collections.emptyList();
		}
	}

	public String getLastUserMessage(String customerNumber) {
		return getLastMessageByRole(customerNumber, "USER", 300);
	}

	/**
	 * Returns the tail of the most recent assistant message (where Suggested Next
	 * Steps live) so IntentRouter can resolve Turn-2 replies like "1", "option 2",
	 * or "yes, check both".
	 */
	public String getLastAssistantMessage(String customerNumber) {
		return getLastMessageByRole(customerNumber, "ASSISTANT", 450);
	}

	private String getLastMessageByRole(String customerNumber, String role, int maxTailChars) {
		if (!hasText(customerNumber)) {
			return null;
		}
		try {
			List<String> recent = stringRedisTemplate.opsForList().range(historyKey(customerNumber), -4, -1);
			if (recent == null || recent.isEmpty()) {
				return null;
			}
			for (int i = recent.size() - 1; i >= 0; i--) {
				ChatTurnEntry entry = objectMapper.readValue(recent.get(i), ChatTurnEntry.class);
				if (role.equalsIgnoreCase(entry.role()) && hasText(entry.content())) {
					String content = entry.content().trim();
					// Keep the tail for ASSISTANT because Suggested Next Steps are at the end
					if ("ASSISTANT".equalsIgnoreCase(role) && content.length() > maxTailChars) {
						return "..." + content.substring(content.length() - maxTailChars);
					}
					return truncate(content, maxTailChars);
				}
			}
		} catch (Exception e) {
			log.debug("[REDIS-MEMORY] Unable to read last {} message for customer={}: {}", role, customerNumber,
					e.getMessage());
		}
		return null;
	}

	public ToolDomain getLastDomain(String customerNumber) {
		if (!hasText(customerNumber)) {
			return null;
		}
		try {
			String value = stringRedisTemplate.opsForValue().get(lastDomainKey(customerNumber));
			return hasText(value) ? ToolDomain.valueOf(value.trim()) : null;
		} catch (Exception e) {
			return null;
		}
	}

	public void saveTurn(String customerNumber, String userPrompt, String assistantResponse, ToolDomain primaryDomain) {
		if (!hasText(customerNumber)) {
			return;
		}
		String key = historyKey(customerNumber);
		Duration ttl = Duration.ofMinutes(ttlMinutes);
		try {
			if (hasText(userPrompt)) {
				stringRedisTemplate.opsForList().rightPush(key, toJson(new ChatTurnEntry("USER", userPrompt.trim())));
			}
			if (hasText(assistantResponse)) {
				String compactAssistant = truncate(assistantResponse.trim(), maxAssistantChars);
				stringRedisTemplate.opsForList().rightPush(key,
						toJson(new ChatTurnEntry("ASSISTANT", compactAssistant)));
			}

			int maxMessages = Math.max(2, maxTurns * 2);
			stringRedisTemplate.opsForList().trim(key, -maxMessages, -1);
			stringRedisTemplate.expire(key, ttl);

			if (primaryDomain != null && primaryDomain != ToolDomain.GENERAL && primaryDomain != ToolDomain.CLARIFY) {
				stringRedisTemplate.opsForValue().set(lastDomainKey(customerNumber), primaryDomain.name(), ttl);
			}

			log.info("[REDIS-MEMORY] Saved turn for customer={} | retainedMaxMessages={} | lastDomain={}",
					customerNumber, maxMessages, primaryDomain);
		} catch (Exception e) {
			log.warn("[REDIS-MEMORY] Failed saving turn for customer={}: {}", customerNumber, e.getMessage());
		}
	}

	public boolean syncSessionOrReset(String customerNumber, String sessionId) {
		if (!hasText(customerNumber) || !hasText(sessionId)) {
			return false;
		}
		String id = customerNumber.trim();
		String activeKey = ACTIVE_SESSION_KEY_PREFIX + id;
		String storedSessionId = stringRedisTemplate.opsForValue().get(activeKey);

		if (!sessionId.equals(storedSessionId)) {
			stringRedisTemplate.delete(List.of(historyKey(id), lastDomainKey(id)));
			stringRedisTemplate.opsForValue().set(activeKey, sessionId, Duration.ofMinutes(ttlMinutes));
			log.info("[REDIS-MEMORY] New session detected for customer={} ({} -> {}). Cleared old chat history.", id,
					storedSessionId, sessionId);
			return true;
		}
		return false;
	}

	private String toJson(ChatTurnEntry entry) throws JsonProcessingException {
		return objectMapper.writeValueAsString(entry);
	}

	private String truncate(String text, int maxLen) {
		if (text == null || text.length() <= maxLen) {
			return text;
		}
		return text.substring(0, maxLen) + "...";
	}

	private String historyKey(String customerNumber) {
		return HISTORY_KEY_PREFIX + customerNumber.trim();
	}

	private String lastDomainKey(String customerNumber) {
		return LAST_DOMAIN_KEY_PREFIX + customerNumber.trim();
	}

	private boolean hasText(String value) {
		return value != null && !value.trim().isEmpty();
	}
}