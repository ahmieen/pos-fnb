package com.smartfnb.pos.payment;

import com.smartfnb.pos.payment.dto.PayRequest;
import com.smartfnb.pos.payment.dto.TransactionResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** REST endpoints for payments (PRD 1.2 / 4.3). */
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

  private final PaymentService paymentService;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public TransactionResponse pay(@Valid @RequestBody PayRequest request) {
    return paymentService.pay(request);
  }
}
