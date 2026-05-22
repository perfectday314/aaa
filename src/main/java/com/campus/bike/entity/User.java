package com.campus.bike.entity;

import lombok.Data;
import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.Date;

@Entity
@Table(name = "user")
@Data
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String studentId;  // 学号

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    private String phone;
    private String email;

    @Column(columnDefinition = "decimal(10,2) default 0.00")
    private Double balance = 0.0;  // 余额

    @Column(columnDefinition = "int default 100")
    private Integer creditScore = 100;  // 信用分

    @Column(name = "create_time")
    private LocalDateTime createTime;

    @Column(name = "update_time")
    private LocalDateTime updateTime;

    @PrePersist
    protected void onCreate() {
        createTime = LocalDateTime.now();
        updateTime = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updateTime = LocalDateTime.now();
    }
}