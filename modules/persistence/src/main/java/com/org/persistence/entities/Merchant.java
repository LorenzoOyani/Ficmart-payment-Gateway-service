package com.org.persistence.entities;

import com.org.domain.dto.MerchantRole;
import com.org.domain.enums.MerchantStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
public class Merchant {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MerchantStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MerchantRole role;

    protected Merchant() {
    }

    public static class Builder {
        private UUID id;
        private String name;
        private String email;
        private MerchantStatus status;
        private Instant createdAt;
        private String password;
        private MerchantRole role;

        public Builder setId(UUID id) {
            this.id = id;
            return this;
        }

        public Builder setName(String name) {
            this.name = name;
            return this;
        }

        public Builder setEmail(String email) {
            this.email = email;
            return this;
        }

        public Builder setStatus(MerchantStatus status) {
            this.status = status;
            return this;
        }

        public Builder setCreatedAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder setPassword(String password) {
            this.password = password;
            return this;
        }

        public Builder setRole(MerchantRole role) {
            this.role = role;
            return this;
        }

        public Merchant build() {
            return new Merchant(this);
        }
    }

    protected Merchant(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.email = builder.email;
        this.status = builder.status;
        this.createdAt = builder.createdAt;
        this.password = builder.password;
        this.role = builder.role != null ? builder.role : MerchantRole.MERCHANT;
    }

    public static Merchant create(String name, String email) {
        Merchant merchant = new Merchant.Builder()
                .setName(name)
                .setEmail(email)
                .setStatus(MerchantStatus.ACTIVE)
                .setCreatedAt(Instant.now())
                .build();
        return merchant;
    }

    public static Merchant createWithPassword(String name, String email, String passwordHash) {
        Merchant merchant = new Merchant.Builder()
                .setName(name)
                .setPassword(passwordHash)
                .setEmail(email)
                .setStatus(MerchantStatus.ACTIVE)
                .setCreatedAt(Instant.now())
                .setRole(MerchantRole.MERCHANT)
                .build();
        return merchant;
    }

    // Getters
    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public MerchantStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getPasswordHash() {
        return password;
    }

    public MerchantRole getRole() {
        return role;
    }
}
