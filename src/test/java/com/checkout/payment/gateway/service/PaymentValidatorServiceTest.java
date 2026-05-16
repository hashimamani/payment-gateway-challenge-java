package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.ValidationResult;
import com.checkout.payment.gateway.rule.ValidationRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link PaymentValidatorService} that ensure:
 * - A null request short-circuits with a required error and no rules are executed
 * - On valid requests, all provided rules are executed
 * - Errors added by rules propagate to the aggregated {@link ValidationResult}
 */
class PaymentValidatorServiceTest {

  @Test
  @DisplayName("validate: null request -> adds required error and does not execute rules")
  void whenRequestIsNullThenAddsRequiredErrorAndDoesNotRunRules() {
    ValidationRule<PostPaymentRequest> rule = mock(ValidationRule.class);

    PaymentValidatorService service =
        new PaymentValidatorService(List.of(rule));

    ValidationResult result = service.validate(null);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("request", result.errors().get(0).field());
    assertEquals("Payment request is required", result.errors().get(0).message());

    verify(rule, never()).validate(any(), any());
  }

  @Test
  @DisplayName("validate: valid request -> executes all rules and remains valid if none add errors")
  void whenRequestIsValidThenRunsAllRules() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "123");

    ValidationRule<PostPaymentRequest> firstRule = mock(ValidationRule.class);
    ValidationRule<PostPaymentRequest> secondRule = mock(ValidationRule.class);

    PaymentValidatorService service =
        new PaymentValidatorService(List.of(firstRule, secondRule));

    ValidationResult result = service.validate(request);

    assertTrue(result.isValid());

    verify(firstRule).validate(eq(request), any(ValidationResult.class));
    verify(secondRule).validate(eq(request), any(ValidationResult.class));
  }

  @Test
  @DisplayName("validate: single rule adds error -> result is invalid with that error")
  void whenRuleAddsErrorThenValidationResultIsInvalid() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "123");

    ValidationRule<PostPaymentRequest> rule = (req, result) ->
        result.addError("amount", "Amount is required");

    PaymentValidatorService service =
        new PaymentValidatorService(List.of(rule));

    ValidationResult result = service.validate(request);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("amount", result.errors().get(0).field());
    assertEquals("Amount is required", result.errors().get(0).message());
  }

  @Test
  @DisplayName("validate: multiple rules add errors -> all errors are returned in result")
  void whenMultipleRulesAddErrorsThenAllErrorsAreReturned() {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "123");

    ValidationRule<PostPaymentRequest> firstRule = (req, result) ->
        result.addError("card_number", "Card number is required");

    ValidationRule<PostPaymentRequest> secondRule = (req, result) ->
        result.addError("currency", "Currency is required");

    PaymentValidatorService service =
        new PaymentValidatorService(List.of(firstRule, secondRule));

    ValidationResult result = service.validate(request);

    assertFalse(result.isValid());
    assertEquals(2, result.errors().size());

    assertEquals("card_number", result.errors().get(0).field());
    assertEquals("Card number is required", result.errors().get(0).message());

    assertEquals("currency", result.errors().get(1).field());
    assertEquals("Currency is required", result.errors().get(1).message());
  }
}