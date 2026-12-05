package com.insurance.agent.ai.configuration;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClient.Builder;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.Resource;

/**
 * Configures the primary ChatClient bean:
 * - Loads the master system prompt from classpath:prompt/insurance-system-prompt.txt.
 * - Intentionally registers NO defaultTools here so AgentOrchestrationServiceImpl can attach
 *   ONLY the domain-specific tools selected by IntentRouter + ToolRegistery per request.
 */
@Configuration
public class AiChatClientConfiguration {

	@Primary
	@Bean
	ChatClient chatClient(
			ChatModel chatModel,
			@Value("classpath:prompt/insurance-system-prompt.txt") Resource masterPrompt) {

		Builder builder = ChatClient.builder(chatModel);

		if (masterPrompt != null && masterPrompt.exists()) {
			builder.defaultSystem(masterPrompt);
		}

		return builder.build();
	}
}