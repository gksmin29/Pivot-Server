package com.pivot.domain.paymentmethod.service;

import com.pivot.domain.paymentmethod.dto.PaymentMethodResponse;
import com.pivot.domain.paymentmethod.repository.PaymentMethodRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentMethodQueryService {
    private final PaymentMethodRepository repository;

    public List<PaymentMethodResponse> getPaymentMethods(Long memberId) {
        return repository.findByMemberIdOrderByIdAsc(memberId).stream()
                .map(PaymentMethodResponse::from)
                .toList();
    }
}
