package com.poly.model;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "message")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "message_id") 
    private Integer id;
// <-- ĐÃ SỬA TỪ Long VỀ Integer

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "receiver_id", nullable = false)
    private User receiver;
    @Column(columnDefinition = "NVARCHAR(MAX)")
    private String content;

    @Column(name = "sent_at")
    @Builder.Default 
    private LocalDateTime sentAt = LocalDateTime.now();
    
    @Column(name = "is_read")
    @Builder.Default
    private boolean isRead = false;
}