package com.example.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.mapper.OperationLogMapper;
import com.example.model.OperationLog;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * OperationLogServiceImpl 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("操作日志服务测试 - OperationLogServiceImpl")
class OperationLogServiceImplTest {

    @Mock
    private OperationLogMapper operationLogMapper;

    @InjectMocks
    private OperationLogServiceImpl operationLogService;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), OperationLog.class);
    }

    // ======================== log() ========================

    @Nested
    @DisplayName("log() - 记录操作日志")
    class LogTests {

        @Test
        @DisplayName("正常记录 → 设置所有字段并调用 insert")
        void log_validData_setsAllFields() {
            when(operationLogMapper.insert(any(OperationLog.class))).thenReturn(1);

            operationLogService.log("admin", "ADD_PET", "添加宠物：旺财");

            verify(operationLogMapper).insert(argThat((OperationLog log) ->
                    "admin".equals(log.getUsername())
                    && "ADD_PET".equals(log.getAction())
                    && "添加宠物：旺财".equals(log.getDetail())
                    && log.getCreateTime() != null
            ));
        }

        @Test
        @DisplayName("多次记录 → 每次都是独立的 insert 调用")
        void multipleLogs_independentCalls() {
            when(operationLogMapper.insert(any(OperationLog.class))).thenReturn(1);

            operationLogService.log("user1", "LOGIN", "登录成功");
            operationLogService.log("user1", "LOGOUT", "登出");

            verify(operationLogMapper, times(2)).insert(any(OperationLog.class));
        }
    }

    // ======================== getLogsByPage() ========================

    @Nested
    @DisplayName("getLogsByPage() - 分页查询日志")
    class GetLogsByPageTests {

        @Test
        @DisplayName("正常分页 → 返回日志列表")
        void normalPage_returnsLogs() {
            when(operationLogMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class)))
                    .thenAnswer(inv -> {
                        Page<OperationLog> page = inv.getArgument(0);
                        OperationLog log1 = new OperationLog();
                        log1.setId(1);
                        log1.setUsername("admin");
                        log1.setAction("ADD_PET");
                        log1.setCreateTime(LocalDateTime.now());
                        OperationLog log2 = new OperationLog();
                        log2.setId(2);
                        log2.setUsername("admin");
                        log2.setAction("DELETE_PET");
                        log2.setCreateTime(LocalDateTime.now());
                        page.setRecords(Arrays.asList(log1, log2));
                        page.setTotal(2);
                        return page;
                    });

            Page<OperationLog> result = operationLogService.getLogsByPage(1, 10);

            assertEquals(2, result.getTotal());
            assertEquals(2, result.getRecords().size());
            assertEquals("admin", result.getRecords().get(0).getUsername());
        }
    }
}
