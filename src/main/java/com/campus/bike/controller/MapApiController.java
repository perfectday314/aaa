package com.campus.bike.controller;

import com.campus.bike.entity.Bicycle;
import com.campus.bike.service.BicycleService;
import com.campus.bike.util.MapUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/map")
public class MapApiController {

    @Autowired
    private BicycleService bicycleService;

    /**
     * 获取所有带有位置的自行车数据
     */
    @GetMapping("/bikes")
    public List<Map<String, Object>> getAllBikesWithLocation() {
        List<Bicycle> bicycles = bicycleService.getAllBicyclesWithLocation();

        return bicycles.stream().map(bike -> {
            Map<String, Object> bikeData = new HashMap<>();
            bikeData.put("id", bike.getId());
            bikeData.put("bikeNumber", bike.getBikeNumber());
            bikeData.put("type", bike.getType());
            bikeData.put("brand", bike.getBrand());
            bikeData.put("color", bike.getColor());
            bikeData.put("status", bike.getStatus().toString());
            bikeData.put("currentLocation", bike.getCurrentLocation());
            bikeData.put("latitude", bike.getLatitude());
            bikeData.put("longitude", bike.getLongitude());
            bikeData.put("hourlyRate", bike.getHourlyRate());
            bikeData.put("dailyRate", bike.getDailyRate());
            bikeData.put("qrCodeUrl", bike.getQrCodeUrl());

            // 状态描述
            bikeData.put("statusText", getStatusText(bike.getStatus()));
            bikeData.put("statusColor", getStatusColor(bike.getStatus()));

            return bikeData;
        }).collect(Collectors.toList());
    }

    /**
     * 获取校园地点数据
     */
    @GetMapping("/locations")
    public Map<String, double[]> getCampusLocations() {
        return MapUtil.getAllCampusLocations();
    }

    /**
     * 获取地图统计信息
     */
    @GetMapping("/statistics")
    public Map<String, Object> getMapStatistics() {
        List<Bicycle> allBikes = bicycleService.getAllBicycles();
        List<Bicycle> withLocation = bicycleService.getAllBicyclesWithLocation();

        long total = allBikes.size();
        long withLoc = withLocation.size();
        long available = allBikes.stream()
                .filter(b -> b.getStatus() == Bicycle.BikeStatus.AVAILABLE)
                .count();
        long rented = allBikes.stream()
                .filter(b -> b.getStatus() == Bicycle.BikeStatus.RENTED)
                .count();
        long maintenance = allBikes.stream()
                .filter(b -> b.getStatus() == Bicycle.BikeStatus.MAINTENANCE)
                .count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalBikes", total);
        stats.put("bikesWithLocation", withLoc);
        stats.put("availableBikes", available);
        stats.put("rentedBikes", rented);
        stats.put("maintenanceBikes", maintenance);
        stats.put("coverageRate", total > 0 ? (withLoc * 100.0 / total) : 0);

        return stats;
    }

    /**
     * 搜索附近的自行车
     */
    @GetMapping("/nearby")
    public List<Map<String, Object>> getNearbyBikes(
            @RequestParam double latitude,
            @RequestParam double longitude,
            @RequestParam(defaultValue = "500") double radius) {

        List<Bicycle> bikes = bicycleService.getAllBicyclesWithLocation();

        return bikes.stream()
                .filter(bike -> {
                    if (bike.getLatitude() == null || bike.getLongitude() == null) {
                        return false;
                    }
                    double distance = MapUtil.calculateDistance(
                            latitude, longitude,
                            bike.getLatitude(), bike.getLongitude()
                    );
                    return distance <= radius;
                })
                .sorted((b1, b2) -> {
                    double d1 = MapUtil.calculateDistance(
                            latitude, longitude,
                            b1.getLatitude(), b1.getLongitude()
                    );
                    double d2 = MapUtil.calculateDistance(
                            latitude, longitude,
                            b2.getLatitude(), b2.getLongitude()
                    );
                    return Double.compare(d1, d2);
                })
                .map(bike -> {
                    Map<String, Object> bikeData = new HashMap<>();
                    bikeData.put("id", bike.getId());
                    bikeData.put("bikeNumber", bike.getBikeNumber());
                    bikeData.put("type", bike.getType());
                    bikeData.put("status", bike.getStatus().toString());
                    bikeData.put("statusText", getStatusText(bike.getStatus()));
                    bikeData.put("latitude", bike.getLatitude());
                    bikeData.put("longitude", bike.getLongitude());
                    bikeData.put("currentLocation", bike.getCurrentLocation());

                    // 计算距离
                    double distance = MapUtil.calculateDistance(
                            latitude, longitude,
                            bike.getLatitude(), bike.getLongitude()
                    );
                    bikeData.put("distance", Math.round(distance));

                    return bikeData;
                })
                .collect(Collectors.toList());
    }

    private String getStatusText(Bicycle.BikeStatus status) {
        switch(status) {
            case AVAILABLE: return "可用";
            case RENTED: return "已租出";
            case MAINTENANCE: return "维修中";
            case RESERVED: return "已预约";
            default: return "未知";
        }
    }

    private String getStatusColor(Bicycle.BikeStatus status) {
        switch(status) {
            case AVAILABLE: return "#28a745"; // 绿色
            case RENTED: return "#dc3545";    // 红色
            case MAINTENANCE: return "#6c757d"; // 灰色
            case RESERVED: return "#ffc107";  // 黄色
            default: return "#007bff";        // 蓝色
        }
    }
}