package com.insurance.agent.ai.configuration;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClient.Builder;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.mcp.SyncMcpToolCallback;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.Resource;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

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
//		ToolCallback[] toolCallbacks = syncMcpToolCallbackProvider.getToolCallbacks();
//		
//		if(log.isInfoEnabled()) {
//			log.info("Registering {} MCP ToolCallbacks with ChatClient", toolCallbacks.length);
//			log.info("ToolCallbacks: {}", (Object) toolCallbacks);
//			try {
//				log.info( "TTools Found for MCP Server {}",new ObjectMapper().writeValueAsString(toolCallbacks));
//			} catch (JsonProcessingException e) {
//				// TODO Auto-generated catch block
//				e.printStackTrace();
//			}
//		}

		return builder.build();
	}
}