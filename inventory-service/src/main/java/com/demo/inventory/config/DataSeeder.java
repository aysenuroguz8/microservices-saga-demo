package com.demo.inventory.config;

import com.demo.inventory.entity.Inventory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
interface InventoryRepo extends JpaRepository<Inventory, String> {}

@Slf4j
@Configuration
@RequiredArgsConstructor
public class DataSeeder {

    private final InventoryRepo inventoryRepo;

    @Bean
    CommandLineRunner seedData() {
        return args -> {
            if (inventoryRepo.count() == 0) {
                inventoryRepo.save(build("prod-1", "Laptop",        50,  0));
                inventoryRepo.save(build("prod-2", "Telefon",      100,  0));
                inventoryRepo.save(build("prod-3", "Kulaklık",     200,  0));
                inventoryRepo.save(build("prod-out", "Tükenen Ürün", 0,  0));
                log.info("[SEED] Stok verisi yüklendi");
            }
        };
    }

    private Inventory build(String id, String name, int qty, int reserved) {
        Inventory inv = new Inventory();
        inv.setProductId(id);
        inv.setProductName(name);
        inv.setQuantity(qty);
        inv.setReservedQuantity(reserved);
        return inv;
    }
}