package com.demo.inventory.service;

import com.demo.inventory.entity.Inventory;
import com.demo.inventory.entity.InventoryReservation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
interface InventoryRepository extends JpaRepository<Inventory, String> {}

@Repository
interface ReservationRepository extends JpaRepository<InventoryReservation, String> {
    List<InventoryReservation> findByOrderId(String orderId);
}

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ReservationRepository reservationRepository;

    @Transactional
    public ReserveResult reserve(String orderId, List<ItemRequest> items) {
        for (ItemRequest item : items) {
            var inventoryOpt = inventoryRepository.findById(item.productId());

            if (inventoryOpt.isEmpty()) {
                return new ReserveResult(false, "Ürün bulunamadı: " + item.productId());
            }

            Inventory inventory = inventoryOpt.get();

            if (inventory.getAvailableQuantity() < item.quantity()) {
                return new ReserveResult(false, "Yetersiz stok: " + item.productId());
            }

            inventory.setReservedQuantity(
                    inventory.getReservedQuantity() + item.quantity()
            );
            inventoryRepository.save(inventory);

            InventoryReservation reservation = new InventoryReservation();
            reservation.setOrderId(orderId);
            reservation.setProductId(item.productId());
            reservation.setQuantity(item.quantity());
            reservationRepository.save(reservation);

            log.info("[INVENTORY] Rezerve edildi - productId={}, qty={}",
                    item.productId(), item.quantity());
        }
        return new ReserveResult(true, "Stok rezerve edildi");
    }

    @Transactional
    public void release(String orderId) {
        log.warn("[COMPENSATE] Stok geri bırakılıyor - orderId={}", orderId);
        reservationRepository.findByOrderId(orderId).forEach(r -> {
            if (r.getStatus() == InventoryReservation.ReservationStatus.RESERVED) {
                inventoryRepository.findById(r.getProductId()).ifPresent(inv -> {
                    inv.setReservedQuantity(
                            Math.max(0, inv.getReservedQuantity() - r.getQuantity())
                    );
                    inventoryRepository.save(inv);
                });
                r.setStatus(InventoryReservation.ReservationStatus.RELEASED);
                reservationRepository.save(r);
            }
        });
    }

    public record ItemRequest(String productId, Integer quantity) {}
    public record ReserveResult(boolean success, String message) {}
}