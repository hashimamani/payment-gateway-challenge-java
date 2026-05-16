package com.checkout.payment.gateway.exception;

public class UpstreamBankException extends RuntimeException {
  public UpstreamBankException(String message) {
    super(message);
  }
}
