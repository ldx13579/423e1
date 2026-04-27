package com.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.LoginDTO;
import com.exam.dto.RegisterDTO;
import com.exam.entity.User;

import java.util.Map;

public interface UserService extends IService<User> {
    Map<String, Object> login(LoginDTO loginDTO);
    
    Boolean register(RegisterDTO registerDTO);
    
    User getByUsername(String username);
    
    User getByPhone(String phone);
    
    User getByStudentId(String studentId);
}
