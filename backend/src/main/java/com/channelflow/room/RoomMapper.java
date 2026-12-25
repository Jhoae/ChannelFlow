package com.channelflow.room;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
interface RoomMapper {

    record VisibleRoom(String roomId, String peerUserId, String peerDisplayName) {}

    // MyBatis populates the generated id after the room INSERT.
    class NewRoom {
        long id;
        final String publicId;
        final Instant createdAt;

        NewRoom(String publicId, Instant createdAt) {
            this.publicId = publicId;
            this.createdAt = createdAt;
        }
    }

    Optional<String> findPairRoomId(DirectPair pair);

    void insertRoom(NewRoom room);

    void insertPair(@Param("pair") DirectPair pair, @Param("roomId") long roomId);

    int insertMembers(@Param("pair") DirectPair pair, @Param("roomId") long roomId);

    List<VisibleRoom> listVisible(@Param("userId") String userId);

    Optional<VisibleRoom> findVisible(@Param("userId") String userId, @Param("roomId") String roomId);
}
