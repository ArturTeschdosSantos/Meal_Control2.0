package com.example.educontrol.clinic;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "clinic_users")
public class UserAccount {
    @Id @Column(length = 80)
    private String username;
    @Column(nullable = false, length = 120)
    private String displayName;
    @Column(nullable = false, length = 255)
    private String passwordHash;

    protected UserAccount() {}
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public String getPasswordHash() { return passwordHash; }
}
