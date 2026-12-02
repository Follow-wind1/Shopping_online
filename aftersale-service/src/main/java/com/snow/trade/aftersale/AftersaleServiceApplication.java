package com.snow.trade.aftersale;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.snow.trade.aftersale", "com.snow.trade.common"})
public class AftersaleServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AftersaleServiceApplication.class, args);
    }
}
