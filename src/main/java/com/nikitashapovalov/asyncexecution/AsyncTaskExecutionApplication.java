package com.nikitashapovalov.asyncexecution;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableScheduling;
import com.nikitashapovalov.asyncexecution.config.TaskProcessingProperties;

@SpringBootApplication
@EnableKafka
@EnableScheduling
@EnableConfigurationProperties(TaskProcessingProperties.class)
public class AsyncTaskExecutionApplication {
    public static void main(String[] args) {
        SpringApplication.run(AsyncTaskExecutionApplication.class, args);
    }
}
