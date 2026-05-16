package com.checkout.payment.gateway.rule;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.ValidationResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link AmountRule} validating presence and non-negative amount
 * in minor currency units.
 */
class AmountRuleTest {

  private final ValidationRule<PostPaymentRequest> rule = new AmountRule();

  @Test
  @DisplayName("null amount -> adds 'Amount is required' error")
  void whenAmountIsNullThenAddsRequiredError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        null,
        "123");
    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("amount", result.errors().get(0).field());
    assertEquals("Amount is required", result.errors().get(0).message());
  }

  @Test
  @DisplayName("negative amount -> adds 'must be a positive integer' error")
  void whenAmountIsNegativeThenAddsPositiveIntegerError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        -1,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("amount", result.errors().get(0).field());
    assertEquals(
        "Amount must be a positive integer in minor currency units",
        result.errors().get(0).message()
    );
  }

  @Test
  @DisplayName("zero amount -> valid (allowed)")
  void whenAmountIsZeroThenPaymentIsValid() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        0,
        "123");
    ValidationResult result = new ValidationResult();
    rule.validate(request, result);
    assertTrue(result.isValid());
  }

  @Test
  @DisplayName("positive amount -> valid")
  void whenAmountIsPositiveThenPaymentIsValid() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "123");
    ValidationResult result = new ValidationResult();
    rule.validate(request, result);
    assertTrue(result.isValid());
  }
}
