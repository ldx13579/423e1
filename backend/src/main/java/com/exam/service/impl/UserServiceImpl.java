package com.exam.service.impl;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.dto.LoginDTO;
import com.exam.dto.RegisterDTO;
import com.exam.entity.Role;
import com.exam.entity.User;
import com.exam.mapper.RoleMapper;
import com.exam.mapper.UserMapper;
import com.exam.service.UserService;
import com.exam.utils.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final JwtUtils jwtUtils;

    @Override
    public Map<String, Object> login(LoginDTO loginDTO) {
        String loginAccount = loginDTO.getLoginAccount();
        String password = loginDTO.getPassword();

        User user = findByLoginAccount(loginAccount);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        if (!BCrypt.checkpw(password, user.getPassword())) {
            throw new RuntimeException("密码错误");
        }

        Role role = roleMapper.selectById(user.getRoleId());
        if (role == null) {
            throw new RuntimeException("角色不存在");
        }

        String token = jwtUtils.generateToken(user.getId(), user.getUsername(), user.getRoleId());

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("user", user);
        result.put("role", role);

        return result;
    }

    @Override
    public Boolean register(RegisterDTO registerDTO) {
        User existUser = getByUsername(registerDTO.getUsername());
        if (existUser != null) {
            throw new RuntimeException("用户名已存在");
        }

        if (registerDTO.getPhone() != null && !registerDTO.getPhone().isEmpty()) {
            existUser = getByPhone(registerDTO.getPhone());
            if (existUser != null) {
                throw new RuntimeException("手机号已被注册");
            }
        }

        if (registerDTO.getStudentId() != null && !registerDTO.getStudentId().isEmpty()) {
            existUser = getByStudentId(registerDTO.getStudentId());
            if (existUser != null) {
                throw new RuntimeException("学号已被注册");
            }
        }

        User user = new User();
        user.setUsername(registerDTO.getUsername());
        user.setPassword(BCrypt.hashpw(registerDTO.getPassword()));
        user.setNickname(registerDTO.getNickname() != null ? registerDTO.getNickname() : registerDTO.getUsername());
        user.setPhone(registerDTO.getPhone());
        user.setStudentId(registerDTO.getStudentId());
        user.setRoleId(registerDTO.getRoleId());

        return save(user);
    }

    @Override
    public User getByUsername(String username) {
        return userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username)
        );
    }

    @Override
    public User getByPhone(String phone) {
        return userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getPhone, phone)
        );
    }

    @Override
    public User getByStudentId(String studentId) {
        return userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getStudentId, studentId)
        );
    }

    private User findByLoginAccount(String loginAccount) {
        User user = getByUsername(loginAccount);
        if (user != null) {
            return user;
        }
        user = getByPhone(loginAccount);
        if (user != null) {
            return user;
        }
        user = getByStudentId(loginAccount);
        return user;
    }
}
