package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.exception.PaymentValidationException;
import com.checkout.payment.gateway.exception.UpstreamBankException;
import java.util.UUID;

/**
 * Service contract for payment gateway operations.
 *
 * <p>Types:</p>
 * <ul>
 *   <li>{@code T} — input request model</li>
 *   <li>{@code U} — output response model</li>
 * </ul>
 */
public interface GatewayService<T, U> {

  /**
   * Input: payment identifier.
   * Output: previously stored response for that payment.
   * Throws: {@link PaymentNotFoundException} when the ID is unknown.
   */
  U getPaymentById(UUID id) throws PaymentNotFoundException;

  /**
   * Input: new payment request.
   * Output: processed payment response.
   * Throws: {@link PaymentValidationException} for invalid input,
   * {@link UpstreamBankException} for upstream/bank issues.
   */
  U processPayment(T request) throws PaymentValidationException, UpstreamBankException;
}
