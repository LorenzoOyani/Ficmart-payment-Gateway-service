package com.org.gateway.controller;

import com.org.infrastructure.service.PayStackSignatureValidator;
import com.org.infrastructure.service.PayStackWebhookPayloadValidator;
import com.org.infrastructure.service.WebhookIngestionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {

    private final PayStackSignatureValidator signatureValidator;
    private final WebhookIngestionService webhookIngestionService;


    public WebhookController(PayStackSignatureValidator signatureValidator, WebhookIngestionService webhookIngestionService) {
        this.signatureValidator = signatureValidator;

        this.webhookIngestionService = webhookIngestionService;
    }


    public ResponseEntity<?> recievePaystackWebhook(@RequestBody String rawPayload,
                                                    @RequestHeader(value = "x-paystack-signature", required = false) String signature){

        boolean validSignature = signatureValidator.isValid(rawPayload, signature);
        if (!validSignature) {
            ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        webhookIngestionService.recieveWebhook(rawPayload);

        new ResponseEntity<>(HttpStatus.OK);


        return ResponseEntity.ok().build();
    }
}