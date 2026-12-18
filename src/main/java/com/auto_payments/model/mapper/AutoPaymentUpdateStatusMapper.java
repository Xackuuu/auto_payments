package com.auto_payments.model.mapper;

import com.auto_payments.dto.rq.AutoPaymentStatusUpdateRequest;
import com.auto_payments.dto.rs.AutoPaymentUpdateStatusResponse;
import com.auto_payments.model.AutoPayment;
import org.mapstruct.Mapper;
import org.springframework.data.domain.Page;

@Mapper(componentModel = "spring")
public interface AutoPaymentUpdateStatusMapper {

    AutoPaymentUpdateStatusResponse toDto(AutoPayment autoPayment);

    default AutoPayment toEntity(AutoPaymentStatusUpdateRequest request, AutoPayment autoPayment) {
        return autoPayment;
    }

    default Page<AutoPaymentUpdateStatusResponse> toDtoPage(Page<AutoPayment> page) {
        return page.map(this::toDto);
    }
}
