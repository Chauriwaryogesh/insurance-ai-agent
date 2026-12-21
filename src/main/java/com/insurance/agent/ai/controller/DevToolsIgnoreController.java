package com.insurance.agent.ai.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequiredArgsConstructor
@Slf4j
public class DevToolsIgnoreController {
	
	 @GetMapping({"/.well-known/appspecific/com.chrome.devtools.json","/favicon.ico"})
	    public ResponseEntity<Void> ignoreChromeDevTools() {
	        return ResponseEntity.noContent().build();
	    }

}
