package com.checkout.payment.gateway.rule;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.ValidationResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link ExpiryDateRule} validating presence of month/year, month range, and that
 * the expiry date is strictly in the future relative to the current month.
 */
class ExpiryDateRuleTest {

  private final ValidationRule<PostPaymentRequest> rule = new ExpiryDateRule();

  @Test
  @DisplayName("null month -> adds 'Expiry month is required'")
  void whenExpiryMonthIsNullThenAddsRequiredError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        null,
        2030,
        "USD",
        1050,
        "123");
    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("expiry_month", result.errors().get(0).field());
    assertEquals(
        "Expiry month is required",
        result.errors().get(0).message()
    );
  }

  @Test
  @DisplayName("month < 1 -> adds range error")
  void whenExpiryMonthIsLessThanOneThenAddsRangeError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        0,
        2030,
        "USD",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("expiry_month", result.errors().get(0).field());
    assertEquals(
        "Expiry month must be between 1 and 12",
        result.errors().get(0).message()
    );
  }

  @Test
  @DisplayName("month > 12 -> adds range error")
  void whenExpiryMonthIsGreaterThanTwelveThenAddsRangeError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        13,
        2030,
        "USD",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("expiry_month", result.errors().get(0).field());
    assertEquals(
        "Expiry month must be between 1 and 12",
        result.errors().get(0).message()
    );
  }

  @Test
  @DisplayName("null year -> adds 'Expiry year is required'")
  void whenExpiryYearIsNullThenAddsRequiredError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        null,
        "USD",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("expiry_year", result.errors().get(0).field());
    assertEquals(
        "Expiry year is required",
        result.errors().get(0).message()
    );
  }

  @Test
  @DisplayName("past date -> adds 'must be in the future' error")
  void whenExpiryDateIsInThePastThenAddsFutureDateError() {
    YearMonth previousMonth = YearMonth.now().minusMonths(1);

    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        previousMonth.getMonthValue(),
        previousMonth.getYear(),
        "USD",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("expiry_year", result.errors().get(0).field());
    assertEquals(
        "Expiry month and year must be in the future",
        result.errors().get(0).message()
    );
  }

  @Test
  @DisplayName("current month -> adds 'must be in the future' error")
  void whenExpiryDateIsCurrentMonthThenAddsFutureDateError() {
    YearMonth currentMonth = YearMonth.now();

    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        currentMonth.getMonthValue(),
        currentMonth.getYear(),
        "USD",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("expiry_year", result.errors().get(0).field());
    assertEquals(
        "Expiry month and year must be in the future",
        result.errors().get(0).message()
    );
  }

  @Test
  @DisplayName("future date -> valid")
  void whenExpiryDateIsInTheFutureThenPaymentIsValid() {
    YearMonth nextMonth = YearMonth.now().plusMonths(1);

    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        nextMonth.getMonthValue(),
        nextMonth.getYear(),
        "USD",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertTrue(result.isValid());
  }
}