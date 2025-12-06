package com.g8.productelasticsearch.config;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.conn.ssl.TrustAllStrategy;
import org.apache.http.ssl.SSLContextBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.elasticsearch.client.ClientConfiguration;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchConfiguration;
import org.springframework.data.elasticsearch.repository.config.EnableElasticsearchRepositories;

import javax.net.ssl.SSLContext;

@Slf4j
@Configuration
@FieldDefaults(level = AccessLevel.PRIVATE)
@EnableElasticsearchRepositories(basePackages = "com.g8.productelasticsearch.repository")
public class ElasticConfig extends ElasticsearchConfiguration {

    @Value("${spring.elasticsearch.uris}")
    String elasticUrl;
    @Value("${spring.elasticsearch.username}")
    String username;
    @Value("${spring.elasticsearch.password}")
    String password;

    @Override
    public ClientConfiguration clientConfiguration() {
        return ClientConfiguration.builder()
//                .connectedTo(elasticUrl)
                .connectedToLocalhost()
//                .usingSsl(buildSSLContext())
                .withBasicAuth(username, password)
                .build();
    }

    private static SSLContext buildSSLContext() {
        try {
            return new SSLContextBuilder()
                    .loadTrustMaterial(null, TrustAllStrategy.INSTANCE)
                    .build();
        } catch (Exception e) {
            log.error("Error while building SSLContext", e);
            throw new RuntimeException(e);
        }
    }
}
