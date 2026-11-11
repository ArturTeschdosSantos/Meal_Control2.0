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
    @Column(nullable = false, unique = true, length = 180)
    private String email;
    @Column(nullable = false, length = 24)
    private String role;
    @Column(length = 1000)
    private String classrooms;
    @Column(nullable = false)
    private boolean active = true;
    @Column(nullable = false, length = 255)
    private String passwordHash;

    protected UserAccount() {}
    public static UserAccount create(String username,String name,String email,String role,String classrooms,String passwordHash){
        UserAccount account=new UserAccount(); account.username=username; account.displayName=name; account.email=email;
        account.role=role; account.classrooms=classrooms; account.passwordHash=passwordHash; account.active=true; return account;
    }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
    public String getClassrooms() { return classrooms; }
    public boolean isActive() { return active; }
    public String getPasswordHash() { return passwordHash; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public void setEmail(String email) { this.email = email; }
    public void setRole(String role) { this.role = role; }
    public void setClassrooms(String classrooms) { this.classrooms = classrooms; }
    public void setActive(boolean active) { this.active = active; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
}
