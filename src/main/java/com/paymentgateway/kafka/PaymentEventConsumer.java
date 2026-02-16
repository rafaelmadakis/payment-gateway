package com.paymentgateway.kafka;

import com.paymentgateway.domain.event.PaymentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventConsumer.class);

    @KafkaListener(
            topics = "${app.kafka.topic.payment-events}",
            groupId = "${app.kafka.consumer.group-id}"
    )
    public void consume(PaymentEvent event) {
        log.info("Consumed payment event: paymentId={}, status={}, previousStatus={}",
                event.paymentId(), event.status(), event.previousStatus());
    }
}
