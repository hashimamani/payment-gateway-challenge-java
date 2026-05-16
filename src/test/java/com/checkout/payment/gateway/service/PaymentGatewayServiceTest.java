package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.exception.PaymentValidationException;
import com.checkout.payment.gateway.exception.UpstreamBankException;
import com.checkout.payment.gateway.model.BankPaymentRequest;
import com.checkout.payment.gateway.model.BankPaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import com.checkout.payment.gateway.model.ValidationResult;
import com.checkout.payment.gateway.service.ValidatorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link PaymentGatewayService} covering:
 * - Retrieval by ID (happy path and not found)
 * - Processing flow including idempotency check, bank call mapping, and persistence
 * - Error handling for upstream bank failures and empty responses
 * - Service-level validation short-circuit to ensure bank is never called on invalid input
 */
@ExtendWith(MockitoExtension.class)
class PaymentGatewayServiceTest {

  private static final String BANK_URL = "http://localhost:8080/payments";

  @Mock
  private PaymentsRepository paymentsRepository;

  @Mock
  private RestTemplate restTemplate;

  private GatewayService<PostPaymentRequest,PostPaymentResponse> service;
  
  @Mock
  private ValidatorService<PostPaymentRequest> validatorService;

  @BeforeEach
  void setUp() {
    service = new PaymentGatewayService(paymentsRepository, restTemplate, BANK_URL, validatorService);
  }

  @Test
  @DisplayName("getPaymentById: returns payment when it exists")
  void whenGetPaymentByIdAndPaymentExistsThenReturnsPayment() {
    UUID id = UUID.randomUUID();

    PostPaymentResponse payment = new PostPaymentResponse(id,
        PaymentStatus.AUTHORIZED,
        "4321",
        12,
        2024,
        "USD",
        10,
        "222222222222");

    when(paymentsRepository.get(id)).thenReturn(Optional.of(payment));

    PostPaymentResponse result = service.getPaymentById(id);

    assertEquals(payment, result);
    verify(paymentsRepository).get(id);
  }

  @Test
  @DisplayName("getPaymentById: throws PaymentNotFoundException when payment is missing")
  void whenGetPaymentByIdAndPaymentDoesNotExistThenThrowsPaymentNotFoundException() {
    UUID id = UUID.randomUUID();

    when(paymentsRepository.get(id)).thenReturn(Optional.empty());

    assertThrows(
        PaymentNotFoundException.class,
        () -> service.getPaymentById(id)
    );

    verify(paymentsRepository).get(id);
  }

  @Test
  @DisplayName("processPayment: bank authorizes -> returns AUTHORIZED response and persists")
  void whenBankAuthorizesPaymentThenReturnsAuthorizedPaymentResponse() {
    when(validatorService.validate(any())).thenReturn(new ValidationResult());
    PostPaymentRequest request = validRequest();

    BankPaymentResponse bankResponse = new BankPaymentResponse(true,"auth-123");

    when(paymentsRepository.get(request.requestId())).thenReturn(Optional.empty());

    when(restTemplate.postForEntity(
        eq(BANK_URL),
        any(BankPaymentRequest.class),
        eq(BankPaymentResponse.class)
    )).thenReturn(ResponseEntity.ok(bankResponse));

    PostPaymentResponse response = service.processPayment(request);

    assertNotNull(response.id());
    assertEquals(PaymentStatus.AUTHORIZED, response.status());
    assertEquals("1111", response.cardNumberLastFour());
    assertEquals(1050, response.amount());
    assertEquals("USD", response.currency());
    assertEquals(12, response.expiryMonth());
    assertEquals(2030, response.expiryYear());
    assertEquals("auth-123", response.bankAuthorizationCode());


    verify(paymentsRepository).add(response);
  }

  @Test
  @DisplayName("processPayment: bank declines -> returns DECLINED response and persists")
  void whenBankDeclinesPaymentThenReturnsDeclinedPaymentResponse() {
    when(validatorService.validate(any())).thenReturn(new ValidationResult());
    PostPaymentRequest request = validRequest();

    BankPaymentResponse bankResponse = new BankPaymentResponse(false,null);

    when(paymentsRepository.get(request.requestId())).thenReturn(Optional.empty());
    when(restTemplate.postForEntity(
        eq(BANK_URL),
        any(BankPaymentRequest.class),
        eq(BankPaymentResponse.class)
    )).thenReturn(ResponseEntity.ok(bankResponse));

    PostPaymentResponse response = service.processPayment(request);

    assertNotNull(response.id());
    assertEquals(PaymentStatus.DECLINED, response.status());
    assertEquals("1111", response.cardNumberLastFour());
    assertNull(response.bankAuthorizationCode());

    verify(paymentsRepository).add(response);
  }

  @Test
  @DisplayName("processPayment: sends correctly mapped BankPaymentRequest when not already processed")
  void whenPaymentHasNotAlreadyBeenProcessedThenSendsExpectedBankPaymentRequest() {
    when(validatorService.validate(any())).thenReturn(new ValidationResult());
    PostPaymentRequest request = validRequest();

    BankPaymentResponse bankResponse = new BankPaymentResponse(true, "auth-123");
    when(paymentsRepository.get(request.requestId())).thenReturn(Optional.empty());
    when(restTemplate.postForEntity(
        eq(BANK_URL),
        any(BankPaymentRequest.class),
        eq(BankPaymentResponse.class)
    )).thenReturn(ResponseEntity.ok(bankResponse));

    service.processPayment(request);

    ArgumentCaptor<BankPaymentRequest> captor =
        ArgumentCaptor.forClass(BankPaymentRequest.class);

    verify(paymentsRepository).get(request.requestId()); // verify idempotency check.

    verify(restTemplate).postForEntity(
        eq(BANK_URL),
        captor.capture(),
        eq(BankPaymentResponse.class)
    );

    BankPaymentRequest bankRequest = captor.getValue();

    assertEquals("4111111111111111", bankRequest.cardNumber());
    assertEquals("12/2030", bankRequest.expiryDate());
    assertEquals("USD", bankRequest.currency());
    assertEquals(1050, bankRequest.amount());
    assertEquals("123", bankRequest.cvv());
  }

  @Test
  @DisplayName("processPayment: idempotency -> returns existing payment and does not call bank")
  void whenPaymentRequestAlreadyProcessedThenReturnsExistingPaymentAndDoesNotCallBank() {
    when(validatorService.validate(any())).thenReturn(new ValidationResult());
    PostPaymentRequest request = validRequest();
    PostPaymentResponse existingPayment = new PostPaymentResponse(
        request.requestId(),
        PaymentStatus.AUTHORIZED,
        "1111",
        12,
        2030,
        "USD",
        1050,
        "auth-123"
    );

    when(paymentsRepository.get(request.requestId()))
        .thenReturn(Optional.of(existingPayment));
    PostPaymentResponse result = service.processPayment(request);
    assertEquals(existingPayment, result);
    verify(paymentsRepository).get(request.requestId());
    verifyNoInteractions(restTemplate);
    verify(paymentsRepository, never()).add(any());
  }


  @Test
  @DisplayName("processPayment: empty bank body -> throws UpstreamBankException and does not persist")
  void whenBankReturnsEmptyBodyThenThrowsUpstreamBankException() {
    when(validatorService.validate(any())).thenReturn(new ValidationResult());
    PostPaymentRequest request = validRequest();
    when(paymentsRepository.get(request.requestId())).thenReturn(Optional.empty());
    when(restTemplate.postForEntity(
        eq(BANK_URL),
        any(BankPaymentRequest.class),
        eq(BankPaymentResponse.class)
    )).thenReturn(ResponseEntity.ok(null));

    assertThrows(
        UpstreamBankException.class,
        () -> service.processPayment(request)
    );

    verify(paymentsRepository, never()).add(any());
  }

  @Test
  @DisplayName("processPayment: bank unavailable (503) -> throws UpstreamBankException and does not persist")
  void whenBankIsUnavailableThenThrowsUpstreamBankException() {
    when(validatorService.validate(any())).thenReturn(new ValidationResult());
    PostPaymentRequest request = validRequest();
    when(paymentsRepository.get(request.requestId())).thenReturn(Optional.empty());
    when(restTemplate.postForEntity(
        eq(BANK_URL),
        any(BankPaymentRequest.class),
        eq(BankPaymentResponse.class)
    )).thenThrow(HttpServerErrorException.ServiceUnavailable.class);

    assertThrows(
        UpstreamBankException.class,
        () -> service.processPayment(request)
    );

    verify(paymentsRepository, never()).add(any());
  }

  @Test
  @DisplayName("processPayment: validation fails -> bank is not called and nothing is persisted")
  void whenValidationFailsThenBankIsNotCalledAndNothingIsPersisted() {
    ValidationResult invalid = new ValidationResult();
    invalid.addError("card_number", "Card number is required");
    when(validatorService.validate(any())).thenReturn(invalid);

    PostPaymentRequest request = validRequest();

    assertThrows(PaymentValidationException.class, () -> service.processPayment(request));

    verifyNoInteractions(restTemplate);
    verify(paymentsRepository, never()).get(any());
    verify(paymentsRepository, never()).add(any());
  }

  private PostPaymentRequest validRequest() {
    return new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "123");
  }
}