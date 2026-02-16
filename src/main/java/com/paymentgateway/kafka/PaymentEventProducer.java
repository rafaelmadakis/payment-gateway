package com.paymentgateway.kafka;

import com.paymentgateway.domain.event.PaymentEvent;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventProducer {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventProducer.class);

    private final KafkaTemplate<String, PaymentEvent> kafkaTemplate;
    private final String topicName;

    public PaymentEventProducer(
            KafkaTemplate<String, PaymentEvent> kafkaTemplate,
            @Value("${app.kafka.topic.payment-events}") String topicName) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicName = topicName;
    }

    public void publish(PaymentEvent event) {
        String key = event.paymentId().toString();
        log.info("Publishing payment event: paymentId={}, status={}", event.paymentId(), event.status());

        CompletableFuture<SendResult<String, PaymentEvent>> future =
                kafkaTemplate.send(topicName, key, event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish payment event for paymentId={}: {}",
                        event.paymentId(), ex.getMessage(), ex);
            } else {
                log.info("Payment event published successfully: paymentId={}, offset={}",
                        event.paymentId(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}
