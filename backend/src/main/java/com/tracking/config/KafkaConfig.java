package com.tracking.config;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    @Bean
    public DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> template) {
        // retry 3 times, then send to DLT
        DefaultErrorHandler handler =
                new DefaultErrorHandler((rec, ex) ->
                        template.send("location-topic.DLT", rec.value()),
                        new FixedBackOff(1000L, 3));
        return handler;
    }
}