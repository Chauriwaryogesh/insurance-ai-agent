package com.insurance.agent.ai.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class UiController {

	@GetMapping("/agent")
	public String agentPage() {
		return "agent";
	}
}
