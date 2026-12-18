package com.example.cortebe.domain.board.dto;

import com.example.cortebe.domain.board.entity.Post;
import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record PostResponse(
    Long id,
    String title,
    String type,
    Long problemId,
    String content,
    String author,
    Long authorId,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static PostResponse from(Post post) {
        return PostResponse.builder()
            .id(post.getId())
            .title(post.getTitle())
            .type(post.getType().getValue())
            .problemId(post.getProblemId())
            .content(post.getContent())
            .author(post.getAuthor().getNickname())
            .authorId(post.getAuthor().getId())
            .createdAt(post.getCreatedAt())
            .updatedAt(post.getUpdatedAt())
            .build();
    }
}
