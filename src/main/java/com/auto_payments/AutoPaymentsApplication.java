package com.auto_payments;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication
@EnableAspectJAutoProxy
public class AutoPaymentsApplication {

	public static void main(String[] args) {
		SpringApplication.run(AutoPaymentsApplication.class, args);
	}

}
