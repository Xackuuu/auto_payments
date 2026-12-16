package com.auto_payments.model.mapper;

import com.auto_payments.dto.AutoPaymentResponse;
import com.auto_payments.dto.StatusUpdateRequest;
import com.auto_payments.model.AutoPayment;
import org.mapstruct.Mapper;
import org.springframework.data.domain.Page;

@Mapper(componentModel = "spring")
public interface AutoPaymentUpdateStatusMapper {

    AutoPaymentResponse toDto(AutoPayment autoPayment);

    AutoPayment toEntity(StatusUpdateRequest request, AutoPayment autoPayment);

    default Page<AutoPaymentResponse> toDtoPage(Page<AutoPayment> page) {
        return page.map(this::toDto);
    }
}
