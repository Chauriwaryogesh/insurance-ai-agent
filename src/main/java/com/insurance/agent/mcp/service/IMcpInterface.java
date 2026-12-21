package com.insurance.agent.mcp.service;

@FunctionalInterface
public interface IMcpInterface {

	abstract void ignoreUnknowne();

	default void get() {

	};

}
