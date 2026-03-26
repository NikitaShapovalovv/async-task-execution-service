package com.nikitashapovalov.asyncexecution.config;

import com.nikitashapovalov.asyncexecution.dto.TaskSubmitMessageDto;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConfig {
    @Bean
    public NewTopic taskSubmissionsTopic(@Value("${app.kafka.task-topic:task-submissions}") String topic) {
        return new NewTopic(topic, 3, (short) 1);
    }

    @Bean
    public ConsumerFactory<String, TaskSubmitMessageDto> taskConsumerFactory(
            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
            @Value("${spring.kafka.consumer.group-id}") String groupId
    ) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        // Wrap deserialization errors into headers so listener container can skip bad records
        // instead of crashing on SerializationException.
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        props.put(ErrorHandlingDeserializer.KEY_DESERIALIZER_CLASS, StringDeserializer.class);
        props.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, JsonDeserializer.class);
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "*");
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, TaskSubmitMessageDto.class.getName());
        props.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        return new DefaultKafkaConsumerFactory<>(
                props,
                new ErrorHandlingDeserializer<>(new StringDeserializer()),
                new ErrorHandlingDeserializer<>(new JsonDeserializer<>(TaskSubmitMessageDto.class, false))
        );
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, TaskSubmitMessageDto> taskKafkaListenerContainerFactory(
            ConsumerFactory<String, TaskSubmitMessageDto> taskConsumerFactory
    ) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, TaskSubmitMessageDto>();
        factory.setConsumerFactory(taskConsumerFactory);
        // Small bounded retries for transient issues; poisoned messages are handled by
        // ErrorHandlingDeserializer and won't kill the consumer thread.
        factory.setCommonErrorHandler(new DefaultErrorHandler(new FixedBackOff(1000, 3)));
        return factory;
    }
}
