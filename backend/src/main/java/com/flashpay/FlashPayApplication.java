package com.flashpay;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FlashPayApplication {

    public static void main(String[] args) {
        SpringApplication.run(FlashPayApplication.class, args);
    }
}
