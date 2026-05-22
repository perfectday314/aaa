package com.campus.bike.controller;

import com.campus.bike.dao.UserRepository;
import com.campus.bike.dto.BicycleDTO;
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
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/bike")
public class BicycleController {

    @Autowired
    private BicycleService bicycleService;

    @Autowired
    private RentalService rentalService;

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/list")
    public String listAllBicycles(Model model, HttpSession session) {
        if (session.getAttribute("user") == null) {
            return "redirect:/user/login";
        }

        // 获取所有车辆数据（不分状态）
        List<Bicycle> bicycles = bicycleService.getAllBicycles();
        List<BicycleDTO> bikeDTOs = bicycles.stream()
                .map(BicycleDTO::fromEntity)
                .collect(Collectors.toList());

        model.addAttribute("bicycles", bikeDTOs);
        model.addAttribute("totalBikes", bicycles.size());

        return "bicycle/list";
    }

    @GetMapping("/available")
    public String showAvailableBicycles(Model model, HttpSession session) {
        if (session.getAttribute("user") == null) {
            return "redirect:/user/login";
        }

        // 获取所有车辆数据
        List<Bicycle> bicycles = bicycleService.getAllBicyclesWithLocation();

        // 转换为DTO
        List<BicycleDTO> bikeDTOs = bicycles.stream()
                .map(BicycleDTO::fromEntity)
                .collect(Collectors.toList());

        // 统计数量
        long availableCount = 0;
        long rentedCount = 0;
        long maintenanceCount = 0;

        for (Bicycle bike : bicycles) {
            if (bike.getStatus() == null) continue;
            switch (bike.getStatus()) {
                case AVAILABLE:
                    availableCount++;
                    break;
                case RENTED:
                    rentedCount++;
                    break;
                case MAINTENANCE:
                    maintenanceCount++;
                    break;
            }
        }

        // 传递数据给模板
        model.addAttribute("bicycles", bikeDTOs);
        model.addAttribute("availableBikes", availableCount);
        model.addAttribute("rentedBikes", rentedCount);
        model.addAttribute("maintenanceBikes", maintenanceCount);
        model.addAttribute("totalBikes", bicycles.size());

        return "bicycle/available";
    }

    @GetMapping("/map")
    public String showMap(Model model, HttpSession session) {
        if (session.getAttribute("user") == null) {
            return "redirect:/user/login";
        }

        // 获取所有车辆数据并转换为DTO
        List<Bicycle> bicycles = bicycleService.getAllBicyclesWithLocation();
        List<BicycleDTO> bikeDTOs = bicycles.stream()
                .map(BicycleDTO::fromEntity)
                .collect(Collectors.toList());

        // 统计信息
        long total = bicycles.size();
        long available = bicycles.stream()
                .filter(b -> b.getStatus() == Bicycle.BikeStatus.AVAILABLE)
                .count();
        long rented = bicycles.stream()
                .filter(b -> b.getStatus() == Bicycle.BikeStatus.RENTED)
                .count();

        model.addAttribute("bicycles", bikeDTOs);
        model.addAttribute("totalBikes", total);
        model.addAttribute("availableBikes", available);
        model.addAttribute("rentedBikes", rented);

        return "bicycle/map";
    }

    @GetMapping("/rent/{id}")
    public String rentBicycle(@PathVariable Long id, HttpSession session, Model model) {
        if (session.getAttribute("user") == null) {
            return "redirect:/user/login";
        }

        Bicycle bicycle = bicycleService.getBicycleById(id)
                .orElseThrow(() -> new RuntimeException("车辆不存在"));

        // 转换为DTO
        BicycleDTO bicycleDTO = BicycleDTO.fromEntity(bicycle);
        model.addAttribute("bicycle", bicycleDTO);

        return "bicycle/rent";
    }

    @PostMapping("/rent")
    public String   rentBicycle(@RequestParam Long bikeId,
                              @RequestParam String location,
                              HttpSession session, Model model) {
        com.campus.bike.entity.User user =
                (com.campus.bike.entity.User) session.getAttribute("user");

        try {
            rentalService.rentBicycle(user.getId(), bikeId, location);
            model.addAttribute("success", "租车成功");
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
        }

        return "redirect:/bike/list";
    }

    @GetMapping("/return/{id}")
    public String returnBicyclePage(@PathVariable Long id,
                                    Model model,
                                    HttpSession session) {
        if (session.getAttribute("user") == null) {
            return "redirect:/user/login";
        }

        try {
            // 获取车辆信息
            Bicycle bicycle = bicycleService.getBicycleById(id)
                    .orElseThrow(() -> new RuntimeException("车辆不存在"));

            // 转换为DTO
            BicycleDTO bicycleDTO = BicycleDTO.fromEntity(bicycle);
            model.addAttribute("bicycle", bicycleDTO);

            // 获取当前用户
            User user = (User) session.getAttribute("user");

            // 检查用户是否有该车的活跃租赁
            Optional<RentalRecord> activeRental = rentalService.getActiveRental(user.getId());
            if (activeRental.isPresent()) {
                RentalRecord rental = activeRental.get();

                // 检查是否为同一辆车
                if (rental.getBicycle().getId().equals(id)) {
                    model.addAttribute("hasActiveRental", true);
                    model.addAttribute("rentalId", rental.getId());

                    // 计算当前租赁时长
                    if (rental.getStartTime() != null) {
                        Duration duration = Duration.between(rental.getStartTime(), LocalDateTime.now());
                        long minutes = duration.toMinutes();
                        model.addAttribute("currentDuration", minutes);

                        // 预估费用
                        double estimatedFee = calculateFee(minutes, bicycle.getHourlyRate());
                        model.addAttribute("estimatedFee", String.format("%.2f", estimatedFee));
                    }
                } else {
                    model.addAttribute("hasActiveRental", false);
                    model.addAttribute("error", "您租赁的不是这辆车");
                }
            } else {
                model.addAttribute("hasActiveRental", false);
                model.addAttribute("info", "您没有正在租赁的车辆");
            }

        } catch (Exception e) {
            model.addAttribute("error", "获取车辆信息失败: " + e.getMessage());
        }

        return "bicycle/return";
    }

    @PostMapping("/return")
    public String processReturnBicycle(@RequestParam Long rentalId,
                                       @RequestParam String location,
                                       HttpSession session,
                                       Model model) {
        if (session.getAttribute("user") == null) {
            return "redirect:/user/login";
        }

        User user = (User) session.getAttribute("user");

        try {
            // 执行还车操作（这会自动扣款）
            RentalRecord record = rentalService.returnBicycle(rentalId, location);

            // 重新加载用户信息以获取最新余额
            User updatedUser = userRepository.findById(user.getId())
                    .orElseThrow(() -> new RuntimeException("用户不存在"));
            session.setAttribute("user", updatedUser);

            String successMessage;
            if (record.getPaymentStatus() == RentalRecord.PaymentStatus.PAID) {
                successMessage = String.format(
                        "还车成功！<br>" +
                                "租赁时长: %d分钟<br>" +
                                "费用: ¥%.2f (已自动扣款)<br>" +
                                "当前余额: ¥%.2f<br>" +
                                "还车位置: %s",
                        record.getDurationMinutes(),
                        record.getFee(),
                        updatedUser.getBalance(),
                        location
                );
            } else {
                successMessage = String.format(
                        "还车成功！<br>" +
                                "租赁时长: %d分钟<br>" +
                                "费用: ¥%.2f (余额不足，请前往'我的记录'页面支付)<br>" +
                                "当前余额: ¥%.2f<br>" +
                                "还车位置: %s",
                        record.getDurationMinutes(),
                        record.getFee(),
                        updatedUser.getBalance(),
                        location
                );
            }

            model.addAttribute("success", successMessage);

            // 重定向到历史记录页面
            return "redirect:/rental/history";

        } catch (Exception e) {
            model.addAttribute("error", "还车失败: " + e.getMessage());

            // 尝试获取原信息重新显示
            try {
                Optional<RentalRecord> activeRental = rentalService.getActiveRental(user.getId());
                if (activeRental.isPresent()) {
                    Bicycle bicycle = activeRental.get().getBicycle();
                    BicycleDTO bicycleDTO = BicycleDTO.fromEntity(bicycle);
                    model.addAttribute("bicycle", bicycleDTO);
                    model.addAttribute("rentalId", activeRental.get().getId());
                }
            } catch (Exception ex) {
                // 忽略
            }

            return "bicycle/return";
        }
    }

    // 费用计算方法（保持和RentalService一致）
    private Double calculateFee(long minutes, Double hourlyRate) {
        if (minutes <= 30) {
            return 1.5;
        } else {
            double hours = minutes / 60.0;
            return Math.ceil(hours) * hourlyRate;
        }
    }

    @GetMapping("/admin/add")
    public String addBicyclePage(Model model, HttpSession session) {
        if (session.getAttribute("user") == null) {
            return "redirect:/user/login";
        }
        return "bicycle/add";
    }

    @PostMapping("/admin/add")
    public String addBicycle(Bicycle bicycle, Model model) throws IOException {
        try {
            bicycleService.addBicycle(bicycle);
            model.addAttribute("success", "添加成功");
        } catch (RuntimeException | IOException e) {
            model.addAttribute("error", e.getMessage());
        }
        return "bicycle/add";
    }

    // 添加一个搜索功能示例
    @GetMapping("/search")
    public String searchBicycles(@RequestParam(required = false) String keyword,
                                 @RequestParam(required = false) String status,
                                 Model model, HttpSession session) {
        if (session.getAttribute("user") == null) {
            return "redirect:/user/login";
        }

        List<Bicycle> bicycles = bicycleService.getAllBicyclesWithLocation();

        // 过滤逻辑
        List<Bicycle> filtered = bicycles.stream()
                .filter(bike -> {
                    boolean matches = true;
                    if (keyword != null && !keyword.isEmpty()) {
                        matches = bike.getBikeNumber().contains(keyword) ||
                                bike.getType().contains(keyword) ||
                                bike.getBrand().contains(keyword);
                    }
                    if (status != null && !status.isEmpty()) {
                        matches = matches && bike.getStatus() != null &&
                                bike.getStatus().name().equalsIgnoreCase(status);
                    }
                    return matches;
                })
                .collect(Collectors.toList());

        // 转换为DTO
        List<BicycleDTO> bikeDTOs = filtered.stream()
                .map(BicycleDTO::fromEntity)
                .collect(Collectors.toList());

        model.addAttribute("bicycles", bikeDTOs);
        model.addAttribute("keyword", keyword);
        model.addAttribute("status", status);

        return "bicycle/search";
    }
}