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
 * Tests for {@link CvvRule} validating presence, length (3–4), and numeric-only CVV.
 */
class CvvRuleTest {

  private final ValidationRule<PostPaymentRequest> rule = new CvvRule();

  @Test
  @DisplayName("null CVV -> adds 'CVV is required'")
  void whenCvvIsNullThenAddsRequiredError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        null);
    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("cvv", result.errors().get(0).field());
    assertEquals("CVV is required", result.errors().get(0).message());
  }

  @Test
  @DisplayName("blank CVV -> adds 'CVV is required'")
  void whenCvvIsBlankThenAddsRequiredError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        " ");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("cvv", result.errors().get(0).field());
    assertEquals("CVV is required", result.errors().get(0).message());
  }

  @Test
  @DisplayName("length < 3 -> adds length error")
  void whenCvvIsLessThanThreeCharactersThenAddsLengthError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "12");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("cvv", result.errors().get(0).field());
    assertEquals("CVV must be 3 to 4 characters long", result.errors().get(0).message());
  }

  @Test
  @DisplayName("length > 4 -> adds length error")
  void whenCvvIsMoreThanFourCharactersThenAddsLengthError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "12345");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("cvv", result.errors().get(0).field());
    assertEquals("CVV must be 3 to 4 characters long", result.errors().get(0).message());
  }

  @Test
  @DisplayName("non-digit characters -> adds numeric-only error")
  void whenCvvContainsNonNumericCharactersThenAddsNumericError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "12A");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("cvv", result.errors().get(0).field());
    assertEquals("CVV must contain only numeric characters", result.errors().get(0).message());
  }

  @Test
  @DisplayName("invalid length + non-digits -> adds both errors")
  void whenCvvHasInvalidLengthAndContainsNonNumericCharactersThenAddsMultipleErrors() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "1A");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(2, result.errors().size());

    assertEquals("cvv", result.errors().get(0).field());
    assertEquals("CVV must be 3 to 4 characters long", result.errors().get(0).message());

    assertEquals("cvv", result.errors().get(1).field());
    assertEquals("CVV must contain only numeric characters", result.errors().get(1).message());
  }

  @Test
  @DisplayName("3 digits -> valid")
  void whenCvvIsThreeDigitsThenPaymentIsValid() {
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

  @Test
  @DisplayName("4 digits -> valid")
  void whenCvvIsFourDigitsThenPaymentIsValid() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "1234");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertTrue(result.isValid());
  }
}
