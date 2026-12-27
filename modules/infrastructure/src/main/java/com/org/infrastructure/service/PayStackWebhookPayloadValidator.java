package com.org.infrastructure.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.org.domain.model.ValidateWebhook;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class PayStackWebhookPayloadValidator {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final Set<?> SUPPORTED_EVENT = Set.of("charge.success"); //IMMUTABLE

    public ValidateWebhook validate(String rawPayload){
        if (rawPayload == null || rawPayload.isBlank()) return null;

        final JsonNode root;

        try{
            root = objectMapper.readTree(rawPayload);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(
                    "Webhook payload must be valid JSON",
                    e);
        }

        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException(
                    "Webhook payload must be a JSON object");
        }
        JsonNode eventNode = root.get("event");
        if (eventNode == null || !eventNode.isTextual() || eventNode.asText().isBlank()) {
            throw new IllegalArgumentException("Missing or invalid event type");
        }

        String eventType = eventNode.asText();

        if (!SUPPORTED_EVENT.contains(eventType)) {
            return new ValidateWebhook(eventType, null, null);
        }
        JsonNode data = root.get("data");

        if (data == null || !data.isObject()) {
            throw new IllegalArgumentException(
                    "Missing or invalid transaction data");
        }

        JsonNode idNode = data.get("id");
        JsonNode referenceNode = data.get("reference");
        JsonNode statusNode = data.get("status");
        JsonNode amountNode = data.get("amount");
        JsonNode currencyNode = data.get("currency");

        if (idNode == null || !idNode.isIntegralNumber() || !idNode.canConvertToLong() || idNode.longValue() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid provider transaction ID");
        }

        if (referenceNode == null || !referenceNode.isTextual() || referenceNode.asText().isBlank()) {
            throw new IllegalArgumentException(
                    "Missing transaction reference");
        }

        if (statusNode == null || !statusNode.isTextual() || !"success".equals(statusNode.asText())) {
            throw new IllegalArgumentException(
                    "Invalid charge.success transaction status");
        }

        if (amountNode == null || !(amountNode.isNumber() || amountNode.isTextual()) || amountNode.asText().isBlank()) {
            throw new IllegalArgumentException(
                    "Missing or invalid transaction amount");
        }

        if (currencyNode == null || !currencyNode.isTextual() || !currencyNode.asText().matches("[A-Z]{3}")) {
            throw new IllegalArgumentException(
                    "Invalid transaction currency");
        }

        return new ValidateWebhook(eventType, idNode.asText(), referenceNode.asText());
    }




}





