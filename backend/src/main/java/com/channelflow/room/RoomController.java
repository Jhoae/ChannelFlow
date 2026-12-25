package com.channelflow.room;

import java.security.Principal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rooms")
class RoomController {

    record OpenRequest(@NotBlank @Size(max = 41) String peerUserId) {}
    record OpenResponse(String roomId) {}

    private final RoomService rooms;

    RoomController(RoomService rooms) {
        this.rooms = rooms;
    }

    @PostMapping("/direct")
    ResponseEntity<OpenResponse> open(Principal principal, @Valid @RequestBody OpenRequest request) {
        var result = rooms.open(principal.getName(), request.peerUserId());
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(new OpenResponse(result.roomId()));
    }

    @GetMapping
    List<RoomService.Summary> list(Principal principal) {
        return rooms.list(principal.getName());
    }

    @GetMapping("/{roomId}")
    RoomService.Summary get(Principal principal, @PathVariable("roomId") String roomId) {
        return rooms.get(principal.getName(), roomId);
    }
}
