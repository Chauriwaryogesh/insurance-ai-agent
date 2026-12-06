package com.insurance.agent.mcp.tools;

import java.util.List;

import com.insurance.agent.mcp.enums.ToolDomain;

public interface AiAgentTools {

	ToolDomain getDomain();

	default List<String> getKeywords() {
		ToolDomain domain = getDomain();
		return domain != null ? domain.getDefaultKeywords() : List.of();
	}

	default String getDomainDescription() {
		ToolDomain domain = getDomain();
		return domain != null ? domain.getDefaultDescription() : "";
	}
}
