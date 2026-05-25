package com.example.btth2.controller;

import com.example.btth2.entity.Order;
import com.example.btth2.service.PaymentService;
import com.example.btth2.service.PaymentService.PaymentRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/pay")
    public Order pay(@Valid @RequestBody PaymentRequest request) {
        return paymentService.pay(request);
    }
}
