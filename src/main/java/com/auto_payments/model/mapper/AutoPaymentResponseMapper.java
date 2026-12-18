package com.auto_payments.model.mapper;

import com.auto_payments.dto.rs.AutoPaymentResponse;
import com.auto_payments.model.AutoPayment;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AutoPaymentResponseMapper {


    AutoPaymentResponse toDto(AutoPayment autoPayment);
}
