package com.campus.bike.dto;

import com.campus.bike.entity.Bicycle;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BicycleDTO {
    private Long id;
    private String bikeNumber;
    private String type;
    private String brand;
    private String color;
    private String status; // 使用字符串，方便前端处理
    private Double latitude;
    private Double longitude;
    private String currentLocation;
    private Double hourlyRate;
    private Double dailyRate;
    private String qrCodeUrl;

    // 静态工厂方法：从实体转换
    public static BicycleDTO fromEntity(Bicycle bike) {
        if (bike == null) return null;

        return new BicycleDTO(
                bike.getId(),
                bike.getBikeNumber(),
                bike.getType(),
                bike.getBrand(),
                bike.getColor(),
                bike.getStatus() != null ? bike.getStatus().name() : "UNKNOWN",
                bike.getLatitude(),
                bike.getLongitude(),
                bike.getCurrentLocation(),
                bike.getHourlyRate(),
                bike.getDailyRate(),
                bike.getQrCodeUrl()
        );
    }
}