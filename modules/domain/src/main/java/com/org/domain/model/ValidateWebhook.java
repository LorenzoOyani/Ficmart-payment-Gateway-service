package com.org.domain.model;

public record ValidateWebhook(String eventType, String providerTransactionId, String referenceId ){
    public boolean isSupported (){
        return providerTransactionId != null;
    }

}
