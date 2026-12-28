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

성공 시 데이터 본문을 직접 반환한다. 조회·변경 결과와 로그인은 200, 생성은 201, 본문 없는 삭제와 로그아웃은 204다. 오류는 status, code, message로 통일한다. 입력 오류 400, 미인증 401, 권한 부족 403, 없음 404, 충돌 409, 서버 오류 500을 구분한다.

## 로컬 설정

기본 application.yml 한 개를 사용한다. 로컬 비밀값만 별도 파일로 분리하고 예시 파일에는 키만 둔다. 운영은 환경변수를 사용한다. 별도 Spring Profile은 후속 검토다. 로컬 update, 독립 테스트 DB create-drop, 운영 validate를 사용한다. 테스트 연결을 확인하지 못하면 개발 DB에 대체 연결하지 않는다.
