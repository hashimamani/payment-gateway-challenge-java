package com.checkout.payment.gateway.rule;

import com.checkout.payment.gateway.model.PostPaymentRequest;

import com.checkout.payment.gateway.model.ValidationResult;
import org.springframework.stereotype.Component;

@Component
/**
 * Validates that the request id (idempotency key) is provided.
 * Adds error: field="request_id", message="Request ID is required" when missing.
 */
public class RequestIdRule implements ValidationRule<PostPaymentRequest> {
  @Override
  public void validate(PostPaymentRequest request, ValidationResult result) {
    if (request.requestId() == null) {
      result.addError("request_id", "Request ID is required");
    }
  }
}
