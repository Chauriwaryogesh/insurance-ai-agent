package com.insurance.agent.ai.configuration;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClient.Builder;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.ai.google.genai.common.GoogleGenAiThinkingLevel;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.Resource;

import lombok.extern.slf4j.Slf4j;

/**
 * Configures the primary ChatClient bean:
 * - Loads the master system prompt from classpath:prompt/insurance-system-prompt.txt.
 * - Intentionally registers NO defaultTools here so AgentOrchestrationServiceImpl can attach
 *   ONLY the domain-specific tools selected by IntentRouter + ToolRegistery per request.
 */
@Configuration
@Slf4j
public class AiChatClientConfiguration {

	@Primary
	@Bean
	ChatClient chatClient(
			ChatModel chatModel,
			@Value("classpath:prompt/insurance-system-prompt.txt") Resource masterPrompt, SyncMcpToolCallbackProvider syncMcpToolCallbackProvider) {

		Builder builder = ChatClient.builder(chatModel);

		if (masterPrompt != null && masterPrompt.exists()) {
			builder.defaultSystem(masterPrompt);
		}

		return builder.build();
	}
	
//	@Primary
//	@Bean
//	GoogleGenAiChatOptions googleVertexAiChatClient(GoogleGenAiChatModel chatModel,
//			@Value("classpath:prompt/insurance-system-prompt.txt") Resource masterPrompt, SyncMcpToolCallbackProvider syncMcpToolCallbackProvider) {
//
//		GoogleGenAiChatOptions.Builder builder = GoogleGenAiChatOptions.builder();
//		
//		// from UI send thinking level as high or low. Now set to low only. Later we can set it to high or low based on user input.
//		builder.thinkingLevel(GoogleGenAiThinkingLevel.LOW);
//		builder.includeThoughts(Boolean.TRUE);	
//		builder.googleSearchRetrieval(Boolean.FALSE);
//		
//		return builder.build();
//	}
}