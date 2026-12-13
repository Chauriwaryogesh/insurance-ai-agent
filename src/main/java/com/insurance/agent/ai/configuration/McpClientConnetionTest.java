package com.insurance.agent.ai.configuration;

import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
@RequiredArgsConstructor
public class McpClientConnetionTest implements ApplicationRunner {

	private final SyncMcpToolCallbackProvider syncMcpToolCallBackProvider;

	@Override
	public void run(ApplicationArguments args) throws Exception {
		// TODO Auto-generated method stub

		ToolCallback[] toolCallbacks = syncMcpToolCallBackProvider.getToolCallbacks();

		log.info("Total MCP tools discovered: {}", toolCallbacks.length); 
		for (ToolCallback tools : toolCallbacks) {
			if (log.isInfoEnabled())
				log.info("MCP Tool Available {}", tools.getToolDefinition().name());
		}

	}

}
