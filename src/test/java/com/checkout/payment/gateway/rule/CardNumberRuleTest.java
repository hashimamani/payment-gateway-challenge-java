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
 * Tests for {@link CardNumberRule} validating presence, length, and numeric format of card number.
 */
class CardNumberRuleTest {

  private final ValidationRule<PostPaymentRequest> rule = new CardNumberRule();

  @Test
  @DisplayName("null card number -> adds 'Card number is required'")
  void whenCardNumberIsNullThenAddsRequiredError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        null,
        12,
        2030,
        "USD",
        1050,
        "123");
    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("card_number", result.errors().get(0).field());
    assertEquals(
        "Card number is required",
        result.errors().get(0).message()
    );
  }

  @Test
  @DisplayName("blank card number -> adds 'Card number is required'")
  void whenCardNumberIsBlankThenAddsRequiredError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "",
        12,
        2030,
        "USD",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("card_number", result.errors().get(0).field());
    assertEquals(
        "Card number is required",
        result.errors().get(0).message()
    );
  }

  @Test
  @DisplayName("length < 14 -> adds length error")
  void whenCardNumberIsLessThan14CharactersThenAddsLengthError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111",
        12,
        2030,
        "USD",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("card_number", result.errors().get(0).field());
    assertEquals(
        "Card number must be between 14 and 19 characters long",
        result.errors().get(0).message()
    );
  }

  @Test
  @DisplayName("length > 19 -> adds length error")
  void whenCardNumberIsMoreThan19CharactersThenAddsLengthError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "41111111111111111111111111",
        12,
        2030,
        "USD",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("card_number", result.errors().get(0).field());
    assertEquals(
        "Card number must be between 14 and 19 characters long",
        result.errors().get(0).message()
    );
  }

  @Test
  @DisplayName("non-digit characters -> adds numeric-only error")
  void whenCardNumberContainsNonNumericCharactersThenAddsNumericError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "41111111BC1111111",
        12,
        2030,
        "USD",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("card_number", result.errors().get(0).field());
    assertEquals(
        "Card number must contain only numeric characters",
        result.errors().get(0).message()
    );
  }

  @Test
  @DisplayName("well-formed number -> valid")
  void whenCardNumberIsValidThenPaymentIsValid() {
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
