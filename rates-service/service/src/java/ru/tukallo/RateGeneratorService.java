package ru.tukallo;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.tukallo.exceptions.CurrencyNotFoundException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
@Slf4j
public class RateGeneratorService {

    private static final String RATES_TOPIC = "rates.updates";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    private final Map<String, BigDecimal> currentRates = new ConcurrentHashMap<>(Map.of(
            "USD", BigDecimal.valueOf(100.00),
            "EUR", BigDecimal.valueOf(150.00)
    ));

    @Scheduled(fixedRateString = "${app.rates.publish-interval-ms:10000}")
    public void generateRates() {
        currentRates.forEach((currency, currentRate) -> {
            BigDecimal newRate = nextRate(currentRate);
            currentRates.put(currency, newRate);

            RateDTO rateInfo = new RateDTO(currency, newRate, LocalDateTime.now());
            CompletableFuture<SendResult<String, Object>> future =
                    kafkaTemplate.send(RATES_TOPIC, currency, rateInfo);

            future.whenComplete((result, ex) -> {
                if (ex == null) {
                    log.info("Опубликован курс: {} = {} (offset={})",
                            currency, newRate, result.getRecordMetadata().offset());
                } else {
                    log.error("Не удалось опубликовать курс {}={}: {}",
                            currency, newRate, ex.getMessage(), ex);
                }
            });
        });
    }

    public RateDTO getRateForCurrency(String currency) {
        BigDecimal rate = currentRates.get(currency);
        if (rate == null) {
            throw new CurrencyNotFoundException("Currency not supported: " + currency);
        }
        return new RateDTO(currency, rate, LocalDateTime.now());
    }

    private BigDecimal nextRate(BigDecimal currentRate) {
        double fluctuation = ThreadLocalRandom.current().nextDouble(-0.5, 0.5);
        BigDecimal newRate = currentRate.add(BigDecimal.valueOf(fluctuation))
                .setScale(2, RoundingMode.HALF_UP);
        return newRate.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.valueOf(60) : newRate;
    }
}
