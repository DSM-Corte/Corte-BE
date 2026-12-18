package com.example.cortebe.domain.board.controller;

import com.example.cortebe.domain.board.entity.Post;
import com.example.cortebe.domain.board.repository.PostRepository;
import com.example.cortebe.domain.problem.entity.Difficulty;
import com.example.cortebe.domain.problem.entity.Problem;
import com.example.cortebe.domain.problem.repository.ProblemRepository;
import com.example.cortebe.domain.user.entity.User;
import com.example.cortebe.domain.user.repository.UserRepository;
import com.example.cortebe.global.security.jwt.JwtProvider;
import com.example.cortebe.global.security.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PostControllerTests {

    private static final String CREATE_REQUEST = """
        {
            "title": "백준 알고리즘 문제 접근 방법 질문",
            "content": "## 문제 접근 방법\\n\\n이 문제를 BFS로 풀어도 될까요?\\n\\n```swift\\nlet graph = [[1, 2], [0, 3]]\\n```"
        }
        """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private ProblemRepository problemRepository;

    @Autowired
    private PostRepository postRepository;

    private Long authorId;
    private String authorToken;
    private String otherToken;

    @BeforeEach
    void setUp() {
        User author = userRepository.save(User.builder().email("a@corte.com").password("password").nickname("사용자1").build());
        authorId = author.getId();
        authorToken = bearer(author);
        otherToken = bearer(userRepository.save(User.builder().email("b@corte.com").password("password").nickname("사용자2").build()));
    }

    private String bearer(User user) {
        return "Bearer " + jwtProvider.createAccessToken(user.getId());
    }

    private Long 문제를_저장한다(String title) {
        return problemRepository.saveAndFlush(Problem.builder()
            .title(title).description("게시글 연결 테스트").difficulty(Difficulty.BRONZE_5)
            .category("구현").tags(Set.of()).memoryLimitMb(256).timeLimitMs(1000).build()).getId();
    }

    private ResultActions 작성한다(String token, String type, Long problemId) throws Exception {
        String body = """
            {"title":"제목","content":"본문","type":"%s","problemId":%s}
            """.formatted(type, problemId);
        return mockMvc.perform(post("/api/posts").header(HttpHeaders.AUTHORIZATION, token)
            .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void 일반_회원은_공지를_작성할_수_없다() throws Exception {
        // given, when
        var result = 작성한다(authorToken, "notice", null);

        // then
        result.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("B005"));
    }

    @Test
    void 관리자_공지는_일반_글과_구분된다() throws Exception {
        // given
        String admin = "Bearer " + jwtProvider.createAccessToken(authorId, Role.ADMIN);

        // when
        var result = 작성한다(admin, "notice", null);

        // then
        result.andExpect(status().isCreated()).andExpect(jsonPath("$.type").value("notice"));
        mockMvc.perform(get("/api/posts?type=general").header(HttpHeaders.AUTHORIZATION, authorToken))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(get("/api/posts?type=notice").header(HttpHeaders.AUTHORIZATION, authorToken))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].type").value("notice"));
    }

    @Test
    void 문제_글은_문제_번호가_필수다() throws Exception {
        // given, when
        var result = 작성한다(authorToken, "problem", null);

        // then
        result.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("C001"));
    }

    @Test
    void 존재하는_문제에_글을_연결하고_상세에서_조회한다() throws Exception {
        // given
        Long id = 문제를_저장한다("연결");

        // when
        var result = 작성한다(authorToken, "problem", id);

        // then
        String uri = result.andExpect(status().isCreated())
            .andExpect(jsonPath("$.type").value("problem")).andExpect(jsonPath("$.problemId").value(id))
            .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);
        mockMvc.perform(get(uri).header(HttpHeaders.AUTHORIZATION, authorToken))
            .andExpect(status().isOk()).andExpect(jsonPath("$.type").value("problem"))
            .andExpect(jsonPath("$.problemId").value(id));
    }

    @Test
    void 문제_번호로_필터링한_후_페이지를_나눈다() throws Exception {
        // given
        Long id = 문제를_저장한다("첫 문제");
        작성한다(authorToken, "problem", id).andExpect(status().isCreated());
        작성한다(authorToken, "problem", 문제를_저장한다("다른 문제")).andExpect(status().isCreated());

        // when
        var result = mockMvc.perform(get("/api/posts?problemId={id}&size=1", id)
            .header(HttpHeaders.AUTHORIZATION, authorToken));

        // then
        result.andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].problemId").value(id))
            .andExpect(jsonPath("$.content[0].type").value("problem"));
    }

    @Test
    void 없는_문제에는_글을_연결할_수_없다() throws Exception {
        // given, when
        var result = 작성한다(authorToken, "problem", Long.MAX_VALUE);

        // then
        result.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("C001"));
    }

    @Test
    void 일반_글에는_문제_번호를_붙일_수_없다() throws Exception {
        // given
        Long id = 문제를_저장한다("일반 글");

        // when
        var result = 작성한다(authorToken, "general", id);

        // then
        result.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("C001"));
    }

    @Test
    void 잘못된_유형으로_작성할_수_없다() throws Exception {
        // given, when
        var result = 작성한다(authorToken, "unknown", null);

        // then
        result.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("C001"));
    }

    @Test
    void 잘못된_유형으로_목록을_조회할_수_없다() throws Exception {
        // given, when
        var result = mockMvc.perform(get("/api/posts?type=unknown").header(HttpHeaders.AUTHORIZATION, authorToken));

        // then
        result.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("C001"));
    }

    @Test
    void 유형이_없는_기존_글은_일반_글로_조회된다() throws Exception {
        // given
        Long id = postRepository.saveAndFlush(Post.builder().title("기존 글").content("본문")
            .author(userRepository.getReferenceById(authorId)).build()).getId();

        // when
        var result = mockMvc.perform(get("/api/posts?type=general").header(HttpHeaders.AUTHORIZATION, authorToken));

        // then
        result.andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(id))
            .andExpect(jsonPath("$.content[0].type").value("general"));
        mockMvc.perform(get("/api/posts/{id}", id).header(HttpHeaders.AUTHORIZATION, authorToken))
            .andExpect(status().isOk()).andExpect(jsonPath("$.type").value("general"));
    }


    @Test
    void createGetPatchListDeleteLifecycle() throws Exception {
        String location = mockMvc.perform(post("/api/posts").header(HttpHeaders.AUTHORIZATION, authorToken)
                .contentType(MediaType.APPLICATION_JSON).content(CREATE_REQUEST))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.author").value("사용자1"))
            .andExpect(jsonPath("$.content").value(org.hamcrest.Matchers.containsString("```swift\nlet graph")))
            .andExpect(jsonPath("$.createdAt").exists())
            .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(location).header(HttpHeaders.AUTHORIZATION, otherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("백준 알고리즘 문제 접근 방법 질문"));

        mockMvc.perform(patch(location).header(HttpHeaders.AUTHORIZATION, authorToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\": \"수정한 제목\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("수정한 제목"))
            .andExpect(jsonPath("$.content").value(org.hamcrest.Matchers.startsWith("## 문제 접근 방법")));

        mockMvc.perform(get("/api/posts").header(HttpHeaders.AUTHORIZATION, otherToken)
                .param("page", "0").param("size", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].title").value("수정한 제목"))
            .andExpect(jsonPath("$.content[0].author").value("사용자1"))
            .andExpect(jsonPath("$.content[0].content").doesNotExist())
            .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(delete(location).header(HttpHeaders.AUTHORIZATION, authorToken))
            .andExpect(status().isNoContent());
        mockMvc.perform(get(location).header(HttpHeaders.AUTHORIZATION, authorToken))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("B001"));
    }

    @Test
    void nonAuthorCannotUpdateOrDelete() throws Exception {
        String location = mockMvc.perform(post("/api/posts").header(HttpHeaders.AUTHORIZATION, authorToken)
                .contentType(MediaType.APPLICATION_JSON).content(CREATE_REQUEST))
            .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(patch(location).header(HttpHeaders.AUTHORIZATION, otherToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\": \"탈취\"}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("B002"));
        mockMvc.perform(delete(location).header(HttpHeaders.AUTHORIZATION, otherToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get(location).header(HttpHeaders.AUTHORIZATION, authorToken))
            .andExpect(jsonPath("$.title").value("백준 알고리즘 문제 접근 방법 질문"));
    }

    @Test
    void createRejectsBlankTitleAndMissingToken() throws Exception {
        mockMvc.perform(post("/api/posts").header(HttpHeaders.AUTHORIZATION, authorToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\": \" \", \"content\": \"본문\"}"))
            .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/posts")
                .contentType(MediaType.APPLICATION_JSON).content(CREATE_REQUEST))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void 게시글_작성_상세_수정_응답에_작성자_ID를_주고_목록에는_주지_않는다() throws Exception {
        String location = mockMvc.perform(post("/api/posts").header(HttpHeaders.AUTHORIZATION, authorToken)
                .contentType(MediaType.APPLICATION_JSON).content(CREATE_REQUEST))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.authorId").value(authorId))
            .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(location).header(HttpHeaders.AUTHORIZATION, otherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.authorId").value(authorId))
            .andExpect(jsonPath("$.author").value("사용자1"));

        mockMvc.perform(patch(location).header(HttpHeaders.AUTHORIZATION, authorToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\": \"수정한 제목\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.authorId").value(authorId));

        mockMvc.perform(get("/api/posts").header(HttpHeaders.AUTHORIZATION, otherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].authorId").doesNotExist());
    }
}
