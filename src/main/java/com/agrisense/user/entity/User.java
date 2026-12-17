package com.agrisense.user.entity;

import com.agrisense.user.enums.UserStatus;
import java.util.HashSet;
import java.util.Set;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String firstName;
    @Column(nullable = false, length = 100)
    private String lastName;
    @Column(nullable = false)
    private String email;
    @Column(nullable = false, length = 15)
    private String mobileNumber;
    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @org.hibernate.annotations.ColumnDefault("'ACTIVE'")
    @Column(nullable = false, columnDefinition = "varchar(20)")
    private UserStatus status = UserStatus.ACTIVE;

    @OneToMany(mappedBy = "user")
    private Set<UserRole> assignments = new HashSet<>();
    @Column(nullable = false)
    private LocalDateTime createdAt;
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public User(String firstName, String lastName, String email, String mobileNumber, String passwordHash) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.mobileNumber = mobileNumber;
        this.passwordHash = passwordHash;
    }

    @PrePersist
    void onCreate() {
        createdAt = updatedAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}
