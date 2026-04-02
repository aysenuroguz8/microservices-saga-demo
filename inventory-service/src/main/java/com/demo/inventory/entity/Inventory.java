package com.demo.inventory.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "inventory")
@Data
public class Inventory {

    @Id
    private String productId;

    private String productName;
    private Integer quantity;
    private Integer reservedQuantity;

    public int getAvailableQuantity() {
        return quantity - reservedQuantity;
    }
}