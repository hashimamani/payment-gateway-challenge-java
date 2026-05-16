package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.ValidationResult;
import com.checkout.payment.gateway.rule.ValidationRule;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
/**
 * Applies a composed set of validation rules to {@link PostPaymentRequest}.
 *
 * <p>Design decisions:</p>
 * <ul>
 *   <li>Composition over conditionals: the service receives a {@code List<ValidationRule<PostPaymentRequest>>}
 *       and iterates over it. Each rule focuses on a single concern (e.g., amount, card number),
 *       which keeps rules small, testable, and easy to extend.</li>
 *   <li>Spring-driven rule injection: Spring automatically injects all beans implementing
 *       {@code ValidationRule<PostPaymentRequest>} into the constructor parameter {@code rules}.
 *       Adding a new rule is as simple as creating a {@code @Component} that implements the
 *       interface—no wiring changes here.</li>
 *   <li>Aggregated feedback: instead of failing fast, all rules contribute errors to a single
 *       {@link ValidationResult}. Callers receive a complete list of issues to return to clients.</li>
 *   <li>Null-safety: a null request short-circuits with a single error under field "request",
 *       ensuring downstream rules are never invoked with invalid input.</li>
 * </ul>
 */
public class PaymentValidatorService implements ValidatorService<PostPaymentRequest> {
  private final List<ValidationRule<PostPaymentRequest>> rules;

  public PaymentValidatorService(List<ValidationRule<PostPaymentRequest>> rules) {
    this.rules = rules;
  }

  @Override
  public ValidationResult validate(PostPaymentRequest request) {

    ValidationResult result = new ValidationResult();

    if (request == null) {
      result.addError(
          "request",
          "Payment request is required"
      );
      return result;
    }

    // Apply each independently-verified rule; rules add errors to the shared result.
    for (ValidationRule<PostPaymentRequest> rule : rules) {
      rule.validate(request, result);
    }
    return result;
  }
}
