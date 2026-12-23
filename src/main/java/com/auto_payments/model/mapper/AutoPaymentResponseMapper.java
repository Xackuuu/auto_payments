package com.auto_payments.model.mapper;

import com.auto_payments.dto.rs.AutoPaymentResponse;
import com.auto_payments.model.AutoPayment;
import org.mapstruct.Mapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Mapper(componentModel = "spring")
public interface AutoPaymentResponseMapper {


    AutoPaymentResponse toDto(AutoPayment autoPayment);

    default Page<AutoPaymentResponse> toDtoPage(Page<AutoPayment> page) {
        return page.map(this::toDto);
    }
}
