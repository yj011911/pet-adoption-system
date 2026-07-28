package com.example.controller;

import com.example.Result;
import com.example.service.JwtBlacklistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Redis 运行监控端点（管理员专用）
 */
@RestController
@RequestMapping("/redis")
@Tag(name = "Redis 监控", description = "Redis 缓存状态与监控")
public class RedisMonitorController {

    @Autowired
    private RedisConnectionFactory connectionFactory;

    @Autowired
    private JwtBlacklistService jwtBlacklistService;

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "获取 Redis 运行状态")
    public Result<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();

        try (RedisConnection conn = connectionFactory.getConnection()) {
            // 连接状态
            String pong = conn.ping();
            stats.put("connected", "PONG".equals(pong));

            // 服务器信息
            Properties info = conn.serverCommands().info("server");
            stats.put("redisVersion", info.getProperty("redis_version"));

            // 内存信息
            Properties memInfo = conn.serverCommands().info("memory");
            stats.put("usedMemory", memInfo.getProperty("used_memory_human"));
            stats.put("usedMemoryPeak", memInfo.getProperty("used_memory_peak_human"));

            // 键数量
            Properties keyspace = conn.serverCommands().info("keyspace");
            stats.put("keyspace", keyspace.getProperty("db0", "无数据"));

            // 客户端连接数
            Properties clients = conn.serverCommands().info("clients");
            stats.put("connectedClients", clients.getProperty("connected_clients"));

            // 命中率
            Properties stats1 = conn.serverCommands().info("stats");
            String hits = stats1.getProperty("keyspace_hits", "0");
            String misses = stats1.getProperty("keyspace_misses", "0");
            long totalHits = Long.parseLong(hits);
            long totalMisses = Long.parseLong(misses);
            long total = totalHits + totalMisses;
            double hitRate = total > 0 ? (double) totalHits / total * 100 : 0;

            stats.put("keyspaceHits", totalHits);
            stats.put("keyspaceMisses", totalMisses);
            stats.put("hitRate", String.format("%.2f%%", hitRate));

            // 黑名单 token 数量
            stats.put("blacklistSize", jwtBlacklistService.getBlacklistSize());

        } catch (Exception e) {
            stats.put("connected", false);
            stats.put("error", e.getMessage());
        }

        return Result.success(stats);
    }

    @DeleteMapping("/cache")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "清空所有缓存")
    public Result<String> clearCache() {
        try (RedisConnection conn = connectionFactory.getConnection()) {
            conn.serverCommands().flushDb();
            return Result.success("缓存已清空");
        } catch (Exception e) {
            return Result.error("清空缓存失败：" + e.getMessage());
        }
    }
}
