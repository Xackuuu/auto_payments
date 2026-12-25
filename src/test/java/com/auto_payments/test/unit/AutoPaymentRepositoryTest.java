package com.auto_payments.test.unit;

import com.auto_payments.dto.rq.AutoPaymentCreateRequest;
import com.auto_payments.model.AutoPayment;
import com.auto_payments.model.AutoPaymentStatus;
import com.auto_payments.model.mapper.AutoPaymentCreateMapper;
import com.auto_payments.model.mapper.AutoPaymentCreateMapperImpl;
import com.auto_payments.repository.AutoPaymentRepository;
import com.auto_payments.test.util.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = "spring.flyway.enabled=false")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({AutoPaymentCreateMapperImpl.class})
public class AutoPaymentRepositoryTest {

    @Autowired
    private AutoPaymentRepository autoPaymentRepository;

    @Autowired
    private AutoPaymentCreateMapper autoPaymentCreateMapper;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void shouldFindByStatus() {
        AutoPaymentCreateRequest request = TestDataFactory.createValidAutoPaymentCreateRequest();

        String name = request.name();


        AutoPayment autoPayment = entityManager.persist(autoPaymentCreateMapper.toEntity(request));

        Optional<AutoPayment> foundAutoPayment = autoPaymentRepository.findById(autoPayment.getId());

        assertThat(foundAutoPayment).isPresent();
        assertThat(foundAutoPayment.get().getName()).isEqualTo(name);

        List<AutoPayment> list = autoPaymentRepository.findByStatus(AutoPaymentStatus.ACTIVE);
        assertThat(list).hasSize(1);
    }

}
