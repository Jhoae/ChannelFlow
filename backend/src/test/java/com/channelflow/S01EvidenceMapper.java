package com.channelflow;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
interface S01EvidenceMapper {
    record Counts(int rooms, int pairs, int members, int orphans) {}

    Counts counts();

    int activeMembers(@Param("roomId") String roomId);

    int deactivate(@Param("roomId") String roomId, @Param("userId") String userId);
}
