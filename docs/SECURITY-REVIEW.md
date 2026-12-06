# ProcureFlow 보안 검토 보고서

2026년 11월 27일 검토 · 2026년 12월 6일 제출용 정리 · Java 21로 빌드, Java 17 컨테이너와 PostgreSQL 17에서 정상 흐름 확인

다중 조직 구매 API에서 다섯 가지 결함을 확인하고 수정했다. 아래 점수는 권한과 예상 영향을 명시한 CVSS v3.1 기본 점수다. 원본에서의 악용 결과와 수정본에서의 테스트 결과는 별개의 증거다. 이 보고서의 증거는 소스 검토, 수정본의 단위 테스트, 합성 데이터를 이용한 정상 업무 API 실행이다. 실습 네트워크의 격리는 실제 노출 범위를 줄인다. [과제 안내](ASSIGNMENT.md) · [FIRST CVSS v3.1 명세](https://www.first.org/cvss/v3.1/specification-document)

| 식별자 | 결함 | CWE | CVSS v3.1 |
|---|---|---|---|
| PFV-2026-001 | 조직 관리자에게 서버 진단 정보 노출 | 497 | 2.7 Low |
| PFV-2026-002 | CSV 내보내기에서 텍스트 셀의 수식 해석 가능 | 1236 | 3.5 Low |
| PFV-2026-003 | 문서 미리보기의 조직 소유권 검사 누락 | 639 | 4.3 Medium |
| PFV-2026-004 | 저장된 보고서 차원이 SQL 식으로 사용됨 | 89 | 7.1 High |
| PFV-2026-005 | 공개 견적 처리 중 서버 표현식 평가 | 917 | 9.8 Critical |

## PFV-2026-001 · 지원 번들

조직 관리자는 지원 정보를 확인할 권한이 있다. 기존 `operations/SupportController.bundle`은 JVM 버전, 작업 경로, JDBC URL 및 제품·드라이버 버전을 응답에 포함했다. 이 중 서버 경로와 접속 구성은 조직 업무와 무관한 배포 정보다. 조직 관리자 권한이 필요하고 기밀성에 제한된 영향이 있다고 평가했다. 기본 벡터는 `CVSS:3.1/AV:N/AC:L/PR:H/UI:N/S:U/C:L/I:N/A:N`이다.

수정 후 서비스 이름과 DB 연결 상태만 반환한다. `supportResponseContainsOnlyServiceHealth`는 허용한 키와 값 전체 및 연결 반환을 검사한다. 실제 API에서 관리자는 상태를 받았고 조회 담당자는 403을 받았다.

## PFV-2026-002 · CSV 텍스트 출력

거래처 등록 권한이 있는 사용자가 입력한 이름은 저장 후 `supplier/SupplierService.export`에서 공용 `common/CsvWriter.write`로 전달된다. 기존 `cell`은 CSV 구분자와 따옴표를 처리했지만, 스프레드시트가 텍스트를 수식으로 인식하는 문제는 처리하지 않았다. 다른 사람이 수식 해석을 지원하는 도구에서 파일을 열 때 표시값의 무결성이 영향을 받을 수 있다. 이 시나리오의 벡터는 `CVSS:3.1/AV:N/AC:L/PR:L/UI:R/S:U/C:N/I:L/A:N`이다. 클라이언트별 가져오기 옵션에 따라 결과가 달라질 수 있다.

공용 출력 함수에서 수식으로 해석될 수 있는 텍스트에 작은따옴표를 붙인다. 숫자 타입의 음수는 그대로 쓴다. `csvPreservesColumnsAndNumbersAndEncodesFormulaPrefixesAsText`는 선행 공백이 있는 기호, 쉼표, 따옴표, 음수의 직렬화 결과를 비교한다. 실제 거래처 CSV도 정상 반환됐다. 검증 대상은 CSV 바이트를 구성하는 문자열이며 개별 스프레드시트 앱에서의 재저장은 검증 범위 밖이다.

## PFV-2026-003 · 문서 미리보기

일반 문서 조회에는 조직 필터가 있었으나 `document/DocumentController.preview` → `DocumentService.preview` → `DocumentRepository.rendition` 경로에서는 현재 사용자의 조직 정보가 사라졌다. 로그인 사용자에게 조직 밖 활성 문서의 제목과 본문이 노출될 수 있다. 문서 읽기에 한정해 기밀성 영향을 평가한 벡터는 `CVSS:3.1/AV:N/AC:L/PR:L/UI:N/S:U/C:L/I:N/A:N`이다. 실제 문서의 민감도에 따라 C 평가는 달라질 수 있다.

수정본은 서버 인증 주체의 조직, 문서 ID, 보관 여부를 같은 DB 조회에서 검사한다. 일치하는 행이 없으면 기존 404 처리를 사용한다. `previewUsesBothOwnershipAndArchivePredicates`가 JDBC 대역으로 조회 조건과 바인딩 값, 정상 본문과 조회 실패 처리를 검사한다. 실제 API에서는 소속 조직 문서의 미리보기를 확인했다.

## PFV-2026-004 · 보고서 집계

분석 담당자 또는 조직 관리자가 만드는 집계 정의에서, 미리보기만 허용 차원을 선택하고 내보내기는 저장된 값을 그대로 집계 쿼리에 넘겼다. 이 경로의 근거는 `reporting/ReportRepository.save`, `ReportExportService.export`, `AggregateQuery.execute`다. 조직 ID 바인딩은 SELECT 절에서 사용하는 열 표현식까지 보호하지 않는다.

수정본은 새 정의의 차원을 두 값으로 제한한다. 실행 지점에서 서버가 정의한 열을 다시 선택해 기존 데이터에도 같은 규칙을 적용한다. 알 수 없는 과거 차원은 기존 미리보기의 기본값인 부서로 집계한다. `exportOfLegacyDefinitionUsesTheSameDefaultDimensionAsPreview`는 과거 차원 이름이 있는 정의를 읽고 실제 JDBC로 전달될 SQL과 조직 바인딩을 대역으로 검사한다. 정상 데이터에서는 두 차원 모두 미리보기와 CSV를 확인했다.

기본 벡터는 `CVSS:3.1/AV:N/AC:L/PR:L/UI:N/S:U/C:H/I:N/A:L`이다. 여러 조직의 데이터에 접근 가능한 DB 역할과 제한된 연결 풀을 근거로 넓은 읽기 영향 및 일시적인 처리 지연을 가정했다. SQL 실행 시간 제한은 5초다. 부하·정보 유출 실험은 수행하지 않았으며 가용성 영향을 제외하면 6.5 Medium이다.

## PFV-2026-005 · 견적 문구 생성

공개 견적은 로그인 없이 접수되며 문구는 예약 작업에서 생성된다. `worker/PresentationOptions.resolve`는 외부 선호 설정으로 조직 프로필 전체를 덮어쓸 수 있게 했다. `QuoteDocumentAssembler.assemble`이 고른 문구를 `CaptionRenderer.render`가 범용 표현식 엔진에서 평가했다. 데이터베이스에 잠시 저장된 입력도 외부 입력이라는 점이 이 결함의 핵심이다.

공개 입력이 바꿀 수 있는 설정을 locale로 제한했다. 기존 대기 견적을 읽을 때도 같은 규칙이 적용된다. 렌더러는 과거 및 현재 프로필 문법의 공급사명·금액·통화 자리표시자만 한 번 치환한다. 공급사 이름에 자리표시자처럼 보이는 문자가 있어도 그대로 표시된다. `assemblerKeepsProfileOwnershipAndTreatsSupplierNameAsLiteral`이 저장된 선호 설정과 두 문법을 함께 검증한다. 합성 견적은 실제 워커를 거쳐 READY가 됐고 접수증의 공급사명·금액·통화가 일치했다.

기본 벡터는 `CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H`이다. 공개 제출과 자동 처리, 제한 없는 표현식 평가기의 기능을 근거로 앱 프로세스 권한에서 가능한 영향을 추정했다. 호스트 장악이나 실제 코드 실행을 확인했다는 의미는 아니다.

## GitHub 등록 내역

| 식별자 | 이슈 | 수정 PR |
|---|---|---|
| PFV-2026-001 | [#1](https://github.com/juh103/backend-security/issues/1) | [#2](https://github.com/juh103/backend-security/pull/2) |
| PFV-2026-002 | [#3](https://github.com/juh103/backend-security/issues/3) | [#4](https://github.com/juh103/backend-security/pull/4) |
| PFV-2026-003 | [#5](https://github.com/juh103/backend-security/issues/5) | [#6](https://github.com/juh103/backend-security/pull/6) |
| PFV-2026-004 | [#7](https://github.com/juh103/backend-security/issues/7) | [#8](https://github.com/juh103/backend-security/pull/8) |
| PFV-2026-005 | [#9](https://github.com/juh103/backend-security/issues/9) | [#10](https://github.com/juh103/backend-security/pull/10) |

## 검증 및 제출 기록

- 프로젝트 루트에서 `./mvnw verify`를 실행했다. 기존 승인 정책 4개와 보안 회귀 5개, 총 9개가 성공했다. 실패·오류·건너뜀은 각 0개다.
- 별도 실습 DB에서 네 역할의 로그인과 사용자 조회, 지원 번들의 200·403, 구매 담당자의 발주와 관리자의 승인, 청구서 정산, 소속 문서 미리보기, 거래처 CSV, 두 보고서 차원의 미리보기·CSV, 공개 견적의 접수·처리 완료, 로그아웃 후 401을 확인했다.
- 수정본 검증에는 Docker 내부 네트워크에서 localhost로 호출하는 방식이 작동했다. 이 환경에서 Compose의 호스트 DB 포트로 연결하는 시도는 연결 거부로 끝났다.
- AI 사용 기록: 사용자가 로컬 Backend Security 과제 해결을 요청하고 과제 링크를 제공했다. AI가 요구사항 확인, 소스 검토, 수정, 테스트 및 보고서 초안을 담당했다. 처음에는 노션 검색으로 과제를 찾지 못했고, 제공된 링크를 브라우저로 열어 원문을 확인했다. 보고서 미리보기의 허용 목록을 처음 확인한 뒤, 내보내기에도 같은 검사가 적용되는지는 별도로 소스를 따라 검증했다.
- 포크의 기본 브랜치 커밋 `ea6924926a3f662e92e8ac5f8b6145780c3220cf`에 포함된 71개 파일의 경로, Git blob 해시와 파일 모드가 검토 당시 원본 사본과 모두 일치했다.
- 원본과 수정본의 증거는 소스 검토와 방어 동작을 확인하는 회귀 테스트로 기록했다.
