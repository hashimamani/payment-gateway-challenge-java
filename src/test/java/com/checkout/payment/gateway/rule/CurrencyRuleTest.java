package com.checkout.payment.gateway.rule;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.ValidationResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link CurrencyRule} validating presence, length, and allowed set membership of currency.
 */
class CurrencyRuleTest {
  ValidationRule<PostPaymentRequest> rule = new CurrencyRule(Set.of("GBP", "USD", "EUR"));

  @Test
  @DisplayName("constructor: null allowed set -> throws IllegalArgumentException")
  void whenAllowedCurrenciesIsNullThenThrowsException() {
    IllegalArgumentException exception = assertThrows(
        IllegalArgumentException.class,
        () -> new CurrencyRule(null)
    );

    assertEquals("Allowed currencies cannot be empty", exception.getMessage());
  }

  @Test
  @DisplayName("constructor: empty allowed set -> throws IllegalArgumentException")
  void whenAllowedCurrenciesIsEmptyThenThrowsException() {
    IllegalArgumentException exception = assertThrows(
        IllegalArgumentException.class,
        () -> new CurrencyRule(Set.of())
    );

    assertEquals("Allowed currencies cannot be empty", exception.getMessage());
  }

  @Test
  @DisplayName("constructor: >3 currencies -> throws IllegalArgumentException")
  void whenAllowedCurrenciesHasMoreThanThreeValuesThenThrowsException() {
    IllegalArgumentException exception = assertThrows(
        IllegalArgumentException.class,
        () -> new CurrencyRule(Set.of("GBP", "USD", "EUR", "AED"))
    );

    assertEquals("No more than 3 currencies are allowed", exception.getMessage());
  }

  @Test
  @DisplayName("null currency -> adds 'Currency is required'")
  void whenCurrencyIsNullThenAddsRequiredError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        null,
        1050,
        "123");
    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("currency", result.errors().get(0).field());
    assertEquals("Currency is required", result.errors().get(0).message());
  }

  @Test
  @DisplayName("blank currency -> adds 'Currency is required'")
  void whenCurrencyIsBlankThenAddsRequiredError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        " ",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("currency", result.errors().get(0).field());
    assertEquals("Currency is required", result.errors().get(0).message());
  }

  @Test
  @DisplayName("length != 3 -> adds length error")
  void whenCurrencyIsNotThreeCharactersThenAddsLengthError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "US",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("currency", result.errors().get(0).field());
    assertEquals("Currency must be 3 characters", result.errors().get(0).message());
  }

  @Test
  @DisplayName("not in allowed set -> adds allowed-currency error")
  void whenCurrencyIsNotAllowedThenAddsAllowedCurrencyError() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "JPY",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("currency", result.errors().get(0).field());
    assertTrue(result.errors().get(0).message().startsWith("Currency must be one of "));
  }

  @Test
  @DisplayName("uppercase allowed currency -> valid")
  void whenCurrencyIsAllowedThenPaymentIsValid() {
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
  @DisplayName("lowercase allowed currency (normalized) -> valid")
  void whenCurrencyIsLowercaseThenPaymentIsValid() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "usd",
        1050,
        "123");

    ValidationResult result = new ValidationResult();

    rule.validate(request, result);

    assertTrue(result.isValid());
  }
}