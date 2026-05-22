package com.campus.bike.entity;

import lombok.Data;
import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bicycle")
@Data
public class Bicycle {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String bikeNumber;  // 车辆编号

    private String type = "standard";  // 车型：standard, electric, mountain
    private String brand;  // 品牌
    private String color;  // 颜色

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BikeStatus status = BikeStatus.AVAILABLE;  // 状态

    @Column(name = "current_location")
    private String currentLocation;  // 当前位置描述

    private Double latitude = 39.915;  // 默认纬度
    private Double longitude = 116.404; // 默认经度

    @Column(name = "qr_code_url")
    private String qrCodeUrl;  // 二维码URL

    @Column(name = "hourly_rate", columnDefinition = "decimal(5,2) default 2.00")
    private Double hourlyRate = 2.0;  // 每小时租金

    @Column(name = "daily_rate", columnDefinition = "decimal(5,2) default 15.00")
    private Double dailyRate = 15.0;  // 每天租金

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

    public enum BikeStatus {
        AVAILABLE("可用"),
        RENTED("已租出"),
        MAINTENANCE("维修中"),
        RESERVED("已预约");

        private final String description;

        BikeStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}