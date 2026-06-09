package ru.tukallo;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.requestreply.ReplyingKafkaTemplate;
import org.springframework.kafka.requestreply.RequestReplyFuture;
import org.springframework.stereotype.Service;
import ru.tukallo.domainModels.RateDTO;
import ru.tukallo.exceptions.EntityNotFoundException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@RequiredArgsConstructor
public class RatesCacheService {
    private final Map<String, RateDTO> cache = new ConcurrentHashMap<>();

    private final ReplyingKafkaTemplate<String, String, RateDTO> replyingTemplate;

    @KafkaListener(topics = "rates.updates", groupId = "bank-service-rates")
    public void onRateUpdate(RateDTO rate) {
        cache.put(rate.getCurrency(), rate);
    }

    public RateDTO getRate(String currency) {
        RateDTO cached = cache.get(currency);
        if (cached != null && Duration.between(cached.getTimestamp(), LocalDateTime.now()).toMillis() < 15000) {
            return cached;
        }

        ProducerRecord<String, String> record = new ProducerRecord<>("rates.requests", currency);
        RequestReplyFuture<String, String, RateDTO> future = replyingTemplate.sendAndReceive(record);
        try {
            ConsumerRecord<String, RateDTO> response = future.get(5, TimeUnit.SECONDS);
            RateDTO rate = response.value();
            if (rate == null || rate.getRateToRub() == null) {
                throw new EntityNotFoundException("Rate not found for: " + currency);
            }
            return rate;
        } catch (TimeoutException | InterruptedException | ExecutionException e) {
            throw new EntityNotFoundException("currency not found");
        }
    }
}