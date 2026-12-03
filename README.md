# MoneyBook

혼자 쓰려고 만든 안드로이드 가계부입니다. 서버 없이 폰 안에만 저장하고, 쓴 돈을 적고 · 나눠 보고 · 카드값을 챙기는 데 집중합니다.

| 내역 | 통계 | 자산 | 카드 상세 | 입력 |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/ledger.png" width="160"> | <img src="docs/screenshots/stats.png" width="160"> | <img src="docs/screenshots/assets.png" width="160"> | <img src="docs/screenshots/card.png" width="160"> | <img src="docs/screenshots/entry.png" width="160"> |

<sub>화면의 금액과 이름은 테스트용 예시 데이터입니다.</sub>

## 주요 기능

**내역**
- 일별 · 월별로 수입/지출/이체를 봅니다. 맨 위 카드에 합계, 수입, 지출.
- 한 번 결제를 여러 카테고리 · 결제수단으로 나눠 적기(나눈 결제), 환불 기록.
- 거래처 · 메모 · 카테고리 · 금액으로 검색하고 조건(카테고리, 금액, 기간)으로 거르기.

**통계**
- 카테고리별 · 결제수단별 지출과 수입. 월 / 년 / 직접 고른 기간.
- 카테고리마다 매월 또는 매년 예산. 맨 위 카드에서 예산 대비 남음 · 초과.
- 카테고리를 누르면 주별(월별) 추이와 소분류, 그 기간 내역.

**자산**
- 맨 위에 순자산(현금 · 계좌 · 포인트 잔액 − 신용카드에 아직 안 낸 돈).
- 자산 종류: 현금 · 계좌 · 카드(신용 / 체크) · 포인트.
- 체크카드는 연결 계좌를 정하면 쓴 돈이 그 계좌 잔액에서 빠집니다.
- 신용카드는 결제일과 이용 기간(전월 N일 ~ 이번 달 N−1일)을 정하면
  - 결제 금액을 셉니다. 지난 결제에서 덜 낸 돈은 다음 결제에 붙고, 미리 낸 돈은 빠집니다.
  - 결제일이 되면 자산 탭에 알림을 띄우고, 한 번에 또는 여러 계좌로 나눠서 갚은 것을 기록합니다.
  - 카드를 누르면 그 결제의 이용 기간 내역만 봅니다.
- 카드 실적(단계별 목표와 혜택)과 한도(복지포인트 같은 사용 한도)를 막대로 보여줍니다.

**그 밖에**
- 가계부 여러 권(집 / 내 용돈처럼 따로 적기).
- 고정 지출(매주 · 매월 · 매년)을 날짜가 되면 자동으로 넣기.
- 백업 파일로 저장 · 복원, CSV 내보내기.
- 라이트 / 다크 모드. 원하면 배경화면 색(안드로이드 12+)을 앱 색으로.

## 기술 구성

| 항목 | 사용 |
|---|---|
| 언어 · UI | Kotlin, Jetpack Compose, Material 3 |
| 화면 이동 | Navigation Compose (하단 바 4탭: 내역 · 통계 · 자산 · 더보기) |
| 저장 | Room (SQLite), DataStore(설정) |
| 구조 | 화면마다 ViewModel + StateFlow, 저장소(LedgerRepository) 하나, 수동 DI(AppContainer) |
| 최소 / 대상 SDK | 24 / 37 |
| 빌드 | Gradle 9, AGP 9, KSP |

DI 프레임워크(Hilt 등)는 쓰지 않습니다. 의존성 생성 지점이 `AppContainer` 한 곳뿐이라 필요해지면 옮기기 쉽습니다.

## 폴더 구조

```
app/src/main/java/com/hj0128/moneybook/
  data/
    local/        Room DB, DAO, 엔티티, 마이그레이션
    model/        화면에 넘기는 모델과 셈(결제 주기, 실적 주기 등)
    repository/   LedgerRepository: 화면이 쓰는 모든 데이터 작업
    prefs/        DataStore 설정
    backup/       백업 · 복원 · CSV
  di/             AppContainer
  ui/
    designsystem/ 테마(색 · 글자 · 모양 · 간격 토큰)와 공통 부품
    ledger/       내역 · 통계 · 카테고리 상세
    account/      자산 목록 · 자산 상세
    entry/        내역 입력 · 수정
    search/ budget/ recurring/ category/ book/ backup/ more/
    navigation/   화면 길과 하단 바
app/schemas/      Room 스키마 기록(마이그레이션 테스트가 씁니다)
docs/             설계 메모(UI 개선 계획 등)
```

화면 코드는 색을 직접 쓰지 않고 `MaterialTheme.colorScheme` 의 역할 이름과 `designsystem` 의 토큰(`Spacing`, 금액 글자 등)만 씁니다.

## 빌드와 테스트

Android Studio로 열어 실행하거나, 명령줄에서:

```bash
./gradlew assembleDebug
```

```bash
./gradlew testDebugUnitTest
```

DB 마이그레이션 테스트는 기기(에뮬레이터)에서 돕니다. **실행한 기기의 앱 데이터가 지워질 수 있으니** 테스트용 에뮬레이터에서만 돌리세요.

```bash
./gradlew connectedDebugAndroidTest
```

GitHub Actions(`.github/workflows/ci.yml`)가 푸시와 PR마다 단위 테스트 · 디버그 빌드 · 에뮬레이터 마이그레이션 테스트를 돌립니다.

## DB 버전을 올릴 때

스키마를 바꾸면 `AppDatabase.VERSION` 을 올리고 `MIGRATION_N_N+1` 을 `ALL_MIGRATIONS` 에 더합니다.
빌드하면 `app/schemas/` 에 새 스키마가 생기니 함께 커밋하고, `MigrationTest` 에 옛 데이터가 남는지 보는 테스트를 더합니다.
업데이트한 사람의 데이터가 사라지지 않게, 칸을 지우거나 이름을 바꾸기보다 더하는 쪽을 택합니다.
