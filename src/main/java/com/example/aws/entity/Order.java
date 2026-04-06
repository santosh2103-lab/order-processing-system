package com.example.aws.entity;


import jakarta.persistence.Entity;
import lombok.*;

@Data
@NoArgsConstructor
@Entity
@Table(name = "orders")
public class Order {
    @Id
    private String orderId;
    private String customerEmail;
    private double amount;
    private String status;
    // Getters and Setters
}