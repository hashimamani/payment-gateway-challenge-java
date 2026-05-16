package com.checkout.payment.gateway.rule;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.ValidationResult;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

@Component
/**
 * Validates that expiry month and year are provided, month is 1–12, and the
 * combined expiry date is in the future relative to the current month.
 * Adds errors on fields "expiry_month" and/or "expiry_year" with descriptive messages.
 */
public class ExpiryDateRule implements ValidationRule<PostPaymentRequest> {

  @Override
  public void validate(PostPaymentRequest request, ValidationResult result) {
    Integer month = request.expiryMonth();
    Integer year = request.expiryYear();

    if (month == null) {
      result.addError("expiry_month", "Expiry month is required");
      return;
    }

    if (month < 1 || month > 12) {
      result.addError(
          "expiry_month",
          "Expiry month must be between 1 and 12"
      );
      return;
    }

    if (year == null) {
      result.addError("expiry_year", "Expiry year is required");
      return;
    }

    YearMonth expiryDate = YearMonth.of(year, month);
    YearMonth currentMonth = YearMonth.now();

    if (!expiryDate.isAfter(currentMonth)) {
      result.addError(
          "expiry_year",
          "Expiry month and year must be in the future"
      );
    }
  }
}
