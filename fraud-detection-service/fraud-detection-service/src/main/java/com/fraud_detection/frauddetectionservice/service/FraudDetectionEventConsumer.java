package com.fraud_detection.frauddetectionservice.service;

import java.util.Map;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class FraudDetectionEventConsumer {
    private final FraudDetectionService fraudDetectionService;


    /** Listen to transaction.initiated topic
     * every transaction goes through fraud check befor completing
     * @param payload**/
    @KafkaListener(topics = "transaction.initiated" , groupId= "fraud-detection-group")
    public void consumeTransactionInitiated(Map<String, Object> payload) {

        log.info("Received transaction for fraud check: {}",
                payload.get("transactionId"));

        try {
            fraudDetectionService.checkTransaction(payload);
        } catch (Exception e) {
                    log.error("Fraud check failed for transaction {}: {}",
            payload.get("transactionId"), e.getMessage(), e);
        }
    }
}
