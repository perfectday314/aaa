package com.campus.bike.util;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class MapUtil {

    // 模拟校园地点坐标（可以扩展为数据库存储）
    private static final Map<String, double[]> CAMPUS_LOCATIONS = new HashMap<>();

    static {
        // 初始化校园地点坐标
        CAMPUS_LOCATIONS.put("图书馆", new double[]{39.915, 116.404});
        CAMPUS_LOCATIONS.put("教学楼A座", new double[]{39.916, 116.405});
        CAMPUS_LOCATIONS.put("教学楼B座", new double[]{39.9165, 116.4045});
        CAMPUS_LOCATIONS.put("体育馆", new double[]{39.917, 116.406});
        CAMPUS_LOCATIONS.put("学生食堂", new double[]{39.9155, 116.4055});
        CAMPUS_LOCATIONS.put("学生宿舍1号楼", new double[]{39.914, 116.403});
        CAMPUS_LOCATIONS.put("学生宿舍2号楼", new double[]{39.9145, 116.4035});
        CAMPUS_LOCATIONS.put("行政楼", new double[]{39.915, 116.402});
        CAMPUS_LOCATIONS.put("运动场", new double[]{39.918, 116.407});
        CAMPUS_LOCATIONS.put("校医院", new double[]{39.913, 116.404});
        CAMPUS_LOCATIONS.put("计算机中心", new double[]{39.916, 116.403});
        CAMPUS_LOCATIONS.put("维修中心", new double[]{39.914, 116.401});
    }

    /**
     * 根据地点名称获取坐标
     * @param location 地点名称
     * @return [纬度, 经度]
     */
    public static double[] getCoordinates(String location) {
        if (location == null || location.trim().isEmpty()) {
            return new double[]{39.915, 116.404}; // 默认坐标
        }

        // 检查是否包含已知地点
        for (Map.Entry<String, double[]> entry : CAMPUS_LOCATIONS.entrySet()) {
            if (location.contains(entry.getKey())) {
                return entry.getValue();
            }
        }

        // 默认返回随机校园坐标
        int randomIndex = (int) (Math.random() * CAMPUS_LOCATIONS.size());
        return (double[]) CAMPUS_LOCATIONS.values().toArray()[randomIndex];
    }

    /**
     * 计算两点间距离（简化的校园内距离）
     */
    public static double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
        double R = 6371000; // 地球半径（米）
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat/2) * Math.sin(dLat/2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLng/2) * Math.sin(dLng/2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
        return R * c;
    }

    /**
     * 获取所有校园地点
     */
    public static Map<String, double[]> getAllCampusLocations() {
        return new HashMap<>(CAMPUS_LOCATIONS);
    }

    /**
     * 添加新的校园地点
     */
    public static void addCampusLocation(String name, double latitude, double longitude) {
        CAMPUS_LOCATIONS.put(name, new double[]{latitude, longitude});
    }
}