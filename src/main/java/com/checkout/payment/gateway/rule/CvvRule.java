package com.checkout.payment.gateway.rule;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.ValidationResult;
import org.springframework.stereotype.Component;

@Component
/**
 * Validates that CVV is provided, numeric, and length 3–4.
 * Adds errors:
 * - field="cvv", message="CVV is required" when missing/blank
 * - field="cvv", message="CVV must be 3 to 4 characters long" when length invalid
 * - field="cvv", message="CVV must contain only numeric characters" when non-digits present
 */
public class CvvRule implements ValidationRule<PostPaymentRequest> {

  @Override
  public void validate(PostPaymentRequest request, ValidationResult result) {
    String cvv = request.cvv();
    if (cvv == null || cvv.isBlank()) {
      result.addError("cvv", "CVV is required");
      return;
    }

    if (cvv.length() < 3 || cvv.length() > 4) {
      result.addError(
          "cvv",
          "CVV must be 3 to 4 characters long"
      );
    }
    if (!cvv.matches("\\d+")) {
      result.addError(
          "cvv",
          "CVV must contain only numeric characters"
      );
    }
  }
}
