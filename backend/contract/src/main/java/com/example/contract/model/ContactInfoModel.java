package com.example.contract.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "contact_info")
public class ContactInfoModel {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "contact_info_id")
    private UUID contactInfoId;
    @Column(name = "contact_info_email", nullable = false, length = 255, unique = true)
    private String contactInfoEmail;
    @Column(name = "contact_info_phone", nullable = false, length = 20, unique = true)
    private String contactInfoPhone;
    @Column(name = "contact_info_address", nullable = false, length = 255)
    private String contactInfoAddress;
    @Column(name = "contact_social_link", length = 255)
    private String contactSocialLink;
    @Column(name = "contact_info_created_at", insertable = false, updatable = false)
    private LocalDateTime contactInfoCreatedAt;
    @Column(name = "contact_info_updated_at", insertable = false, updatable = false)
    private LocalDateTime contactInfoUpdatedAt;

    protected ContactInfoModel() {
    }

    public ContactInfoModel(String email, String phone, String address, String social) {
        contactInfoEmail = required(email, 255);
        contactInfoPhone = required(phone, 20);
        contactInfoAddress = required(address, 255);
        contactSocialLink = optional(social);
    }

    private static String required(String s, int n) {
        if (s == null || s.trim().isEmpty() || s.trim().length() > n) {
            throw new IllegalArgumentException("Contact field is required and must be at most " + n + " characters");
        
        }return s.trim();
    }

    private static String optional(String s) {
        if (s == null || s.trim().isEmpty()) {
            return null;
        
        }if (s.trim().length() > 255) {
            throw new IllegalArgumentException("Social link cannot exceed 255 characters");
        
        }return s.trim();
    }

    public UUID getContactInfoId() {
        return contactInfoId;
    }

    public String getContactInfoEmail() {
        return contactInfoEmail;
    }

    public String getContactInfoPhone() {
        return contactInfoPhone;
    }

    public String getContactInfoAddress() {
        return contactInfoAddress;
    }

    public String getContactSocialLink() {
        return contactSocialLink;
    }

    public LocalDateTime getContactInfoCreatedAt() {
        return contactInfoCreatedAt;
    }

    public LocalDateTime getContactInfoUpdatedAt() {
        return contactInfoUpdatedAt;
    }

    public void update(String email, String phone, String address, String social) {
        contactInfoEmail = required(email, 255);
        contactInfoPhone = required(phone, 20);
        contactInfoAddress = required(address, 255);
        contactSocialLink = optional(social);
    }
}
