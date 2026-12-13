package com.insurance.agent.mcp.tools;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;

import com.insurance.agent.mcp.enums.ToolDomain;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

@Service
@Slf4j
public class ToolRegistery {

	// manually constructor defined
	private final Map<ToolDomain, List<AiAgentTools>> toolsByDomain;
	private final Map<ToolDomain, List<String>> activeDomainKeywords;
	private final Map<ToolDomain, String> activeDomainDescriptions;

	private final Map<ToolDomain, List<ToolCallback>> mcpToolDomain;
	private final SyncMcpToolCallbackProvider syncMcpToolCallBackProvider;

	public ToolRegistery(List<AiAgentTools> allTools, SyncMcpToolCallbackProvider syncMcpToolCallBackProvider) {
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
		Map<ToolDomain, List<ToolCallback>> mcpGrouped = new EnumMap<>(ToolDomain.class);

		if (syncMcpToolCallBackProvider == null || syncMcpToolCallBackProvider.getToolCallbacks() == null) {
			log.error("No MCP Tools Discovered");
		}

		if (syncMcpToolCallBackProvider != null) {
			for (ToolCallback callback : syncMcpToolCallBackProvider.getToolCallbacks()) {
				resolveMCPTool(callback).ifPresentOrElse(
						domain -> mcpGrouped.computeIfAbsent(domain, k -> new ArrayList<>()).add(callback),
						() -> log.info("[TOOL-REGISTRY] Skipping unmapped MCP tool: {}",
								callback.getToolDefinition().name()));
			}
		}
		
		if (log.isInfoEnabled()) {
			log.info("Mcp Tool List found{}",
					new ObjectMapper().writeValueAsString(syncMcpToolCallBackProvider.getToolCallbacks()));
		}
		
		for (ToolDomain domain : mcpGrouped.keySet()) {
			keywordsMap.computeIfAbsent(domain, d -> d.getDefaultKeywords().stream()
					.filter(k -> k != null && !k.isBlank()).map(k -> k.trim().toLowerCase(Locale.ROOT)).toList());
			descriptionsMap.putIfAbsent(domain, domain.getDefaultDescription());
		}
		this.mcpToolDomain = Collections.unmodifiableMap(mcpGrouped);
		this.syncMcpToolCallBackProvider = syncMcpToolCallBackProvider;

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
		return getToolsFor(domains).length > 0 || getMcpCallbacksFor(domains).length > 0;
	}

	public Map<ToolDomain, List<String>> getActiveDomainKeywords() {
		return activeDomainKeywords;
	}

	public Map<ToolDomain, String> getActiveDomainDescriptions() {
		return activeDomainDescriptions;
	}

	public Set<ToolDomain> getActiveDomains() {
		return activeDomainKeywords.keySet();
	}

	public Set<Entry<ToolDomain, List<ToolCallback>>> mcpToolDomain() {
		return mcpToolDomain.entrySet();
	}

	private Optional<ToolDomain> resolveMCPTool(ToolCallback toolCallBack) {

		String rawName = toolCallBack.getToolDefinition().name();

		if (rawName == null || rawName.isEmpty()) {
			return Optional.empty();
		}

		int sep = rawName.indexOf("_");
		if (sep > 0) {
			String prefix = rawName.substring(0, sep).toUpperCase(Locale.ROOT);
			try {
				ToolDomain domain = ToolDomain.valueOf(prefix);
				if (domain != ToolDomain.GENERAL && domain != ToolDomain.CLARIFY) {
					return Optional.of(domain);
				}
			} catch (IllegalArgumentException ignored) {
				// Fall through to keyword matching
			}
		}

		// 2. Auto-match against ToolDomain enum name & defaultKeywords (check tool name
		// first to avoid collisions)
		String lowerName = rawName.toLowerCase(Locale.ROOT).replace('_', ' ');
		String lowerDesc = toolCallBack.getToolDefinition().description() != null
				? toolCallBack.getToolDefinition().description().toLowerCase(Locale.ROOT)
				: "";

		ToolDomain bestDomain = null;
		int bestScore = 0;

		for (ToolDomain domain : ToolDomain.values()) {
			if (domain == ToolDomain.GENERAL || domain == ToolDomain.CLARIFY) {
				continue;
			}
			int score = 0;
			String domainToken = domain.name().toLowerCase(Locale.ROOT).replace('_', ' ');
			if (lowerName.contains(domainToken)) {
				score += 10; // Strongest signal: domain is in the tool name itself
			}
			for (String kw : domain.getDefaultKeywords()) {
				if (lowerName.contains(kw))
					score += 5;
				else if (lowerDesc.contains(kw))
					score += 1;
			}
			if (score > bestScore) {
				bestScore = score;
				bestDomain = domain;
			}
		}

		return bestScore >= 5 ? Optional.of(bestDomain) : Optional.empty();
	}

	public ToolCallback[] getMcpCallbacksFor(Set<ToolDomain> domains) {
		if (domains == null || domains.isEmpty()) {
			return new ToolCallback[0];
		}
		return domains.stream().filter(d -> d != ToolDomain.GENERAL && d != ToolDomain.CLARIFY)
				.flatMap(d -> mcpToolDomain.getOrDefault(d, List.of()).stream()).distinct()
				.toArray(ToolCallback[]::new);
	}
}