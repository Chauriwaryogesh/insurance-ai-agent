package com.insurance.agent.mcp.tools;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.insurance.agent.mcp.enums.ToolDomain;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class ToolRegistery {

	private final Map<ToolDomain, List<AiAgentTools>> toolsByDomain;
	public ToolRegistery(List<AiAgentTools> allTools) {
		
		if(log.isInfoEnabled()) {
			
			log.info("[TOOL-REGISTRY] Initializing with {} tools", allTools.size());
			log.info("[TOOL-REGISTRY] Initialized with domains={}", allTools.stream().map(AiAgentTools::getDomain).distinct().toList());
		}
		Map<ToolDomain, List<AiAgentTools>> grouped = new EnumMap<>(ToolDomain.class);
		if (allTools != null) {
			grouped.putAll(allTools.stream()
					.filter(tool -> tool.getDomain() != null)
					.collect(Collectors.groupingBy(AiAgentTools::getDomain)));
		}
		this.toolsByDomain = Collections.unmodifiableMap(grouped);

		if(log.isInfoEnabled()) {
			log.info("[TOOL-REGISTRY] Initialized with {} domains", toolsByDomain.size());
		}
		
		 this.toolsByDomain.forEach((domain, beans) -> log.info(
				"[TOOL-REGISTRY] Registered domain={} | toolBeans={}",
				domain,
				beans.stream().map(b -> b.getClass().getSimpleName()).toList()));
	}

	public Object[] getToolsFor(Set<ToolDomain> domains) {
		if (domains == null || domains.isEmpty()) {
			return new Object[0];
		}
		if(log.isInfoEnabled()) {
			log.info("[TOOL-REGISTRY] Fetching tools for domains={}", domains);
		}
		
		
		return domains.stream().filter(d -> d != ToolDomain.GENERAL && d != ToolDomain.CLARIFY)
				.flatMap(d -> toolsByDomain.getOrDefault(d, List.of()).stream()).distinct().toArray();
	}

	public boolean hasToolsFor(Set<ToolDomain> domains) {
		
		if(log.isInfoEnabled()) {
			log.info("[TOOL-REGISTRY] Checking if tools exist for domains={}", domains);
		}
		return getToolsFor(domains).length > 0;
	}

}
