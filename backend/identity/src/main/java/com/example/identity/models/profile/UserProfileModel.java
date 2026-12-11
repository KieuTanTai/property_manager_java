package com.example.identity.models.profile;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name = "user_profile")
public class UserProfileModel {

    @Id
    @Column(name = "user_profile_id", length = 12)
    private String identityCode;
    @Column(name = "user_profile_account_id", nullable = false, unique = true, length = 36)
    private java.util.UUID accountId;
    @Column(name = "user_profile_first_name", length = 30)
    private String firstName;
    @Column(name = "user_profile_last_name", length = 30)
    private String lastName;
    @Column(name = "user_profile_date_of_birth")
    private LocalDate dateOfBirth;
    @Column(name = "user_profile_gender", length = 20)
    private String gender = "Unspecified";
    @Column(name = "user_profile_phone_number", length = 10)
    private String phoneNumber;
    @Column(name = "user_profile_address", nullable = false, length = 255)
    private String address;
    @Column(name = "user_profile_avatar_url", columnDefinition = "longtext")
    private String avatarUrl;
    @Column(name = "user_profile_created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;
    @Column(name = "user_profile_updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    protected UserProfileModel() {
    }

    public UserProfileModel(String identityCode, java.util.UUID accountId) {
        this.identityCode = identityCode;
        this.accountId = accountId;
        // The database requires an address, while profile creation initially collects only
        // the identity code. Keep the profile insert valid until the user fills it in.
        this.address = "";
    }

    public void update(ProfileUpdate request) {
        firstName = request.firstName();
        lastName = request.lastName();
        dateOfBirth = request.dateOfBirth();
        gender = request.userGender() == null ? "Unspecified" : request.userGender();
        phoneNumber = request.phoneNumber();
        address = request.address() == null ? "" : request.address();
        avatarUrl = request.avatarUrl();
    }

    public String getIdentityCode() {
        return identityCode;
    }

    public java.util.UUID getAccountId() {
        return accountId;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getGender() {
        return gender;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getAddress() {
        return address;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public record ProfileUpdate(String firstName, String lastName, LocalDate dateOfBirth, String userGender, String phoneNumber, String address, String avatarUrl) {}
}
