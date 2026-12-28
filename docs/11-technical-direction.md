# 11 · 기술 설계와 작성 규칙

## 기술 선택

| 항목 | V1.0                                                                                      |
|---|-------------------------------------------------------------------------------------------|
| 실행 | Java 21, Spring Boot 4.2.1, Gradle Groovy DSL, IntelliJ IDEA                              |
| 저장 | 로컬 직접 설치 MySQL 8.4, Spring Data JPA, Hibernate DDL Auto                             |
| 인증·문서 | Spring Security, JWT, MySQL, Swagger와 springdoc-openapi                                  |
| 구조 | 전통적인 계층형 구조, 도메인별 패키지. 기본 패키지는 사용자 지정                          |
| 일정 작업 | 인증 데이터 정리는 Spring Scheduler. 월별 작업은 [초기화 규칙](07-business-rules.md) 적용 |

위 버전은 프로젝트의 선택값이다. 의존성 호환과 실제 실행은 M0에서 확인한다.

## 코드 책임

- Controller가 HTTP 입력 검증과 응답을 맡는다. ExpenseCommandService는 상태를 변경하고 ExpenseQueryService는 읽기 전용 작업을 담당한다. 도메인별로 필요한 역할만 둔다.
- 단일 DB와 Repository를 사용한다. Service 인터페이스는 구현을 교체하거나 여러 구현이 필요할 때 도입한다. 생성자 주입을 사용한다.
- Entity와 도메인 모델을 통합하고 정적 팩토리와 목적이 드러나는 상태 변경 메서드를 사용한다. 계산은 독립 Calculator에 둔다. 월별 원본을 불러와 Java에서 날짜별로 묶는다.
- Request와 Response는 개별 Java Record 파일로 둔다. DTO에서 from 또는 of로 변환하며 Entity가 DTO를 참조하지 않는다.
- Lombok은 Getter, RequiredArgsConstructor, Slf4j, 필요한 NoArgsConstructor와 Builder를 사용한다. Entity의 Data와 무분별한 Setter를 피한다. ToString은 민감값·연관관계를 제외하고 동등성 구현은 별도로 검토한다.

## 이름과 API

| 대상 | 규칙 |
|---|---|
| 클래스 | PascalCase. ExpenseController, ExpenseRepository, CreateExpenseRequest, ExpenseResponse, ExpenseErrorCode, BusinessException |
| 메서드 | camelCase. createExpense, getExpense, getExpenses, updateExpense, deleteExpense, calculateDailyBudget, validateAmount, existsByEmail |
| 변수·상수 | camelCase, 상수와 Enum 값은 UPPER_SNAKE_CASE. 패키지 소문자 |
| DB | 단수 snake_case 테이블, id, member_id, created_at, updated_at, deleted_at, is_active. Enum 문자열 저장 |
| URL | /api/v1, 복수 명사, 소문자 kebab-case, 끝 슬래시 생략. 경로에 식별자, 쿼리에 검색·정렬·페이징 |
| 메서드 | GET 조회, POST 생성·명령, PUT 전체 교체, PATCH 일부 변경, DELETE 삭제 |

실제 경로는 설계 검토 시 확정한다. 예산 증감은 예시로 POST /api/v1/budgets/{budgetId}/adjustments 를 쓸 수 있다. PATCH는 생략과 명시적 null을 구분한다.

JSON 본문이 있는 응답은 global.response.CustomResponse<T>의 status, code, message, data로 통일한다. 성공 code는 SUCCESS, message는 “요청이 성공했습니다.”이며 data에 응답 DTO를 담는다. 오류는 기존 코드와 메시지를 유지하고 data를 null로 반환한다. 네 필드는 모두 직렬화한다. 조회·변경 결과와 로그인은 200, 생성은 201, 본문 없는 삭제와 로그아웃은 204다. 204는 CustomResponse 없이 빈 본문으로 반환한다. Controller는 실제 DTO 타입을 명시하며, 고정 생성 상태는 @ResponseStatus로, 동적 상태와 헤더는 ResponseEntity로 지정한다. 본문의 status와 실제 HTTP 상태는 일치해야 하며 자동 래핑 Advice는 사용하지 않는다. 입력 오류 400, 미인증 401, 권한 부족 403, 없음 404, 충돌 409, 서버 오류 500을 구분한다.

## 로컬 설정

기본 application.yml 한 개를 사용한다. 로컬 비밀값만 별도 파일로 분리하고 예시 파일에는 키만 둔다. 운영은 환경변수를 사용한다. 별도 Spring Profile은 후속 검토다. 로컬 update, 독립 테스트 DB create-drop, 운영 validate를 사용한다. 테스트 연결을 확인하지 못하면 개발 DB에 대체 연결하지 않는다.

## Swagger 설정

Spring Boot 4.2.1에 springdoc-openapi-starter-webmvc-ui 3.3.1을 사용한다.

- UI: `/swagger-ui/index.html` (`/swagger-ui.html`에서 이동 가능)
- OpenAPI JSON: `/v3/api-docs`, YAML: `/v3/api-docs.yaml`
- `/api/v1/**`의 API를 자동 문서화한다. 제목은 Pivot API, 문서 버전은 v1이다.
- 문서 조회 GET 경로는 인증 없이 접근할 수 있다. 그 외 API의 인증·CSRF 정책은 유지한다.
- 로컬 기본값은 활성화이며 `SWAGGER_ENABLED=false`로 UI와 API 명세를 함께 비활성화한다.
- 서버 주소는 고정하지 않는다. JWT 인증 설정과 회원가입 상세 설명·오류 예시는 후속 작업이다.
- UI의 Try it out은 실제 API를 호출하므로 가입 요청은 실제 DB에 저장된다.
- 설정 추가와 실제 실행 검증 완료는 구분한다.