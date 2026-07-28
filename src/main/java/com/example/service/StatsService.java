package com.example.service;

import java.util.Map;

public interface StatsService {

    /** 数据大屏聚合统计：指标卡 + 近30天趋势 + 分布 + 排行榜 */
    Map<String, Object> getDashboard();
}
