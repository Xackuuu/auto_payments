package com.auto_payments.model.mapper;

import com.auto_payments.dto.rq.AutoPaymentCreateRequest;
import com.auto_payments.dto.rs.AutoPaymentResponse;
import com.auto_payments.model.AutoPayment;
import org.mapstruct.Mapper;
import org.springframework.data.domain.Page;

@Mapper(componentModel = "spring")
public interface AutoPaymentCreateMapper {

    AutoPaymentResponse toDto(AutoPayment autoPayment);

    AutoPayment toEntity(AutoPaymentCreateRequest request);

    default Page<AutoPaymentResponse> toDtoPage(Page<AutoPayment> page) {
        return page.map(this::toDto);
    }
}
