package com.auto_payments.model.mapper;

import com.auto_payments.dto.rq.AutoPaymentUpdateRequest;
import com.auto_payments.dto.rs.AutoPaymentResponse;
import com.auto_payments.model.AutoPayment;
import org.mapstruct.Mapper;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;

@Mapper(componentModel = "spring")
public interface AutoPaymentUpdateMapper {

    AutoPaymentResponse toDto(AutoPayment autoPayment);

    default AutoPayment toEntity(AutoPaymentUpdateRequest request, AutoPayment autoPayment) {
        if (request.name() != null) autoPayment.setName(request.name());
        if (request.description() != null) autoPayment.setDescription(request.description());
        if (request.amount() != null) autoPayment.setAmount(new BigDecimal(String.valueOf(request.amount())));
        if (request.currency() != null) autoPayment.setCurrency(request.currency());
        if (request.period() != null) autoPayment.setPeriod(request.period());
        if (request.customIntervalSeconds() != null) autoPayment.setCustomIntervalSeconds(request.customIntervalSeconds());

        return autoPayment;
    }

    default Page<AutoPaymentResponse> toDtoPage(Page<AutoPayment> page) {
        return page.map(this::toDto);
    }
}
