package com.bigfito.showcase;

import com.bigfito.showcase.config.ShowcaseProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(ShowcaseProperties.class)
public class ShowcaseServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShowcaseServiceApplication.class, args);
    }
}
