package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.model.ValidationResult;

/**
 * Validation service for requests of type {@code T}.
 *
 * <p>Input: a request instance to validate.</p>
 * <p>Output: a {@link ValidationResult} aggregating any validation errors (empty when valid).</p>
 * <p>Throws: none by contract.</p>
 */
public interface ValidatorService<T> {

  ValidationResult validate(T request);
}
