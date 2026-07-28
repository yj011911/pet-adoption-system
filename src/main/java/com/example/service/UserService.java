package com.example.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.model.User;
import java.util.List;
import java.util.Map;

public interface UserService {
    Page<User> getAllUsers(int pageNum, int pageSize);
    void setUserStatus(String username, Integer status);
    void deleteUser(String username);
    List<Map<String, Object>> getUserAdoptions(String username);
    long countUsers();
    List<User> getAdminUsers();
}
