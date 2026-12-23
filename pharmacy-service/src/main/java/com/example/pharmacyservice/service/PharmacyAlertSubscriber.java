package com.example.pharmacyservice.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class PharmacyAlertSubscriber {

    public void onMessage(String message) {
        log.info("========== REDIS PUB/SUB ==========");
        log.info("Nhận thông báo từ channel pharmacy-alerts:");
        log.info("Message: {}", message);
        log.info("==================================");
    }
}
