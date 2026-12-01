package com.xunwu.leida.service;

import com.xunwu.leida.dto.LocationStatVO;
import com.xunwu.leida.mapper.StatsMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StatsService {

    private final StatsMapper statsMapper;

    public StatsService(StatsMapper statsMapper) {
        this.statsMapper = statsMapper;
    }

    public List<LocationStatVO> topLostLocations() {
        return statsMapper.topLostLocations();
    }
}
