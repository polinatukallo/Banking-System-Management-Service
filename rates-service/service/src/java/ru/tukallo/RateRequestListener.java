package ru.tukallo;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Component;
import ru.tukallo.RateDTO;

@Component
@RequiredArgsConstructor
@Slf4j
public class RateRequestListener {

    private final RateGeneratorService rateGeneratorService;

    @KafkaListener(topics = "rates.requests")
    @SendTo
    public RateDTO handleRateRequest(String requestedCurrency) {
        log.info("Запрос курса для валюты: {}", requestedCurrency);
        return rateGeneratorService.getRateForCurrency(requestedCurrency);
    }
}
