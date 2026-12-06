package com.insurance.agent.mcp.tools;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.insurance.agent.mcp.enums.ToolDomain;

import lombok.extern.slf4j.Slf4j;

/**
 * Dynamic, plug-and-play registry that auto-discovers all active
 * AiAgentIntentDomain beans. Exposes active domain keywords and descriptions to
 * IntentRouter so future modules (Claim, Surrender, Complaint, Workitem,
 * PolicyLoan) integrate with ZERO changes to core routing.
 */
@Service
@Slf4j
public class ToolRegistery {

	private final Map<ToolDomain, List<AiAgentTools>> toolsByDomain;
	private final Map<ToolDomain, List<String>> activeDomainKeywords;
	private final Map<ToolDomain, String> activeDomainDescriptions;

	public ToolRegistery(List<AiAgentTools> allTools) {
		List<AiAgentTools> safeTools = allTools == null ? List.of() : allTools;

		Map<ToolDomain, List<AiAgentTools>> grouped = new EnumMap<>(ToolDomain.class);
		grouped.putAll(safeTools.stream().filter(tool -> tool.getDomain() != null)
				.collect(Collectors.groupingBy(AiAgentTools::getDomain)));

		Map<ToolDomain, List<String>> keywordsMap = new EnumMap<>(ToolDomain.class);
		Map<ToolDomain, String> descriptionsMap = new EnumMap<>(ToolDomain.class);

		for (Map.Entry<ToolDomain, List<AiAgentTools>> entry : grouped.entrySet()) {
			ToolDomain domain = entry.getKey();
			Set<String> mergedKeywords = new LinkedHashSet<>();
			String description = domain.getDefaultDescription();

			for (AiAgentTools bean : entry.getValue()) {
				if (bean.getKeywords() != null) {
					bean.getKeywords().stream().filter(k -> k != null && !k.isBlank()).map(k -> k.trim().toLowerCase())
							.forEach(mergedKeywords::add);
				}
				if (bean.getDomainDescription() != null && !bean.getDomainDescription().isBlank()) {
					description = bean.getDomainDescription().trim();
				}
			}
			keywordsMap.put(domain, List.copyOf(mergedKeywords));
			descriptionsMap.put(domain, description);
		}

		this.toolsByDomain = Collections.unmodifiableMap(grouped);
		this.activeDomainKeywords = Collections.unmodifiableMap(keywordsMap);
		this.activeDomainDescriptions = Collections.unmodifiableMap(descriptionsMap);

		if (log.isInfoEnabled()) {
			log.info("[TOOL-REGISTRY] Initialized with {} tool bean(s) across {} active domain(s): {}",
					safeTools.size(), this.toolsByDomain.size(), this.toolsByDomain.keySet());
			this.toolsByDomain.forEach(
					(domain, beans) -> log.info("[TOOL-REGISTRY] Registered domain={} | beans={} | keywordsCount={}",
							domain, beans.stream().map(b -> b.getClass().getSimpleName()).toList(),
							this.activeDomainKeywords.getOrDefault(domain, List.of()).size()));
		}
	}

	public Object[] getToolsFor(Set<ToolDomain> domains) {
		if (domains == null || domains.isEmpty()) {
			return new Object[0];
		}
		if (log.isInfoEnabled()) {
			log.info("[TOOL-REGISTRY] Fetching tools for domains={}", domains);
		}
		return domains.stream().filter(d -> d != ToolDomain.GENERAL && d != ToolDomain.CLARIFY)
				.flatMap(d -> toolsByDomain.getOrDefault(d, List.of()).stream()).distinct().toArray();
	}

	public boolean hasToolsFor(Set<ToolDomain> domains) {
		return getToolsFor(domains).length > 0;
	}

	public Map<ToolDomain, List<String>> getActiveDomainKeywords() {
		return activeDomainKeywords;
	}

	public Map<ToolDomain, String> getActiveDomainDescriptions() {
		return activeDomainDescriptions;
	}

	public Set<ToolDomain> getActiveDomains() {
		return toolsByDomain.keySet();
	}
}