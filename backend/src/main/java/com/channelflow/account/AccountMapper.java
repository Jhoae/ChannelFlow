package com.channelflow.account;

import java.time.Instant;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
interface AccountMapper {
    record Login(String userId, String hash) {}

    int insert(@Param("userId") String userId, @Param("email") String email,
               @Param("displayName") String displayName, @Param("createdAt") Instant createdAt);
    int insertPassword(@Param("userId") String userId, @Param("hash") String hash);
    Optional<Login> login(String email);
    Optional<String> displayName(String userId);
    Optional<Long> activeId(String userId);
}
