package com.poly.service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects; 
import java.util.stream.Collectors;
import java.util.concurrent.atomic.AtomicLong; 

import org.springframework.stereotype.Service;

import com.poly.dto.AdminNotificationRequest;
import com.poly.model.Notification;

@Service
public class NotificationService {
    
    // Sử dụng AtomicLong để đảm bảo an toàn Thread khi tạo ID mới
    private static final AtomicLong NEXT_ID = new AtomicLong(4L);
    
    // Dữ liệu mẫu tĩnh (mock database) 
    private static final List<Notification> MOCK_DB = new LinkedList<>(Arrays.asList(
        // Thông báo Cá nhân cho User 1
        new Notification(1L, "SALE", "Vật phẩm đã được bán.", LocalDateTime.now().minusMinutes(5), false, "MyListings", 1),
        // Thông báo Cá nhân cho User 2
        new Notification(2L, "UPDATE", "Hệ thống đã cập nhật.", LocalDateTime.now().minusHours(1), true, "Home", 2),
        // Thông báo Cá nhân cho User 1
        new Notification(3L, "EVENT", "Sự kiện cuối tuần.", LocalDateTime.now().minusHours(2), false, "Events", 1)
    ));
    

    /**
     * [FIXED] Lấy thông báo: Lấy cả thông báo Cá nhân (userId khớp) và thông báo Global (userId là null).
     */
    public List<Notification> getUserNotifications(Integer userId) {
        return MOCK_DB.stream()
                .filter(n -> {
                    // Lọc theo thông báo Cá nhân (userId khớp)
                    boolean isPersonal = Objects.nonNull(n.getUserId()) && n.getUserId().equals(userId);
                    // Lọc theo thông báo Global (userId là null)
                    boolean isGlobal = Objects.isNull(n.getUserId()); 
                    
                    // Trả về nếu là thông báo Cá nhân HOẶC thông báo Global
                    return isPersonal || isGlobal;
                })
                .sorted(Comparator.comparing(Notification::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }
    
    /**
     * [USER] Đánh dấu TẤT CẢ thông báo Cá nhân là đã đọc.
     * Lưu ý: Hiện tại không đánh dấu thông báo Global là đã đọc.
     */
    public void markAllAsRead(Integer userId) {
        MOCK_DB.stream()
               // Chỉ lọc thông báo Cá nhân của User
               .filter(n -> Objects.nonNull(n.getUserId()) && n.getUserId().equals(userId))
               .forEach(n -> n.setRead(true));
    }

    /**
     * [USER] Đánh dấu một thông báo Cá nhân cụ thể là đã đọc.
     * Lưu ý: Hiện tại không đánh dấu thông báo Global là đã đọc.
     */
    public void markAsRead(Integer userId, Long notificationId) {
        MOCK_DB.stream()
               // Lọc theo ID VÀ User ID (đảm bảo nó là thông báo Cá nhân của họ)
               .filter(n -> n.getId().equals(notificationId) && Objects.nonNull(n.getUserId()) && n.getUserId().equals(userId)) 
               .findFirst()
               .ifPresent(n -> n.setRead(true));
    }

    /**
     * [FIXED] Tạo thông báo Admin (GLOBAL): Tạo MỘT bản ghi với userId = null.
     */
    public void saveAdminNotification(AdminNotificationRequest request) {
        // Tạo một thông báo DUY NHẤT để đánh dấu là GLOBAL
        Notification globalNotification = new Notification(
            NEXT_ID.getAndIncrement(), 
            request.getType(),
            request.getMessage(),
            LocalDateTime.now(),
            false, // Mặc định là chưa đọc
            request.getLinkName(),
            null // <--- KEY: ĐÁNH DẤU LÀ GLOBAL BẰNG CÁCH SET userId = null
        );

        // Thêm thông báo Global vào đầu danh sách để nó được thấy trước
        MOCK_DB.add(0, globalNotification);
    }
}