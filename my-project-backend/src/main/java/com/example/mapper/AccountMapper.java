package com.example.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.entity.dto.Account;
import org.apache.ibatis.annotations.Mapper;

// 账户信息数据库操作映射器，负责将Account实体类与数据库表进行映射，并提供基本的CRUD操作
@Mapper
public interface AccountMapper extends BaseMapper<Account> {
}
