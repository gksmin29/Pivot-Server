package com.pivot.domain.paymentmethod.service;

import com.pivot.domain.paymentmethod.dto.CreatePaymentMethodRequest;
import com.pivot.domain.paymentmethod.dto.PaymentMethodResponse;
import com.pivot.domain.paymentmethod.entity.PaymentMethod;
import com.pivot.domain.paymentmethod.exception.PaymentMethodErrorCode;
import com.pivot.domain.paymentmethod.repository.PaymentMethodRepository;
import com.pivot.global.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentMethodCommandService {
    private final PaymentMethodRepository repository;
    private final Clock clock;

    @Transactional
    public PaymentMethodResponse createPaymentMethod(Long memberId, CreatePaymentMethodRequest request) {
        if (repository.existsByMemberIdAndName(memberId, request.name())) {
            throw new BusinessException(PaymentMethodErrorCode.PAYMENT_METHOD_ALREADY_EXISTS);
        }
        PaymentMethod method = repository.save(PaymentMethod.create(memberId, request.name(), clock.instant()));
        log.info("[PaymentMethodCommandService]: 결제 수단 등록 성공 memberId={} paymentMethodId={}",
                memberId, method.getId());
        return PaymentMethodResponse.from(method);
    }
}
