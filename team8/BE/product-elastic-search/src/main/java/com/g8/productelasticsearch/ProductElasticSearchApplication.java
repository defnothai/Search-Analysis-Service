package com.g8.productelasticsearch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class ProductElasticSearchApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProductElasticSearchApplication.class, args);
    }

}
