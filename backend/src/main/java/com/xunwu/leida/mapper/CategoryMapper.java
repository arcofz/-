package com.xunwu.leida.mapper;

import com.xunwu.leida.entity.Category;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CategoryMapper {

    List<Category> findAll();

    boolean existsById(@Param("id") Long id);

    int insert(@Param("name") String name);

    int update(@Param("id") Long id, @Param("name") String name);

    int delete(@Param("id") Long id);
}
