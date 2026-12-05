package com.insurance.agent.ai.configuration;

import java.security.cert.X509Certificate;

import javax.net.ssl.SSLContext;

import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.NoopHostnameVerifier;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder;
import org.apache.hc.core5.ssl.SSLContextBuilder;
import org.apache.hc.core5.ssl.TrustStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
public class DevRestTemplateConfiguration {

	@Bean
	public RestTemplate restTemplate() throws Exception {
		TrustStrategy acceptAllTrustStrategy = (X509Certificate[] chain, String authType) -> true;

		SSLContext sslContext = SSLContextBuilder.create().loadTrustMaterial(null, acceptAllTrustStrategy).build();

		var socketFactory = SSLConnectionSocketFactoryBuilder.create().setSslContext(sslContext)
				.setHostnameVerifier(NoopHostnameVerifier.INSTANCE).build();

		var connectionManager = PoolingHttpClientConnectionManagerBuilder.create().setSSLSocketFactory(socketFactory)
				.build();

		CloseableHttpClient httpClient = HttpClients.custom().setConnectionManager(connectionManager).build();

		return new RestTemplate(new HttpComponentsClientHttpRequestFactory(httpClient));
	}
}
