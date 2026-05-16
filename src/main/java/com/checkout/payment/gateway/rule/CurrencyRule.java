package com.checkout.payment.gateway.rule;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.ValidationResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.Set;
import java.util.stream.Collectors;

@Component
/**
 * Validates that currency is provided, 3 letters, and within the configured allowed set.
 * Adds errors:
 * - field="currency", message="Currency is required" when missing/blank
 * - field="currency", message="Currency must be 3 characters" when not length 3
 * - field="currency", message="Currency must be one of <allowed>" when not in allowed set
 */
public class CurrencyRule implements ValidationRule<PostPaymentRequest> {
  private final Set<String> allowedCurrencies;
  public CurrencyRule(@Value("${payment.supported-currencies}") Set<String> allowedCurrencies) {
    if (allowedCurrencies == null || allowedCurrencies.isEmpty()) {
      throw new IllegalArgumentException("Allowed currencies cannot be empty");
    }

    if (allowedCurrencies.size() > 3) {
      throw new IllegalArgumentException("No more than 3 currencies are allowed");
    }
    this.allowedCurrencies = allowedCurrencies.stream()
        .map(String::toUpperCase)
        .collect(Collectors.toUnmodifiableSet());
  }

  @Override
  public void validate(PostPaymentRequest request, ValidationResult result) {
    String currency = request.currency();
    if (currency == null || currency.isBlank()) {
      result.addError("currency", "Currency is required");
      return;
    }
    String normalizedCurrency = currency.toUpperCase();
    if (normalizedCurrency.length() != 3) {
      result.addError(
          "currency",
          "Currency must be 3 characters"
      );
      return;
    }
    if (!allowedCurrencies.contains(normalizedCurrency)) {
      result.addError(
          "currency",
          "Currency must be one of " + allowedCurrencies
      );
    }
  }
}
