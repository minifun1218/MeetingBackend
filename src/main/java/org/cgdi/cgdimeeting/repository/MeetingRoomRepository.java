package org.cgdi.cgdimeeting.repository;

import org.cgdi.cgdimeeting.entity.MeetingRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MeetingRoomRepository extends JpaRepository<MeetingRoom, Long> {

    Optional<MeetingRoom> findByRoomName(String roomName);

    List<MeetingRoom> findByCreatedBy(String createdBy);

    List<MeetingRoom> findByStatus(MeetingRoom.RoomStatus status);

    @Query("SELECT m FROM MeetingRoom m WHERE m.createdBy = :userId AND m.status = :status")
    List<MeetingRoom> findByCreatedByAndStatus(@Param("userId") String userId, @Param("status") MeetingRoom.RoomStatus status);

    boolean existsByRoomName(String roomName);

    boolean existsAllByCreatedBy(String createdBy);

    boolean existsByRoomNameAndCreatedBy(String roomName, String createdBy);

}


