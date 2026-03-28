package com.nikitashapovalov.asyncexecution.integration;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;

@TestConfiguration
@Profile("test")
public class IntegrationTestInfraConfig {

    @Bean
    static BeanPostProcessor disableKafkaListenerAutoStartup() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
                if ("taskKafkaListenerContainerFactory".equals(beanName)
                        && bean instanceof ConcurrentKafkaListenerContainerFactory<?, ?> factory) {
                    factory.setAutoStartup(false);
                }
                return bean;
            }
        };
    }
}
