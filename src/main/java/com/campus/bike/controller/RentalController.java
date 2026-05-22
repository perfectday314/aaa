package com.campus.bike.controller;

import com.campus.bike.dao.UserRepository;
import com.campus.bike.entity.Bicycle;
import com.campus.bike.entity.RentalRecord;
import com.campus.bike.entity.User;
import com.campus.bike.service.BicycleService;
import com.campus.bike.service.RentalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/rental")
public class RentalController {

    @Autowired
    private RentalService rentalService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BicycleService bicycleService;

    // 整合后的租赁历史查询（包含过滤、排序、统计）
    @GetMapping("/history")
    public String rentalHistory(HttpSession session, Model model,
                                @RequestParam(required = false) String startDate,
                                @RequestParam(required = false) String endDate,
                                @RequestParam(required = false) String status,
                                @RequestParam(required = false, defaultValue = "desc") String sort) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        // 获取所有记录
        List<RentalRecord> allRecords = rentalService.getUserRentalHistory(user.getId());
        List<RentalRecord> filteredRecords = new ArrayList<>(allRecords);

        // 日期过滤
        if (startDate != null && !startDate.isEmpty()) {
            LocalDateTime start = LocalDateTime.parse(startDate + "T00:00:00");
            filteredRecords = filteredRecords.stream()
                    .filter(r -> r.getStartTime() != null && !r.getStartTime().isBefore(start))
                    .collect(Collectors.toList());
        }

        if (endDate != null && !endDate.isEmpty()) {
            LocalDateTime end = LocalDateTime.parse(endDate + "T23:59:59");
            filteredRecords = filteredRecords.stream()
                    .filter(r -> r.getStartTime() != null && !r.getStartTime().isAfter(end))
                    .collect(Collectors.toList());
        }

        // 状态过滤
        if (status != null && !status.isEmpty() && !"all".equals(status)) {
            filteredRecords = filteredRecords.stream()
                    .filter(r -> r.getStatus().toString().equals(status))
                    .collect(Collectors.toList());
        }

        // 排序
        if ("asc".equals(sort)) {
            filteredRecords.sort(Comparator.comparing(RentalRecord::getStartTime));
        } else {
            filteredRecords.sort(Comparator.comparing(RentalRecord::getStartTime).reversed());
        }

        model.addAttribute("records", filteredRecords);
        model.addAttribute("allRecords", allRecords);

        // 统计信息
        long totalCount = allRecords.size();
        long completedCount = allRecords.stream()
                .filter(r -> r.getStatus() == RentalRecord.RentalStatus.COMPLETED)
                .count();
        double totalExpense = allRecords.stream()
                .filter(r -> r.getFee() != null)
                .mapToDouble(RentalRecord::getFee)
                .sum();
        double avgExpense = completedCount > 0 ? totalExpense / completedCount : 0;

        model.addAttribute("totalCount", totalCount);
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("totalExpense", String.format("%.2f", totalExpense));
        model.addAttribute("avgExpense", String.format("%.2f", avgExpense));

        // 获取当前租赁并计算时长
        Optional<RentalRecord> activeRental = rentalService.getActiveRental(user.getId());
        if (activeRental.isPresent()) {
            model.addAttribute("activeRental", activeRental.get());
            // 计算当前租赁时长
            Duration duration = Duration.between(activeRental.get().getStartTime(), LocalDateTime.now());
            long minutes = duration.toMinutes();
            model.addAttribute("currentDuration", minutes);
        }

        // 传递过滤参数回页面
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("status", status);
        model.addAttribute("sort", sort);

        return "rental/history";
    }

    // 统计数据接口（返回JSON）
    @GetMapping("/statistics")
    @ResponseBody
    public Map<String, Object> getStatistics(HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        User user = (User) session.getAttribute("user");
        if (user == null) {
            result.put("error", "用户未登录");
            return result;
        }

        List<RentalRecord> records = rentalService.getUserRentalHistory(user.getId());

        // 月度统计
        Map<String, Long> monthlyCount = new LinkedHashMap<>();
        Map<String, Double> monthlyExpense = new LinkedHashMap<>();

        LocalDate now = LocalDate.now();
        for (int i = 5; i >= 0; i--) {
            LocalDate month = now.minusMonths(i);
            String monthKey = month.getYear() + "-" + String.format("%02d", month.getMonthValue());

            long count = records.stream()
                    .filter(r -> r.getStartTime() != null &&
                            r.getStartTime().getYear() == month.getYear() &&
                            r.getStartTime().getMonthValue() == month.getMonthValue())
                    .count();

            double expense = records.stream()
                    .filter(r -> r.getStartTime() != null &&
                            r.getStartTime().getYear() == month.getYear() &&
                            r.getStartTime().getMonthValue() == month.getMonthValue() &&
                            r.getFee() != null)
                    .mapToDouble(RentalRecord::getFee)
                    .sum();

            monthlyCount.put(monthKey, count);
            monthlyExpense.put(monthKey, expense);
        }

        // 车辆类型统计
        Map<String, Long> bikeTypeCount = records.stream()
                .filter(r -> r.getBicycle() != null && r.getBicycle().getType() != null)
                .collect(Collectors.groupingBy(
                        r -> r.getBicycle().getType(),
                        Collectors.counting()
                ));

        result.put("monthlyCount", monthlyCount);
        result.put("monthlyExpense", monthlyExpense);
        result.put("bikeTypeCount", bikeTypeCount);
        result.put("totalRecords", records.size());

        return result;
    }

    // 支付租赁费用
    @PostMapping("/pay/{id}")
    public String payRental(@PathVariable Long id, HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            rentalService.processPayment(id);

            // 更新session中的用户信息
            User updatedUser = userRepository.findById(user.getId())
                    .orElseThrow(() -> new RuntimeException("用户不存在"));
            session.setAttribute("user", updatedUser);

            model.addAttribute("success", "支付成功");
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
        }

        return "redirect:/rental/history";
    }

    // 还车操作
    @PostMapping("/return")
    public String returnBicycle(@RequestParam Long rentalId,
                                @RequestParam Double latitude,
                                @RequestParam Double longitude,
                                @RequestParam String location,
                                HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            rentalService.returnBicycle(rentalId, latitude, longitude, location);
            model.addAttribute("success", "还车成功");
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
        }

        return "redirect:/rental/history";
    }

    // 扫码租车页面
    @GetMapping("/scan")
    public String scanQRCode(Model model, HttpSession session) {
        if (session.getAttribute("user") == null) {
            return "redirect:/user/login";
        }
        return "rental/scan";
    }

    // 处理扫码租车逻辑
    @PostMapping("/scan/rent")
    public String scanAndRent(@RequestParam String qrData,
                              @RequestParam String location,
                              HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        // 修复点1：将 bikeNumber 声明在 try 块外部，并初始化
        String bikeNumber = null;

        try {
            System.out.println("扫码数据: " + qrData);
            System.out.println("位置: " + location);

            // 解析二维码数据
            if (qrData.startsWith("BIKE:")) {
                // 格式: BIKE:车号:类型
                String[] parts = qrData.split(":");
                if (parts.length >= 2) {
                    bikeNumber = parts[1];
                }
            } else {
                // 如果没有BIKE:前缀，直接使用整个字符串作为车号
                bikeNumber = qrData;
            }

            if (bikeNumber == null || bikeNumber.trim().isEmpty()) {
                model.addAttribute("error", "无效的二维码数据");
                return "rental/scan";
            }

            // 查找车辆
            Optional<Bicycle> bicycleOpt = bicycleService.getBicycleByNumber(bikeNumber);
            if (!bicycleOpt.isPresent()) {
                model.addAttribute("error", "车辆不存在: " + bikeNumber);
                model.addAttribute("bikeNumber", bikeNumber);
                model.addAttribute("location", location);
                return "rental/scan_result";
            }

            Bicycle bicycle = bicycleOpt.get();

            // 检查车辆状态
            if (bicycle.getStatus() != Bicycle.BikeStatus.AVAILABLE) {
                String status = "未知";
                switch(bicycle.getStatus()) {
                    case RENTED: status = "已租出"; break;
                    case MAINTENANCE: status = "维修中"; break;
                    case RESERVED: status = "已预约"; break;
                }
                model.addAttribute("error", "车辆当前" + status);
                model.addAttribute("bikeNumber", bikeNumber);
                model.addAttribute("location", location);
                return "rental/scan_result";
            }

            // 执行租车操作
            RentalRecord record = rentalService.rentBicycle(user.getId(), bicycle.getId(), location);
            model.addAttribute("success", "租车成功！车辆: " + bikeNumber);
            model.addAttribute("bikeNumber", bikeNumber);
            model.addAttribute("location", location);
            model.addAttribute("rentalRecord", record);

            // 重定向到租赁记录页面
            return "redirect:/rental/history";

        } catch (RuntimeException e) {
            // 修复点2：此时 bikeNumber 已在外部初始化，可安全引用
            model.addAttribute("error", "租车失败: " + e.getMessage());
            model.addAttribute("bikeNumber", bikeNumber);
            model.addAttribute("location", location);
            return "rental/scan_result";
        } catch (Exception e) {
            // 修复点3：通用异常块也能安全引用 bikeNumber
            model.addAttribute("error", "扫码处理失败: " + e.getMessage());
            model.addAttribute("bikeNumber", bikeNumber);
            model.addAttribute("location", location);
            return "rental/scan";
        }
    }
}