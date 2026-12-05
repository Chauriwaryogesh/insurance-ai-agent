package com.insurance.agent.ai.configuration;

import java.util.Arrays;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.insurance.agent.mcp.tools.AiAgentTools;
import com.insurance.agent.mcp.tools.CustomerTool;
import com.insurance.agent.mcp.tools.PaymentTool;
import com.insurance.agent.mcp.tools.PolicyTool;

@Configuration
public class AiToolsRegisteryConfirguration {

	@Bean
	public List<AiAgentTools> aiAgentTools(CustomerTool customerTool, PaymentTool paymentTool, PolicyTool policyTool) {

		return Arrays.asList(customerTool, paymentTool, policyTool);
	}
}
