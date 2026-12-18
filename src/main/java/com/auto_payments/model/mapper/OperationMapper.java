package com.auto_payments.model.mapper;

import com.auto_payments.dto.rs.OperationResponse;
import com.auto_payments.model.Operation;
import org.mapstruct.Mapper;
import org.springframework.data.domain.Page;

@Mapper(componentModel = "spring")
public interface OperationMapper {


    OperationResponse toDto(Operation operation);

    default Page<OperationResponse> toDtoPage(Page<Operation> page) {
        return page.map(this::toDto);
    }
}
