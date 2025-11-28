package com.poly.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;
    
    // Địa chỉ email nhận báo cáo lỗi cố định
    private static final String BUG_REPORT_EMAIL = "echommofpoly@gmail.com";

    // Phương thức gửi mail chung
    public void sendMail(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        // LƯU Ý: Nếu bạn cấu hình spring.mail.username trong properties, bạn KHÔNG cần
        // setFrom() ở đây. Tuy nhiên, tôi giữ lại chú thích của bạn để đảm bảo.
        // message.setFrom("echommofpoly@gmail.com"); 
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }
    
    // Phương thức MỚI: Gửi báo cáo lỗi đến địa chỉ cố định
    public void sendBugReport(String reporterEmail, String bugTitle, String bugContent) {
        
        String subject = "[BUG REPORT] " + bugTitle;
        
        String emailContent = String.format(
            "=================================\n" +
            "BÁO CÁO LỖI MỚI\n" +
            "=================================\n" +
            "Email liên hệ: %s\n" +
            "Tiêu đề: %s\n" +
            "---------------------------------\n" +
            "Mô tả chi tiết:\n%s\n" +
            "=================================",
            reporterEmail, bugTitle, bugContent
        );
        
        // Gọi phương thức gửi mail chung, gửi đến email cố định
        sendMail(BUG_REPORT_EMAIL, subject, emailContent);
    }
}