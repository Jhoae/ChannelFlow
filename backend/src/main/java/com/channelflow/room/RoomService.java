package com.channelflow.room;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import com.channelflow.account.AccountService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RoomService {

    public record Opened(String roomId, boolean created) {}

    public record Summary(String roomId, String peerUserId, String peerDisplayName) {
        private static Summary from(RoomMapper.VisibleRoom row) {
            return new Summary(row.roomId(), row.peerUserId(), row.peerDisplayName());
        }
    }

    private final RoomMapper rooms;
    private final AccountService accounts;
    private final Clock clock;
    private final TransactionTemplate transaction;

    public RoomService(RoomMapper rooms, AccountService accounts, Clock clock, PlatformTransactionManager manager) {
        this.rooms = rooms;
        this.accounts = accounts;
        this.clock = clock;
        this.transaction = new TransactionTemplate(manager);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public Opened open(String userId, String peerUserId) {
        if (userId.equals(peerUserId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        try {
            return transaction.execute(status -> findOrCreate(userId, peerUserId));
        } catch (PairConflict conflict) {
            // The failed INSERT alone would not roll back the provisional room.
            // Only after the transaction exits can a fresh read see the winner.
            return transaction.execute(status -> {
                String winner = rooms.findPairRoomId(conflict.pair).orElseThrow(() -> conflict);
                return reuse(userId, winner);
            });
        }
    }

    private Opened findOrCreate(String userId, String peerUserId) {
        long caller = accounts.findActive(userId).orElseThrow(RoomService::notFound);
        long peer = accounts.findActive(peerUserId).orElseThrow(RoomService::notFound);
        DirectPair pair = DirectPair.of(caller, peer);
        var existing = rooms.findPairRoomId(pair);
        if (existing.isPresent()) {
            return reuse(userId, existing.get());
        }

        var room = new RoomMapper.NewRoom("dm-" + UUID.randomUUID(), clock.instant());
        rooms.insertRoom(room);
        try {
            // The FK points to a brand-new auto-increment id. Only the pair can already exist.
            rooms.insertPair(pair, room.id);
        } catch (DuplicateKeyException ex) {
            throw new PairConflict(pair, ex);
        }
        if (rooms.insertMembers(pair, room.id) != 2) {
            throw new IllegalStateException("Direct room requires two members");
        }
        return new Opened(room.publicId, true);
    }

    private Opened reuse(String userId, String roomId) {
        return new Opened(get(userId, roomId).roomId(), false);
    }

    public List<Summary> list(String userId) {
        return rooms.listVisible(userId).stream().map(Summary::from).toList();
    }

    public Summary get(String userId, String roomId) {
        return rooms.findVisible(userId, roomId).map(Summary::from).orElseThrow(RoomService::notFound);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    private static final class PairConflict extends RuntimeException {
        private final DirectPair pair;

        private PairConflict(DirectPair pair, DuplicateKeyException cause) {
            super(cause);
            this.pair = pair;
        }
    }
}
