package com.example.red.Config;

import com.zhipu.oapi.ClientV4;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
@Getter
public class AIConfig {
    @Value("${ai.api_key}")
    private String apiKey;

    @Bean
    public ClientV4 clientV4(){
        return new ClientV4.Builder(apiKey)
                .networkConfig(480,30,240,180, TimeUnit.SECONDS)
                .build();
    }
}
