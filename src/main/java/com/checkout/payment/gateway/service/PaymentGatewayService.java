package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.exception.PaymentValidationException;
import com.checkout.payment.gateway.exception.UpstreamBankException;
import com.checkout.payment.gateway.model.BankPaymentRequest;
import com.checkout.payment.gateway.model.BankPaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.model.ValidationResult;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

@Service
/**
 * Orchestrates payment processing: validate, ensure idempotency, call the bank, and persist.
 *
 * <p>Key design decisions:</p>
 * <ul>
 *   <li>Single validation enforcement point at the service layer via {@link ValidatorService}.
 *       This guarantees validation for any caller (HTTP controller, batch job, message consumer),
 *       and keeps the controller thin. Validation failures raise {@link PaymentValidationException}
 *       which is translated to HTTP 400 by {@code CommonExceptionHandler}.</li>
 *   <li>Idempotency by requestId: before calling the bank, we look up an existing payment by
 *       {@code requestId}. If found, the stored response is returned. This prevents duplicate
 *       charges and makes retries safe.</li>
 *   <li>External integration isolation: the upstream bank is called via {@link RestTemplate}
 *       against a configurable URL (property {@code payment.bank-url}). We convert to a dedicated
 *       {@link BankPaymentRequest} and map {@link BankPaymentResponse} back to our domain model.</li>
 *   <li>Resilience and error mapping: upstream 503 errors are mapped to {@link UpstreamBankException}
 *       so the web layer can return 503 Service Unavailable consistently. Empty bodies are treated
 *       as upstream faults as well.</li>
 *   <li>PII minimization: only the last four card digits are stored and returned; the full PAN is
 *       never persisted.</li>
 * </ul>
 */
public class PaymentGatewayService implements
    GatewayService<PostPaymentRequest, PostPaymentResponse> {

  private static final Logger LOG = LoggerFactory.getLogger(PaymentGatewayService.class);
  private final PaymentsRepository paymentsRepository;
  private final RestTemplate restTemplate;
  private final String bankPaymentUrl;
  private final ValidatorService<PostPaymentRequest> validatorService;

  public PaymentGatewayService(PaymentsRepository paymentsRepository, RestTemplate restTemplate,
      @Value("${payment.bank-url}") String bankPaymentUrl,
      ValidatorService<PostPaymentRequest> validatorService) {
    this.paymentsRepository = paymentsRepository;
    this.restTemplate = restTemplate;
    this.bankPaymentUrl = bankPaymentUrl;
    this.validatorService = validatorService;
  }

  @Override
  public PostPaymentResponse getPaymentById(UUID id) {
    LOG.debug("Requesting access to to payment with ID {}", id);
    return paymentsRepository.get(id).orElseThrow(() -> new PaymentNotFoundException("Invalid ID"));
  }

  @Override
  public PostPaymentResponse processPayment(PostPaymentRequest paymentRequest) {
    try {
      // 1) Validate at service layer to ensure enforcement regardless of caller
      ValidationResult validation = validatorService.validate(paymentRequest);
      if (!validation.isValid()) {
        throw new PaymentValidationException(validation.errors());
      }
      // 2) Idempotency check by requestId: return previously stored response if present
      Optional<PostPaymentResponse> existingPayment = this.paymentsRepository.get(
          paymentRequest.requestId());
      if (existingPayment.isPresent()) {
        return existingPayment.get();
      }
      // 3) Call upstream bank with a dedicated request model
      BankPaymentRequest bankRequest = toBankPaymentRequest(paymentRequest);
      ResponseEntity<BankPaymentResponse> bankResponse =
          restTemplate.postForEntity(
              bankPaymentUrl,
              bankRequest,
              BankPaymentResponse.class
          );
      BankPaymentResponse responseBody = bankResponse.getBody();
      if (responseBody == null) {
        throw new UpstreamBankException("Empty response from bank simulator");
      }

      // 4) Map upstream response to domain and persist a masked/PII-minimized record
      PostPaymentResponse paymentResponse = toPostPaymentResponse(paymentRequest, responseBody);
      paymentsRepository.add(paymentResponse);
      return paymentResponse;
    } catch (HttpServerErrorException.ServiceUnavailable ex) {
      throw new UpstreamBankException("Bank is currently unavailable");
    }
  }

  private BankPaymentRequest toBankPaymentRequest(PostPaymentRequest request) {
    return new BankPaymentRequest(
        request.cardNumber(),
        formatExpiryDate(request.expiryMonth(), request.expiryYear()),
        request.currency(),
        request.amount(),
        request.cvv()
    );
  }

  private PostPaymentResponse toPostPaymentResponse(
      PostPaymentRequest request,
      BankPaymentResponse bankResponse
  ) {
    PaymentStatus status =
        bankResponse.authorized() ? PaymentStatus.AUTHORIZED : PaymentStatus.DECLINED;
    String authorizationCode = bankResponse.authorizationCode();
    String cardNumber = getLastFour(request.cardNumber());
    return new PostPaymentResponse(
        request.requestId(),
        status,
        cardNumber,
        request.expiryMonth(),
        request.expiryYear(),
        request.currency(),
        request.amount(),
        authorizationCode);
  }

  private String formatExpiryDate(Integer month, Integer year) {
    return String.format("%02d/%d", month, year);
  }

  /**
   * Returns the last four digits of a PAN for safe storage/display.
   */
  private String getLastFour(String cardNumber) {
    return cardNumber.substring(cardNumber.length() - 4);
  }
}
