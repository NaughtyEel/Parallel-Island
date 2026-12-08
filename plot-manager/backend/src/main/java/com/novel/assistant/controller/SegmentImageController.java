package com.novel.assistant.controller;

import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.entity.SegmentImage;
import com.novel.assistant.repository.NovelSegmentRepository;
import com.novel.assistant.repository.SegmentImageRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 片段关联图片：图片本身走 /api/files，这里只存地址与名称。 */
@RestController
public class SegmentImageController {

    private final SegmentImageRepository imageRepository;
    private final NovelSegmentRepository segmentRepository;

    public SegmentImageController(SegmentImageRepository imageRepository,
                                  NovelSegmentRepository segmentRepository) {
        this.imageRepository = imageRepository;
        this.segmentRepository = segmentRepository;
    }

    @GetMapping("/api/segment/{id}/images")
    public Result<List<SegmentImage>> list(@PathVariable Long id) {
        return Result.ok(imageRepository.findBySegmentIdOrderByOrderNumAscIdAsc(id));
    }

    @PostMapping("/api/segment/{id}/image")
    public Result<SegmentImage> create(@PathVariable Long id, @RequestBody SegmentImage body) {
        if (!segmentRepository.existsById(id)) {
            throw new NotFoundException("segment not found: " + id);
        }
        body.setId(null);
        body.setSegmentId(id);
        if (body.getName() == null) body.setName("");
        if (body.getImage() == null) body.setImage("");
        if (body.getOrderNum() == null) {
            body.setOrderNum(imageRepository.findBySegmentIdOrderByOrderNumAscIdAsc(id).size() + 1);
        }
        body.setCreatedAt(System.currentTimeMillis());
        return Result.ok(imageRepository.save(body));
    }

    @PutMapping("/api/segment/image/{imageId}")
    public Result<SegmentImage> update(@PathVariable Long imageId, @RequestBody SegmentImage body) {
        SegmentImage existing = imageRepository.findById(imageId)
                .orElseThrow(() -> new NotFoundException("segment image not found: " + imageId));
        if (body.getName() != null) existing.setName(body.getName());
        if (body.getImage() != null) existing.setImage(body.getImage());
        if (body.getOrderNum() != null) existing.setOrderNum(body.getOrderNum());
        return Result.ok(imageRepository.save(existing));
    }

    @DeleteMapping("/api/segment/image/{imageId}")
    public Result<Void> delete(@PathVariable Long imageId) {
        if (!imageRepository.existsById(imageId)) {
            throw new NotFoundException("segment image not found: " + imageId);
        }
        imageRepository.deleteById(imageId);
        return Result.ok(null);
    }

    @DeleteMapping("/api/segment/{id}/images")
    @Transactional
    public Result<Void> deleteAll(@PathVariable Long id) {
        imageRepository.deleteBySegmentId(id);
        return Result.ok(null);
    }
}
