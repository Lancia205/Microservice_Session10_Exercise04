package com.example.pharmacyservice.service;

import com.example.pharmacyservice.dto.PharmacyAlert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.RedisTemplate;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
@Slf4j
public class PharmacyAlertPublisher {

    private final RedisTemplate<String, Object> redisTemplate;
    private final JsonMapper jsonMapper;

    public void publishImportAlert(int quantity, String medicineName) {

        PharmacyAlert alert = new PharmacyAlert(
                "IMPORT",
                "Đã nhập " + quantity + " hộp " + medicineName
        );

        String jsonMessage = jsonMapper.writeValueAsString(alert);

        redisTemplate.convertAndSend(
                "pharmacy-alerts",
                jsonMessage
        );

        log.info("Đã gửi thông báo Redis Pub/Sub: {}", jsonMessage);
    }
}
