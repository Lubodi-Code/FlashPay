package com.flashpay.infrastructure.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashpay.application.EventSerializer;
import com.flashpay.domain.model.Transfer;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class JacksonEventSerializer implements EventSerializer {

    private final ObjectMapper objectMapper;

    public JacksonEventSerializer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String toJson(Transfer transfer) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("transferId", transfer.id().toString());
        payload.put("sourceAccountId", transfer.sourceAccountId().toString());
        payload.put("destinationAccountId", transfer.destinationAccountId().toString());
        payload.put("amountMinor", transfer.amount().minorUnits());
        payload.put("currency", transfer.amount().currency());
        payload.put("status", transfer.status().name());
        payload.put("occurredAt", transfer.createdAt().toString());
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize TransferCompleted event", e);
        }
    }
}
