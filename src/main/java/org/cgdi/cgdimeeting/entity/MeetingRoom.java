package org.cgdi.cgdimeeting.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
@Data
@Entity
public class MeetingRoom {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String roomName;

    @Column(nullable = false)
    private String createdBy;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime endedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RoomStatus status;

    @Column
    private String description;

    @Column
    private Integer maxParticipants;

    @Column
    private Boolean recordingEnabled;

    public enum RoomStatus {
        ACTIVE, ENDED, SCHEDULED, CREATING
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = RoomStatus.ACTIVE;
        }
        if (recordingEnabled == null) {
            recordingEnabled = false;
        }
    }
}
