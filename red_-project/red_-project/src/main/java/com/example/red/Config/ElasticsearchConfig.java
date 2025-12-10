package com.example.red.Config;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.rest_client.RestClientTransport;

import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration
@EnableAsync
public class ElasticsearchConfig {
    @Value("${elasticsearch.address}")
    private String esAddress;
    @Value("${elasticsearch.port}")
    private int esPort;
    @Value("${elasticsearch.scheme}")
    private String esScheme;

    @Bean
    public ElasticsearchClient elasticsearchClient() {
        // 创建 RestClient
        RestClient restClient = RestClient.builder(new HttpHost(esAddress, esPort, esScheme)).build();

        // 创建 Transport
        RestClientTransport transport = new RestClientTransport(restClient, new JacksonJsonpMapper());

        // 返回 ElasticsearchClient 实例
        return new ElasticsearchClient(transport);
    }
}
