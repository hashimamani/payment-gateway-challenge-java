package com.checkout.payment.gateway.rule;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.ValidationResult;
import org.springframework.stereotype.Component;

@Component
/**
 * Validates that the payment amount is provided and non-negative.
 * Adds errors:
 * - field="amount", message="Amount is required" when missing
 * - field="amount", message="Amount must be a positive integer in minor currency units" when < 0
 */
public class AmountRule implements ValidationRule<PostPaymentRequest> {

  @Override
  public void validate(PostPaymentRequest request, ValidationResult result) {
    Integer amount = request.amount();
    if (amount == null) {
      result.addError("amount", "Amount is required");
      return;
    }

    if (amount < 0) {
      result.addError(
          "amount",
          "Amount must be a positive integer in minor currency units"
      );
    }
  }
}
