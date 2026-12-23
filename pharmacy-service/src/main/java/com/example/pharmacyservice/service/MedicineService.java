package com.example.pharmacyservice.service;

import com.example.pharmacyservice.entity.Medicine;
import com.example.pharmacyservice.repository.MedicineRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class MedicineService {

    private final RedissonClient redissonClient;
    private final MedicineRepository medicineRepository;
    private final PharmacyAlertPublisher alertPublisher;

    @Cacheable(value = "medicines", key = "#id")
    public Medicine getMedicineById(Long id) {
        log.info("CACHE MISS - Truy vấn PostgreSQL với ID: {}", id);

        return medicineRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Không tìm thấy thuốc ID: " + id));
    }

    @CacheEvict(value = "medicines", key = "#medicine.id")
    public Medicine updateMedicine(Medicine medicine) {
        log.info("Cập nhật thuốc ID: {}", medicine.getId());

        Medicine existing = medicineRepository.findById(medicine.getId())
                .orElseThrow(() ->
                        new RuntimeException("Không tìm thấy thuốc ID: " + medicine.getId()));

        existing.setName(medicine.getName());
        existing.setDescription(medicine.getDescription());
        existing.setPrice(medicine.getPrice());
        existing.setQuantity(medicine.getQuantity());
        existing.setCategory(medicine.getCategory());

        return medicineRepository.save(existing);
    }

    @Transactional
    @CacheEvict(value = "medicines", key = "#id")
    public Medicine importMedicine(Long id, Integer importQuantity) {

        Medicine medicine = medicineRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Không tìm thấy thuốc ID: " + id));

        medicine.setQuantity(medicine.getQuantity() + importQuantity);

        Medicine savedMedicine = medicineRepository.save(medicine);

        // Gửi thông báo sau khi nhập hàng thành công
        alertPublisher.publishImportAlert(
                importQuantity,
                medicine.getName()
        );

        return savedMedicine;
    }
    @CacheEvict(value = "medicines", key = "#id")
    public String sellMedicine(Long id, Integer sellQuantity) {

        String lockKey = "lock:medicine:" + id;

        RLock lock = redissonClient.getLock(lockKey);

        boolean isLocked = false;

        try {
            // Chờ tối đa 3 giây để lấy Lock, giữ Lock tối đa 5 giây
            isLocked = lock.tryLock(3, 5, TimeUnit.SECONDS);

            if (!isLocked) {
                return "Không thể thực hiện giao dịch, vui lòng thử lại!";
            }

            // Lấy dữ liệu mới nhất từ Database
            Medicine medicine = medicineRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy thuốc!"));

            // Kiểm tra số lượng bán hợp lệ
            if (sellQuantity == null || sellQuantity <= 0) {
                return "Số lượng bán không hợp lệ!";
            }

            // Kiểm tra tồn kho
            if (medicine.getQuantity() < sellQuantity) {
                return "Hết hàng! Số lượng tồn kho không đủ.";
            }

            // Trừ số lượng và lưu Database
            medicine.setQuantity(medicine.getQuantity() - sellQuantity);
            medicineRepository.save(medicine);

            return "Thanh toán thành công! Số lượng còn lại: "
                    + medicine.getQuantity();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "Giao dịch bị gián đoạn!";

        } finally {
            if (isLocked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}
