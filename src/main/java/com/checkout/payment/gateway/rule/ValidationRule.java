package com.checkout.payment.gateway.rule;

import com.checkout.payment.gateway.model.ValidationResult;

public interface ValidationRule<T> {
  void validate(T request, ValidationResult result);
}
