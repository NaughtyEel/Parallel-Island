package com.novel.assistant.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 把老库升级到“作品”层：schema.sql 只能建新表，加不了已存在表的列，
 * 所以 work_id 和默认作品在这里用一段幂等 SQL 补齐。
 * 必须在 data.sql 之后执行（ApplicationRunner 天然晚于 datasource 初始化）。
 */
@Component
public class WorkSchemaMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public WorkSchemaMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!columnExists("novel_part", "work_id")) {
            jdbcTemplate.execute("ALTER TABLE novel_part ADD COLUMN work_id INTEGER");
        }
        // 片段建议的状态：0 待看 / 1 采纳 / 2 驳回（老库由 resolved 回填）
        if (!columnExists("segment_relation", "arrow")) {
            jdbcTemplate.execute("ALTER TABLE segment_relation ADD COLUMN arrow INTEGER DEFAULT 1");
            jdbcTemplate.update("UPDATE segment_relation SET arrow = 1 WHERE arrow IS NULL");
        }

        if (!columnExists("segment_suggestion", "status")) {
            jdbcTemplate.execute(
                    "ALTER TABLE segment_suggestion ADD COLUMN status INTEGER DEFAULT 0");
            jdbcTemplate.update(
                    "UPDATE segment_suggestion SET status = CASE WHEN resolved = 1 THEN 1 ELSE 0 END");
        }

        if (!columnExists("novel_segment", "updated_at")) {
            jdbcTemplate.execute("ALTER TABLE novel_segment ADD COLUMN updated_at INTEGER");
            jdbcTemplate.update("UPDATE novel_segment SET updated_at = ?", System.currentTimeMillis());
        }

        if (!columnExists("novel_part", "volume_enabled")) {
            jdbcTemplate.execute("ALTER TABLE novel_part ADD COLUMN volume_enabled INTEGER DEFAULT 1");
            jdbcTemplate.update("UPDATE novel_part SET volume_enabled = 1 WHERE volume_enabled IS NULL");
        }

        long now = System.currentTimeMillis();
        Integer workCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM work", Integer.class);
        if (workCount == null || workCount == 0) {
            jdbcTemplate.update(
                    "INSERT INTO work (title, synopsis, created_at, updated_at) VALUES (?, ?, ?, ?)",
                    "我的作品", "在这里写下这部作品的大致简介。", now, now);
        }

        // 历史上多次「交换排序」会把同一大段落下的片段写成相同 order_num，
        // 导致再点上下移时等于没动。这里按 (order_num, id) 重排成 1..n，幂等。
        List<Map<String, Object>> segs = jdbcTemplate.queryForList(
                "SELECT id, section_id FROM novel_segment ORDER BY section_id, order_num, id");
        Map<Long, Integer> seq = new java.util.HashMap<>();
        for (Map<String, Object> row : segs) {
            Long secId = ((Number) row.get("section_id")).longValue();
            int next = seq.merge(secId, 1, Integer::sum);
            jdbcTemplate.update("UPDATE novel_segment SET order_num = ? WHERE id = ?",
                    next, ((Number) row.get("id")).longValue());
        }

        Integer orphanParts = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM novel_part WHERE work_id IS NULL", Integer.class);
        if (orphanParts != null && orphanParts > 0) {
            jdbcTemplate.update(
                    "UPDATE novel_part SET work_id = (SELECT MIN(id) FROM work) WHERE work_id IS NULL");
        }
    }

    private boolean columnExists(String table, String column) {
        return jdbcTemplate.queryForList("PRAGMA table_info(" + table + ")")
                .stream()
                .anyMatch(row -> column.equalsIgnoreCase(String.valueOf(row.get("name"))));
    }
}
