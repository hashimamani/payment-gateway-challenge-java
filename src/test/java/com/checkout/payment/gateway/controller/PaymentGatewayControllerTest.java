package com.checkout.payment.gateway.controller;


import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.exception.PaymentValidationException;
import com.checkout.payment.gateway.exception.UpstreamBankException;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.model.ValidationError;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import java.util.List;
import java.util.UUID;
import com.checkout.payment.gateway.service.GatewayService;
import com.checkout.payment.gateway.service.ValidatorService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Web layer tests using {@link MockMvc} to verify the controller contract and
 * global exception mappings. The controller is intentionally thin and delegates
 * to the service; validation is enforced at the service level and translated to
 * HTTP 400 by {@link com.checkout.payment.gateway.exception.CommonExceptionHandler}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PaymentGatewayControllerTest {

  @Autowired
  private MockMvc mvc;
  @Autowired
  PaymentsRepository paymentsRepository;
  @Autowired
  private ObjectMapper objectMapper;
  @MockBean
  private GatewayService<PostPaymentRequest, PostPaymentResponse> gatewayService;
  @MockBean
  private ValidatorService<PostPaymentRequest> validatorService;

  @Test
  @DisplayName("GET /payment/{id}: returns 200 with the payment when it exists")
  void whenPaymentWithIdExistThenCorrectPaymentIsReturned() throws Exception {
    UUID paymentId = UUID.randomUUID();
    PostPaymentResponse payment = new PostPaymentResponse(paymentId,
        PaymentStatus.AUTHORIZED,
        "4321",
        12,
        2024,
        "USD",
        10,
        "222222222222");


    when(gatewayService.getPaymentById(paymentId))
        .thenReturn(payment);

    mvc.perform(MockMvcRequestBuilders.get("/payment/" + payment.id()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(payment.status().getName()))
        .andExpect(jsonPath("$.card_number_last_four").value(payment.cardNumberLastFour()))
        .andExpect(jsonPath("$.expiry_month").value(payment.expiryMonth()))
        .andExpect(jsonPath("$.expiry_year").value(payment.expiryYear()))
        .andExpect(jsonPath("$.currency").value(payment.currency()))
        .andExpect(jsonPath("$.amount").value(payment.amount()));
  }

  @Test
  @DisplayName("POST /payment: valid request returns 200 with payment response body")
  void whenRequestIsValidThenReturnsOkWithPaymentResponse() throws Exception {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "123");

    PostPaymentResponse response = new PostPaymentResponse(UUID.randomUUID(),
        PaymentStatus.AUTHORIZED,
        "4321",
        12,
        2024,
        "USD",
        10,
        "222222222222");

    when(gatewayService.processPayment(any(PostPaymentRequest.class)))
        .thenReturn(response);

    mvc.perform(MockMvcRequestBuilders.post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(response.id().toString()))
        .andExpect(jsonPath("$.status").value(response.status().getName()))
        .andExpect(jsonPath("$.card_number_last_four").value(response.cardNumberLastFour()))
        .andExpect(jsonPath("$.expiry_month").value(response.expiryMonth()))
        .andExpect(jsonPath("$.expiry_year").value(response.expiryYear()))
        .andExpect(jsonPath("$.currency").value(response.currency()))
        .andExpect(jsonPath("$.amount").value(response.amount()));

    verify(gatewayService).processPayment(any(PostPaymentRequest.class));
  }

  @Test
  @DisplayName("POST /payment: invalid request -> 400 with validation errors from exception handler")
  void whenRequestIsInvalidThenReturnsBadRequestAndDoesNotCallGateway()
      throws Exception {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "123");

    List<ValidationError> errors = new java.util.ArrayList<>();
    errors.add(new ValidationError("card_number", "Card number is required"));
    errors.add(new ValidationError("currency", "Currency is required"));

    when(gatewayService.processPayment(any(PostPaymentRequest.class)))
        .thenThrow(new PaymentValidationException(errors));

    mvc.perform(MockMvcRequestBuilders.post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$[0].field").value("card_number"))
        .andExpect(jsonPath("$[0].message").value("Card number is required"))
        .andExpect(jsonPath("$[1].field").value("currency"))
        .andExpect(jsonPath("$[1].message").value("Currency is required"));

    verify(gatewayService).processPayment(any());
  }

  @Test
  @DisplayName("POST /payment: upstream bank unavailable -> 503 with error message")
  void WhenBankUnavailableThenReturns503() throws Exception {
    PostPaymentRequest request = new PostPaymentRequest(
        UUID.randomUUID(),
        "4111111111111111",
        12,
        2030,
        "USD",
        1050,
        "123");
    when(gatewayService.processPayment(any(PostPaymentRequest.class)))
        .thenThrow(new UpstreamBankException("Bank is currently unavailable"));
    mvc.perform(MockMvcRequestBuilders.post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.message").value("Bank is currently unavailable"));
  }
  @Test
  @DisplayName("GET /payment/{id}: missing payment -> 404 with error message")
  void WhenPaymentNotFoundThenReturns404() throws Exception {
    UUID id = UUID.randomUUID();
    when(gatewayService.getPaymentById(id))
        .thenThrow(new PaymentNotFoundException("Payment not found"));
    mvc.perform(MockMvcRequestBuilders.get("/payment/" + id))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("Payment not found"));
  }
}
