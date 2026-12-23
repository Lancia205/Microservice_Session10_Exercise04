package com.example.pharmacyservice.controller;

import com.example.pharmacyservice.entity.Medicine;
import com.example.pharmacyservice.service.MedicineService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;

@RestController
@RequestMapping("/api/medicines")
@RequiredArgsConstructor
public class MedicineController {

    private final MedicineService medicineService;

    @GetMapping("/{id}")
    public Medicine getMedicineById(@PathVariable Long id) {

        return medicineService.getMedicineById(id);
    }
    @PutMapping("/{id}")
    public Medicine updateMedicine(
            @PathVariable Long id,
            @RequestBody Medicine medicine) {

        medicine.setId(id);

        return medicineService.updateMedicine(medicine);
    }
    @PostMapping("/{id}/import")
    public Medicine importMedicine(
            @PathVariable Long id,
            @RequestParam Integer quantity) {

        return medicineService.importMedicine(id, quantity);
    }
    @PostMapping("/{id}/sell")
    public ResponseEntity<String> sellMedicine(
            @PathVariable Long id,
            @RequestParam Integer quantity) {

        String result = medicineService.sellMedicine(id, quantity);

        return ResponseEntity.ok(result);
    }
    @PostMapping("/{id}/test-concurrent")
    public ResponseEntity<List<String>> testConcurrent(
            @PathVariable Long id) throws InterruptedException {

        CountDownLatch latch = new CountDownLatch(1);

        CompletableFuture<String> employee1 = CompletableFuture.supplyAsync(() -> {
            try {
                latch.await();
                return "Nhân viên 1: " + medicineService.sellMedicine(id, 1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return "Nhân viên 1: Giao dịch bị gián đoạn";
            }
        });

        CompletableFuture<String> employee2 = CompletableFuture.supplyAsync(() -> {
            try {
                latch.await();
                return "Nhân viên 2: " + medicineService.sellMedicine(id, 1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return "Nhân viên 2: Giao dịch bị gián đoạn";
            }
        });

        // Cho cả hai luồng bắt đầu cùng lúc
        latch.countDown();

        CompletableFuture.allOf(employee1, employee2).join();

        return ResponseEntity.ok(
                List.of(employee1.join(), employee2.join())
        );
    }
}