package org.cgdi.cgdimeeting.repository;

import org.cgdi.cgdimeeting.entity.RecordingFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 录制文件数据访问层
 * 提供录制文件的数据库操作方法
 */
@Repository
public interface RecordingFileRepository extends JpaRepository<RecordingFile, Long> {

    /**
     * 根据 Egress ID 查找录制文件
     */
    Optional<RecordingFile> findByEgressId(String egressId);

    /**
     * 根据房间名查找录制文件列表
     */
    Page<RecordingFile> findByRoomNameOrderByCreatedAtDesc(String roomName, Pageable pageable);

    /**
     * 根据用户ID查找录制文件列表
     */
    Page<RecordingFile> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);

    /**
     * 根据房间名和用户ID查找录制文件列表
     */
    Page<RecordingFile> findByRoomNameAndUserIdOrderByCreatedAtDesc(
            String roomName, String userId, Pageable pageable);

    /**
     * 根据状态查找录制文件列表
     */
    List<RecordingFile> findByStatus(RecordingFile.RecordingStatus status);

    /**
     * 根据状态分页查找录制文件列表
     */
    Page<RecordingFile> findByStatusOrderByCreatedAtDesc(RecordingFile.RecordingStatus status, Pageable pageable);

    /**
     * 根据状态和时间范围查找录制文件
     */
    List<RecordingFile> findByStatusAndCreatedAtBetween(
            RecordingFile.RecordingStatus status,
            LocalDateTime startTime,
            LocalDateTime endTime);

    /**
     * 查找指定时间之前创建的录制文件
     */
    List<RecordingFile> findByCreatedAtBefore(LocalDateTime dateTime);

    /**
     * 查找URL已过期的录制文件
     */
    List<RecordingFile> findByUrlExpiresAtBefore(LocalDateTime dateTime);

    /**
     * 统计房间的录制文件数量
     */
    long countByRoomName(String roomName);

    /**
     * 统计用户的录制文件数量
     */
    long countByUserId(String userId);

    /**
     * 统计指定状态的录制文件数量
     */
    long countByStatus(RecordingFile.RecordingStatus status);

    /**
     * 查找最近的录制文件
     */
    @Query("SELECT r FROM RecordingFile r WHERE r.status = :status ORDER BY r.createdAt DESC")
    List<RecordingFile> findRecentByStatus(
            @Param("status") RecordingFile.RecordingStatus status,
            Pageable pageable);

    /**
     * 根据房间名查找最近的录制文件
     */
    @Query("SELECT r FROM RecordingFile r WHERE r.roomName = :roomName AND r.status = :status ORDER BY r.createdAt DESC")
    List<RecordingFile> findRecentByRoomNameAndStatus(
            @Param("roomName") String roomName,
            @Param("status") RecordingFile.RecordingStatus status,
            Pageable pageable);

    /**
     * 查找需要清理的录制文件（超过保留期限）
     */
    @Query("SELECT r FROM RecordingFile r WHERE r.createdAt < :cutoffDate AND r.status IN :statuses")
    List<RecordingFile> findFilesToCleanup(
            @Param("cutoffDate") LocalDateTime cutoffDate,
            @Param("statuses") List<RecordingFile.RecordingStatus> statuses);

    /**
     * 统计存储使用情况
     */
    @Query("SELECT COALESCE(SUM(r.fileSize), 0) FROM RecordingFile r WHERE r.status = :status")
    Long getTotalFileSizeByStatus(@Param("status") RecordingFile.RecordingStatus status);

    /**
     * 统计房间的存储使用情况
     */
    @Query("SELECT COALESCE(SUM(r.fileSize), 0) FROM RecordingFile r WHERE r.roomName = :roomName AND r.status = :status")
    Long getTotalFileSizeByRoomNameAndStatus(
            @Param("roomName") String roomName,
            @Param("status") RecordingFile.RecordingStatus status);

    /**
     * 查找重复的录制文件（相同房间、相同时间段）
     */
    @Query("SELECT r FROM RecordingFile r WHERE r.roomName = :roomName " +
            "AND r.startedAt BETWEEN :startTime AND :endTime " +
            "AND r.status IN ('COMPLETED', 'READY')")
    List<RecordingFile> findDuplicateRecordings(
            @Param("roomName") String roomName,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    /**
     * 检查 Egress ID 是否存在
     */
    boolean existsByEgressId(String egressId);

    /**
     * 删除指定时间之前的录制记录
     */
    void deleteByCreatedAtBefore(LocalDateTime dateTime);

    /**
     * 分页查找过期的录制文件
     * 用于定时清理任务
     */
    @Query("SELECT r FROM RecordingFile r WHERE r.createdAt < :cutoffDate ORDER BY r.createdAt ASC")
    List<RecordingFile> findExpiredRecordings(
            @Param("cutoffDate") LocalDateTime cutoffDate,
            Pageable pageable);

    /**
     * 清理过期的下载URL
     */
    @Query("UPDATE RecordingFile r SET r.downloadUrl = null, r.urlExpiresAt = null WHERE r.urlExpiresAt < :currentTime")
    @Modifying
    int clearExpiredDownloadUrls(@Param("currentTime") LocalDateTime currentTime);

    /**
     * 按状态统计文件大小总和
     */
    @Query("SELECT COALESCE(SUM(r.fileSize), 0) FROM RecordingFile r WHERE r.status = :status")
    Long sumFileSizeByStatus(@Param("status") RecordingFile.RecordingStatus status);

    /**
     * 按状态统计录制时长总和
     */
    @Query("SELECT COALESCE(SUM(r.durationSeconds), 0) FROM RecordingFile r WHERE r.status = :status")
    Long sumDurationByStatus(@Param("status") RecordingFile.RecordingStatus status);

    /**
     * 统计指定时间之后创建的录制文件数量
     */
    long countByCreatedAtAfter(LocalDateTime dateTime);

    /**
     * 查找未完成的录制文件
     */
    @Query("SELECT r FROM RecordingFile r WHERE r.status IN ('STARTING', 'RECORDING', 'PROCESSING') ORDER BY r.createdAt ASC")
    List<RecordingFile> findIncompleteRecordings();
}
