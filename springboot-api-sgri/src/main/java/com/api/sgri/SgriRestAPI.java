package com.api.sgri;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SgriRestAPI {
	public static void main(String[] args) {
		SpringApplication.run(SgriRestAPI.class, args);
	}
}
