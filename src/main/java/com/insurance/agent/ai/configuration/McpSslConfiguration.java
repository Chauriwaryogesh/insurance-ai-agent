package com.insurance.agent.ai.configuration;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import org.springframework.ai.mcp.customizer.McpClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;

@Configuration
public class McpSslConfiguration {

	@Bean
    public McpClientCustomizer<HttpClientStreamableHttpTransport.Builder>
            insecureMcpSslCustomizer() throws GeneralSecurityException {

        TrustManager[] trustAllCertificates = {
            new X509TrustManager() {

                @Override
                public X509Certificate[] getAcceptedIssuers() {
                    return new X509Certificate[0];
                }

                @Override
                public void checkClientTrusted(
                        X509Certificate[] certs, String authType) {
                }

                @Override
                public void checkServerTrusted(
                        X509Certificate[] certs, String authType) {
                }
            }
        };

        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(null, trustAllCertificates, new SecureRandom());

        return (name, builder) -> {
            if ("insurance-server".equals(name)) {
                builder.customizeClient(
                    httpClientBuilder ->
                        httpClientBuilder.sslContext(sslContext)
                );
            }
        };
    }
}
