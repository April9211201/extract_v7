package com.demo.extract.controller;

import com.demo.extract.services.DataLoaderNew;
import com.demo.extract.services.FeatureService;
import com.demo.extract.services.SimilarityService;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication(exclude = {org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration.class})
@ComponentScan(basePackages = {"com.demo.extract.controller", "com.demo.extract.services", "com.demo.extract.util"})
public class QuantTradingApplication {

    public static void main(String[] args) {
        SpringApplication.run(QuantTradingApplication.class, args);
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
    
    @Bean
    public SimilarityService similarityService() {
        // 创建SimilarityService实例，参数为线程数
        return new SimilarityService(4);
    }
    
    @Bean
    public DataLoaderNew dataLoaderNew() {
        return new DataLoaderNew();
    }
    
    @Bean
    public FeatureService featureService() {
        return new FeatureService();
    }
}