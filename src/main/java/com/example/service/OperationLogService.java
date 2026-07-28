package com.example.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.model.OperationLog;

public interface OperationLogService {

    /**
     * 记录一条操作日志
     */
    void log(String username, String action, String detail);

    /**
     * 分页查询操作日志（最新在前）
     */
    Page<OperationLog> getLogsByPage(int pageNum, int pageSize);
}
