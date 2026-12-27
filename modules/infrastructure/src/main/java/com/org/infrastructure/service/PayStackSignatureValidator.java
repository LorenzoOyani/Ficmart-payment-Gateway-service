package com.org.infrastructure.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class PayStackSignatureValidator {


    private final String secretKey;

    public PayStackSignatureValidator(@Value("${paystack.secret.key}") String secretKey) {
        this.secretKey = secretKey;
    }

    public boolean isValid(String rawPayload, String signature) {
        if (rawPayload == null || signature == null || signature.isBlank()) {
            return false;
        }

        try{
            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(), "HmacSHA256");

            mac.init(keySpec);

            byte[] calculatedSignature = mac.doFinal(rawPayload.getBytes(StandardCharsets.UTF_8));

            byte[] receivedSignature = HexFormat.of().parseHex(signature);

            return MessageDigest.isEqual(calculatedSignature, receivedSignature);
        }catch (Exception e){
            return false;
        }

    }
}
