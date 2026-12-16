package com.example.cortebe.domain.board.service;

import com.example.cortebe.domain.board.dto.CreatePostRequest;
import com.example.cortebe.domain.board.dto.PostPageResponse;
import com.example.cortebe.domain.board.dto.PostResponse;
import com.example.cortebe.domain.board.dto.UpdatePostRequest;
import com.example.cortebe.domain.board.entity.Post;
import com.example.cortebe.domain.board.exception.BoardErrorCode;
import com.example.cortebe.domain.problem.repository.ProblemRepository;
import com.example.cortebe.domain.board.exception.PostForbiddenException;
import com.example.cortebe.domain.board.exception.PostNotFoundException;
import com.example.cortebe.domain.board.repository.PostCommentRepository;
import com.example.cortebe.domain.board.repository.PostRepository;
import com.example.cortebe.domain.user.entity.User;
import com.example.cortebe.domain.user.repository.UserRepository;
import com.example.cortebe.global.error.exception.CorteException;
import com.example.cortebe.global.error.exception.GlobalErrorCode;
import com.example.cortebe.global.security.exception.AuthErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final ProblemRepository problemRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final PostCommentRepository postCommentRepository;

    @Transactional
    public PostResponse create(Long userId, CreatePostRequest request) {
        return create(userId, request, false);
    }

    @Transactional
    public PostResponse create(Long userId, CreatePostRequest request, boolean admin) {
        String type = request.getType() == null ? "general" : request.getType();
        validateType(type);
        if ("notice".equals(type) && !admin) {
            throw new CorteException(BoardErrorCode.NOTICE_FORBIDDEN);
        }
        Long problemId = request.getProblemId();
        if ("problem".equals(type) != (problemId != null)
            || (problemId != null && !problemRepository.existsById(problemId))) {
            throw new CorteException(GlobalErrorCode.INVALID_INPUT);
        }
        User author = userRepository.findById(userId)
            .orElseThrow(() -> new CorteException(AuthErrorCode.UNAUTHORIZED));
        Post post = postRepository.save(Post.builder()
            .title(request.getTitle())
            .content(request.getContent())
            .author(author)
            .type(type)
            .problemId(problemId)
            .build());
        return PostResponse.from(post);
    }

    public PostResponse get(Long id) {
        return PostResponse.from(findPost(id));
    }

    public PostPageResponse list(int page, int size) {
        return list(page, size, null, null);
    }

    private void validateType(String type) {
        if (!"general".equals(type) && !"notice".equals(type) && !"problem".equals(type)) {
            throw new CorteException(GlobalErrorCode.INVALID_INPUT);
        }
    }

    public PostPageResponse list(int page, int size, String type, Long problemId) {
        if (type != null) {
            validateType(type);
        }
        if (page < 0 || size < 1 || size > 100) {
            throw new CorteException(GlobalErrorCode.INVALID_INPUT);
        }
        Page<PostRepository.Summary> posts = postRepository.findSummaries(type, problemId,
            PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        return new PostPageResponse(posts.getContent().stream()
            .map(post -> new PostPageResponse.Summary(post.getId(), post.getTitle(),
                post.getAuthorNickname(), post.getPostType(), post.getProblemId(), post.getCreatedAt())).toList(),
            posts.getNumber(), posts.getSize(), posts.getTotalElements(), posts.getTotalPages());
    }

    @Transactional
    public PostResponse update(Long userId, Long id, UpdatePostRequest request) {
        Post post = findOwnedPost(userId, id);
        post.update(request.getTitle(), request.getContent());
        // 변경 감지의 flush 이후 @LastModifiedDate가 반영되도록 즉시 반영한다
        postRepository.flush();
        return PostResponse.from(post);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Post post = findOwnedPost(userId, id);
        // 댓글이 게시글을 참조하므로 댓글을 먼저 지운다
        postCommentRepository.deleteAllByPostId(post.getId());
        postRepository.delete(post);
    }

    private Post findPost(Long id) {
        return postRepository.findWithAuthorById(id)
            .orElseThrow(PostNotFoundException::new);
    }

    private Post findOwnedPost(Long userId, Long id) {
        Post post = findPost(id);
        if (!post.isWrittenBy(userId)) {
            throw new PostForbiddenException();
        }
        return post;
    }
}
