package com.orderme.payment;

import com.orderme.model.PaymentGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Factory for creating payment gateway adapters
 * Uses Spring DI to automatically register all adapters
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentGatewayFactory {

    private final Map<PaymentGateway, PaymentGatewayAdapter> adapters;

    public PaymentGatewayFactory(List<PaymentGatewayAdapter> adapterList) {
        this.adapters = adapterList.stream()
                .collect(Collectors.toMap(
                        PaymentGatewayAdapter::getGatewayType,
                        Function.identity()));
        log.info("Registered {} payment gateway adapters", adapters.size());
    }

    public PaymentGatewayAdapter getAdapter(PaymentGateway gateway) {
        PaymentGatewayAdapter adapter = adapters.get(gateway);
        if (adapter == null) {
            throw new IllegalArgumentException("No adapter found for gateway: " + gateway);
        }
        return adapter;
    }
}
