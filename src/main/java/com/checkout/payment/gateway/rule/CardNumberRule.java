package com.checkout.payment.gateway.rule;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.ValidationResult;
import org.springframework.stereotype.Component;

@Component
/**
 * Validates that a card number is present and well-formed.
 * Adds errors:
 * - field="card_number", message="Card number is required" when missing/blank
 * - field="card_number", message="Card number must be between 14 and 19 characters long" when length invalid
 * - field="card_number", message="Card number must contain only numeric characters" when non-digits present
 */
public class CardNumberRule implements ValidationRule<PostPaymentRequest> {

  @Override
  public void validate(PostPaymentRequest request, ValidationResult result) {
    String cardNumber = request.cardNumber();

    if (cardNumber == null || cardNumber.isBlank()) {
      result.addError("card_number", "Card number is required");
      return;
    }

    if (cardNumber.length() < 14 || cardNumber.length() > 19) {
      result.addError(
          "card_number",
          "Card number must be between 14 and 19 characters long"
      );
    }

    if (!cardNumber.matches("\\d+")) {
      result.addError(
          "card_number",
          "Card number must contain only numeric characters"
      );
    }
  }
}
