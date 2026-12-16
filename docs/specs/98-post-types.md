# 게시글 분류 및 권한 (#98)
기준 SHA f1f8b146c78dac5153926cd3ded43ca2a5532e58

POST /api/posts 요청에 type(general, notice, problem)과 problemId를 받는다. 생략한 유형 및 기존 글은 일반 글로 처리한다. 공지는 관리자만 작성한다(403 B005). 문제 글에는 존재하는 문제 번호가 필요하다. 잘못된 유형과 문제 연결은 400이다. 성공은 201이다.
GET /api/posts는 유형과 문제 번호로 페이징 전에 필터링한다. 상세와 목록에 두 필드를 반환한다. 기존 작성자 권한 및 트랜잭션을 유지한다. posts에 nullable 열 두 개를 추가하며 동시 작성은 개별 INSERT다.
