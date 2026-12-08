package com.novel.assistant.service;

import com.novel.assistant.entity.NovelSegment;
import com.novel.assistant.repository.NovelSegmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * 长时间无操作后自动备份。
 *
 * 规则：每 60 秒检查一次，若「最近一次片段修改」距现在已超过 15 分钟，
 * 并且这次修改还没有备份过，就把该片段当前内容存一份到 segment_backup。
 * 每个片段只保留最近 20 份。
 */
@Service
public class BackupService {

    private static final Logger log = LoggerFactory.getLogger(BackupService.class);
    private static final long IDLE_MS = 15 * 60 * 1000L;
    private static final int KEEP_PER_SEGMENT = 20;

    private final NovelSegmentRepository segmentRepository;
    private final JdbcTemplate jdbcTemplate;

    public BackupService(NovelSegmentRepository segmentRepository, JdbcTemplate jdbcTemplate) {
        this.segmentRepository = segmentRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    private java.util.concurrent.ScheduledExecutorService scheduler;

    @PostConstruct
    public void start() {
        scheduler = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "idle-backup");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleWithFixedDelay(this::backupIfIdle, 30, 60, java.util.concurrent.TimeUnit.SECONDS);
        log.info("[backup] 空闲自动备份已启动（阈値 15 分钟，检查间隔 60 秒）");
    }

    @PreDestroy
    public void stop() {
        if (scheduler != null) scheduler.shutdownNow();
    }

    public void backupIfIdle() {
        try {
            // 只关心「最近被修改过的那一条」：如果它已经空闲超过阈值，就给它留一份备份
            List<NovelSegment> touched = segmentRepository.findTop10ByUpdatedAtIsNotNullOrderByUpdatedAtDesc();
            if (touched.isEmpty()) return;

            long now = System.currentTimeMillis();
            for (NovelSegment seg : touched.subList(0, 1)) {
                Long updatedAt = seg.getUpdatedAt();
                if (updatedAt == null || now - updatedAt < IDLE_MS) continue;

                Integer already = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM segment_backup WHERE segment_id = ? AND created_at >= ?",
                        Integer.class, seg.getId(), updatedAt);
                if (already != null && already > 0) continue;

                jdbcTemplate.update(
                        "INSERT INTO segment_backup (segment_id, title, description, background_story, location_id, order_num, created_at, reason) " +
                                "VALUES (?, ?, ?, ?, ?, ?, ?, 'idle')",
                        seg.getId(), seg.getTitle(), seg.getDescription(), seg.getBackgroundStory(),
                        seg.getLocationId(), seg.getOrderNum(), now);

                Integer count = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM segment_backup WHERE segment_id = ?", Integer.class, seg.getId());
                if (count != null && count > KEEP_PER_SEGMENT) {
                    jdbcTemplate.update(
                            "DELETE FROM segment_backup WHERE id IN (" +
                                    "SELECT id FROM segment_backup WHERE segment_id = ? ORDER BY id ASC LIMIT ?)",
                            seg.getId(), count - KEEP_PER_SEGMENT);
                }
                log.info("[backup] 空闲备份完成 segment={} ({}) 距上次修改 {} 分钟",
                        seg.getId(), seg.getTitle(), (now - updatedAt) / 60000);
            }
        } catch (Exception e) {
            log.warn("[backup] 自动备份失败: {}", e.getMessage());
        }
    }
}
