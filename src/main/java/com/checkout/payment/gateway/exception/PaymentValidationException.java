package com.checkout.payment.gateway.exception;

import com.checkout.payment.gateway.model.ValidationError;
import java.util.List;

public class PaymentValidationException extends RuntimeException {

  private final List<ValidationError> errors;

  public PaymentValidationException(List<ValidationError> errors) {
    super("Payment request validation failed");
    this.errors = errors;
  }

  public List<ValidationError> getErrors() {
    return errors;
  }
}
