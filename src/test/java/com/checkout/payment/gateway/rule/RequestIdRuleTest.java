package com.checkout.payment.gateway.rule;

import com.checkout.payment.gateway.model.PostPaymentRequest;

import com.checkout.payment.gateway.model.ValidationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link RequestIdRule} validating presence of the idempotency request ID.
 */
class RequestIdRuleTest {

  private RequestIdRule rule;
  private ValidationResult result;

  @BeforeEach
  void setUp() {
    rule = new RequestIdRule();
    result = new ValidationResult();
  }

  @Test
  @DisplayName("present requestId -> valid")
  void whenRequestIdIsPresentThenValidationPasses() {
    PostPaymentRequest request = validRequest();
    rule.validate(request, result);

    assertTrue(result.isValid());
  }

  @Test
  @DisplayName("null requestId -> adds 'Request ID is required'")
  void whenRequestIdIsNullThenAddsValidationError() {
    PostPaymentRequest request = new PostPaymentRequest(
        null,
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "123"
    );

    rule.validate(request, result);

    assertFalse(result.isValid());
    assertEquals(1, result.errors().size());
    assertEquals("request_id", result.errors().get(0).field());
    assertEquals("Request ID is required", result.errors().get(0).message());
  }

  private PostPaymentRequest validRequest() {
    return new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "123"
    );
  }
}
