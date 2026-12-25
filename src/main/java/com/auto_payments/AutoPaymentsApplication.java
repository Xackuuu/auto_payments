package com.auto_payments;

import com.auto_payments.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication
@EnableAspectJAutoProxy
@EnableConfigurationProperties(AppProperties.class)
public class AutoPaymentsApplication {

	public static void main(String[] args) {
		SpringApplication.run(AutoPaymentsApplication.class, args);
	}

}
