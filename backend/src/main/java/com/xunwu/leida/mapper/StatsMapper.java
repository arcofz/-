package com.xunwu.leida.mapper;

import com.xunwu.leida.dto.LocationStatVO;
import com.xunwu.leida.dto.LocationPostStats;
import com.xunwu.leida.dto.StatsVO;

import java.util.List;

public interface StatsMapper {

    /** 后台统计:一次查询取全部计数 */
    StatsVO stats();

    /** 失物最多的地点排行 */
    List<LocationStatVO> topLostLocations();

    List<LocationPostStats> locationPostStats();
}
