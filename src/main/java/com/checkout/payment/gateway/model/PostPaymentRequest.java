package com.checkout.payment.gateway.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.Serializable;
import java.util.UUID;

public record PostPaymentRequest(
    @JsonProperty("request_id")
    UUID requestId,
    @JsonProperty("card_number")
    String cardNumber,
    @JsonProperty("expiry_month")
    Integer expiryMonth,
    @JsonProperty("expiry_year")
    Integer expiryYear,
    String currency,
    Integer amount,
    String cvv
) implements Serializable { }
