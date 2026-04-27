package com.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.entity.Notification;

public interface NotificationService extends IService<Notification> {
    
    void sendNotification(Long userId, String title, String content, Integer type);
    
    void sendNotification(Long userId, String title, String content, Integer type, String relatedType, Long relatedId);
    
    int getUnreadCount(Long userId);
    
    void markAsRead(Long notificationId);
    
    void markAllAsRead(Long userId);
}
