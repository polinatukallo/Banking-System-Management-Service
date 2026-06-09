package ru.tukallo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;
import ru.tukallo.domainModels.RateDTO;

import java.time.Duration;

@Configuration
public class KafkaConfig {

    @Value("${app.kafka.reply-timeout-ms}")
    private long replyTimeoutMs;

    @Bean
    public ReplyingKafkaTemplate<String, String, RateDTO> replyingKafkaTemplate(
            ProducerFactory<String, String> pf,
            ConcurrentMessageListenerContainer<String, RateDTO> repliesContainer) {
        ReplyingKafkaTemplate<String, String, RateDTO> template = new ReplyingKafkaTemplate<>(pf, repliesContainer);
        template.setDefaultReplyTimeout(Duration.ofMillis(replyTimeoutMs));
        return template;
    }

    @Bean
    public ConcurrentMessageListenerContainer<String, RateDTO> repliesContainer(
            ConcurrentKafkaListenerContainerFactory<String, RateDTO> factory) {
        ConcurrentMessageListenerContainer<String, RateDTO> container =
                factory.createContainer("rates.replies");
        container.getContainerProperties().setGroupId("bank-service-replies");
        return container;
    }
}
