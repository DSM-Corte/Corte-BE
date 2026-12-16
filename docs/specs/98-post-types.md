# 게시글 분류 및 권한 (#98)
기준 SHA f1f8b146c78dac5153926cd3ded43ca2a5532e58

POST /api/posts 요청에 type(general, notice, problem)과 problemId를 받는다. 생략한 유형 및 기존 글은 일반 글로 처리한다. 공지는 관리자만 작성한다(403 B005). 문제 글에는 존재하는 문제 번호가 필요하다. 잘못된 유형과 문제 연결은 400이다. 성공은 201이다.
GET /api/posts는 유형과 문제 번호로 페이징 전에 필터링한다. 상세와 목록에 두 필드를 반환한다. 기존 작성자 권한 및 트랜잭션을 유지한다. posts에 nullable 열 두 개를 추가하며 동시 작성은 개별 INSERT다.

## 테스트 대응
- 기준 59d1d24에서 gradlew test --tests "*PostControllerTests" 종료 1, 7개 중 3개 실패.
- memberCannotCreateNotice는 일반 회원 공지 요청의 403 B005를 검증한다. 구현 전 201이었다.
- adminNoticeIsSeparatedFromGeneralPosts는 관리자 작성과 일반 글 분리를 검증한다. 구현 전 응답에 type이 없었다.
- problemPostRequiresProblem은 연결 문제 누락의 400을 검증한다. 구현 전 201이었다.
- 구현 후 gradlew build 통과. 임시 MySQL 8.0에서 일반 글 작성 201과 목록 조회, 공지 권한 403, 문제 번호 누락 400 확인.
