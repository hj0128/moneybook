# UI 개선 계획

M3 지침(Lists, Cards, Text fields, Navigation bar)과 nowinandroid `core/designsystem` 구조를 참고해 앱 전체 UI를 다시 정리하는 계획이다.
기능은 건드리지 않는다. 화면이 보여주는 정보와 동작은 그대로 두고, 같은 것을 같은 모양으로 보이게 하는 데 집중한다.

## 0. 지금 상태 (2026-11-29 기준 코드)

| 항목 | 현재 | 문제 |
|---|---|---|
| 색 | `primary/secondary/tertiary` 3개만 지정, 동적 색상 기본 켜짐 | 나머지 역할은 M3 기본 보라 계열에서 자동 생성. 안드로이드 12+에선 배경화면 색이 덮어써서 앱 색이 사라지고, 고정값인 수입 파랑/지출 빨강과 어울리지 않을 때가 있다 |
| 글자 | `bodyLarge`, `titleLarge`, `labelSmall` 3개만 정의 | 화면 곳곳에서 `fontWeight =` 로 덮어씀(51곳). 금액 숫자 폭이 달라 세로로 줄이 안 맞음 |
| 모양 | `Shapes` 없음, `RoundedCornerShape` 직접 지정 18곳 | 카드·시트·칩 모서리가 제각각 |
| 간격 | 토큰 없음, `.dp` 직접 지정 509곳 | 4/6/10/12/16/22dp 가 섞여 있음 |
| 표면 색 | `surfaceVariant` + `alpha = 0.4f` 같은 투명도 조합(14곳) | M3 의 `surfaceContainer*` 역할을 안 써서 다크 모드에서 단계가 뭉개짐 |
| 목록 | M3 `ListItem` 사용 1곳, 나머지는 `Row` 직접 구성 | 줄 높이·앞쪽 요소 크기(10dp 점, 20dp 체크박스)가 지침과 다름 |
| 내비게이션 | 원장 화면 한 개 + 더보기 메뉴에 관리 화면 6개 | 예산·자산처럼 자주 보는 화면이 메뉴 두 번 안쪽에 있음 |
| 탭 | `TabRow` | 최신 M3 에서는 `PrimaryTabRow`/`SecondaryTabRow` 로 나뉨 |
| 빈 상태 | `EmptyPlaceholder` 글자 한 줄 | 다음에 할 일(추가 버튼 등)이 없음 |
| 미리보기 | `@Preview` 0개 | 디자인을 바꿀 때마다 기기에서 확인해야 함 |
| 움직임 | `animate*` 0개 | 기간 전환, 나눈 결제 펼침 등이 뚝뚝 끊김 |

좋은 점도 분명하다. 수입/지출 색을 `LocalLedgerColors` 로 따로 내려주고, 카테고리 색을 12색 팔레트로 제한하고, `enableEdgeToEdge()` 를 이미 켰다. 이 방향을 넓히는 계획이다.

## 1. 준비

### 스킬
아래 두 스킬은 직접 설치한다(제3자 저장소 코드라 Claude 가 대신 실행하지 않았다). 내용은 미리 읽어 이 계획에 반영했다.

```bash
npx skills add wshobson/agents --skill mobile-android-design --agent claude-code
```

```bash
npx -y skills add krutikjain/android-agent-skills --skill android-material3-design-system --agent claude-code
```

- `mobile-android-design`: Card 기반 목록 예시, 48dp 터치 영역, 동적 색상, WindowSizeClass, 여러 설정의 `@Preview` 를 권한다.
- `android-material3-design-system`: 토큰 구조 자체보다 작업 순서(토큰 먼저 → 긴 글자·글자 크기·좁은 화면 확인 → 스크린샷 검증)와 금지 사항(고정 크기, semantics 무시)을 준다.

### Mobbin 캡처
- `docs/ui-refs/` 에 화면 종류별로 모은다: `home-summary`, `transaction-list`, `entry-keypad`, `stats-category`, `budget`, `accounts`, `empty-state`.
- **저장소에 커밋하지 않는다.** Mobbin 스크린샷은 다른 앱의 저작물이고 이 저장소는 공개 예정이다. `.gitignore` 에 `docs/ui-refs/` 를 넣는다.
- 캡처마다 "가져올 점 한 줄"을 파일명이나 옆 메모에 적어 두면 단계 4에서 바로 쓴다.

## 2. 디자인 시스템 뼈대 (nowinandroid 방식)

nowinandroid 는 `core/designsystem` 모듈 아래 `theme/`, `component/`, `icon/` 을 두고, M3 컴포넌트를 `Nia*` 로 한 겹 감싸 앱 기본값을 박아 둔다.
이 앱은 단일 모듈이라 모듈을 새로 만들 이득이 작다. 같은 구조를 **패키지**로 만든다.

```
ui/designsystem/
  theme/
    Color.kt        // 톤 단위 원색(internal). 화면 코드는 직접 쓰지 않는다
    Theme.kt        // MoneyBookTheme: 라이트/다크/동적 색상 고르기 + Local* 제공
    LedgerColors.kt // 수입·지출·이체·예산 경고 등 확장 색 (지금 Theme.kt 안에 있는 것 이동)
    Type.kt         // M3 15개 역할 전부 + 금액 전용 스타일
    Shape.kt        // Shapes(extraSmall~extraLarge)
    Spacing.kt      // 간격 토큰
    CategoryPalette.kt (이동)
  component/
    MbTopAppBar.kt, MbPeriodSelector.kt, MbMoneyText.kt, MbListItem.kt,
    MbSectionHeader.kt, MbSummaryCard.kt, MbEmptyState.kt, MbDialog.kt,
    MbBottomSheet.kt, MbTextField.kt, MbGauge.kt (LimitGauge 이동), ...
  icon/
    MbIcons.kt      // 쓰는 아이콘을 한곳에 모음 (Icons.Default.* 직접 참조 대신)
  preview/
    ThemePreviews.kt // 라이트·다크·글자 200% 를 한 번에 띄우는 멀티 미리보기 어노테이션
```

규칙:
- 화면(`ui/ledger` 등)은 `designsystem` 만 import 하고, `MaterialTheme.colorScheme` 는 역할 이름으로만 쓴다. `Color(0x…)` 와 `alpha` 조합 금지.
- 래퍼는 nowinandroid 처럼 **M3 컴포넌트 하나를 감싸고 앱 기본값만 넣는다.** 동작이나 비즈니스 로직은 넣지 않는다.
- 래퍼마다 `@ThemePreviews` 미리보기를 붙인다.

## 3. 토큰

### 3-1. 색
- Material Theme Builder 에 지금 초록(`#2E6B4F`)을 원색으로 넣어 라이트/다크 **전체 역할**(surfaceContainerLowest~Highest, outlineVariant, inverse* 포함)을 뽑아 `lightColorScheme(...)` 에 다 채운다.
- 동적 색상은 **기본 끄기**를 제안한다. nowinandroid 도 기본값이 꺼짐이다. 가계부는 수입 파랑/지출 빨강이 핵심 의미 색이라, 배경화면 색이 primary 를 바꾸면 버튼과 금액이 부딪힌다. 켜고 싶은 사람을 위해 설정에 토글을 둔다(`SettingsRepository`).
- `LedgerColors` 확장:
  - `income`, `expense`, `transfer`(지금은 `onSurfaceVariant` 를 빌려 씀)
  - `incomeContainer`, `expenseContainer` (요약 카드·칩 배경용 옅은 톤)
  - `budgetSafe`, `budgetWarning`, `budgetOver` (게이지용, 지금 게이지 안에 흩어진 색 정리)
  - 다크 모드 값은 같은 색상환에서 톤만 올려 만든다(지금 `IncomeBlueDark` 방식 유지).
- 대비 확인: 각 확장 색을 `surface`, `surfaceContainer` 위에서 4.5:1 이상.

### 3-2. 글자
- nowinandroid `Type.kt` 처럼 15개 역할을 모두 명시한다. 한글은 영문보다 커 보이므로 `letterSpacing` 은 0 에 가깝게, `lineHeight` 는 기본보다 약간 넉넉하게.
- 금액 전용 스타일을 따로 둔다: `MoneyTextStyle.hero`(요약 카드 큰 숫자, headlineMedium 기반), `.row`(목록, bodyLarge + SemiBold), `.caption`(labelMedium).
  - 모두 `fontFeatureSettings = "tnum"` 로 숫자 폭을 고정해 금액이 세로로 줄 맞게 한다.
- 지금 `fontWeight =` 덮어쓰기 51곳은 이 스타일로 대체되며 대부분 사라진다.

### 3-3. 모양
```
extraSmall 4dp  — 칩 안 배지, 막대 그래프 끝
small      8dp  — 칩, 작은 버튼
medium     12dp — 카드, 텍스트 필드
large      16dp — 바텀시트 위 모서리, 큰 요약 카드
extraLarge 28dp — 다이얼로그
```

### 3-4. 간격
`Spacing` 객체: `xxs 2 · xs 4 · s 8 · m 12 · l 16 · xl 24 · xxl 32`.
- 화면 좌우 여백 16, 목록 앞쪽 요소와 글자 사이 16(M3 Lists 기준), 카드 안쪽 16, 섹션 사이 24.
- FAB 가 가리는 목록 하단 여백(`88.dp` 3곳)은 `Spacing.fabClearance` 로 하나만.
- 509곳을 한 번에 바꾸지 않는다. 화면을 손볼 때 그 화면 것만 바꾼다(단계 5).

## 4. 공통 컴포넌트

M3 지침과 맞추는 지점을 같이 적는다.

| 컴포넌트 | 대체할 것 | 지침에서 가져올 점 |
|---|---|---|
| `MbListItem` | `TransactionRow`, 카테고리/자산/고정지출 목록 줄 | **Lists**: 한 줄 56dp / 두 줄 72dp / 세 줄 88dp 최소 높이, 앞쪽 요소 40dp, 좌우 16dp. 앞쪽에 10dp 점 대신 **40dp 원형 아바타**(카테고리 색의 옅은 톤 배경 + 진한 톤 글자/아이콘). 선택 모드 체크박스는 크기를 20dp 로 줄이지 말고 48dp 터치 영역 유지 |
| `MbMoneyText` | 금액 `Text` + 색·부호 계산 중복 | 부호(+/−)와 색을 함께 써서 색맹에게도 구분되게(지금도 부호 있음, 공통화). 이체는 부호 없이 `transfer` 색 |
| `MbSectionHeader` | `DayHeader` | 배경을 `surfaceVariant.copy(alpha=0.4f)` → `surfaceContainerLow`. 날짜는 titleSmall, 합계는 `MoneyTextStyle.caption` |
| `MbSummaryCard` | `SummaryCard` | **Cards**: Filled card(`surfaceContainerHighest`). 세 값을 같은 크기로 늘어놓는 대신, **합계를 크게(hero)** 위에 두고 수입/지출을 아래 두 칸에. Mobbin 금융 앱 홈 상단 패턴 |
| `MbTopAppBar` + `MbPeriodSelector` | 화면마다 `TopAppBar` 10곳 | 원장은 기간 선택을 제목 자리에, 관리 화면은 `TopAppBar` + 뒤로가기 고정. 스크롤 시 색이 바뀌는 `scrollBehavior` 통일 |
| `MbEmptyState` | `EmptyPlaceholder` | 아이콘 + 한 줄 설명 + (있으면) 행동 버튼. "이 달의 내역이 없습니다" → [내역 추가] 버튼 |
| `MbTextField` | `OutlinedTextField` 19곳 | **Text fields**: Outlined 하나로 통일, `label` 은 항상, 오류는 스낵바 대신 `isError` + `supportingText` 로 그 칸 아래에. 금액 칸은 `suffix = "원"` |
| `MbConfirmDialog`, `MbBottomSheet` | `AlertDialog` 14곳, `ModalBottomSheet` 15곳 | 삭제 확인은 파괴적 버튼을 `error` 색 TextButton 으로 통일. 시트는 드래그 핸들·위 여백·제목 위치 통일 |
| `MbGauge` | `LimitGauge`/`UsageGauge`/`PerformanceGauge` | 확장 색 `budget*` 사용, 끝 모서리 `extraSmall`, 값 변화 애니메이션 |
| `MbFilterChipRow`, `MbSegmentedRow` | 칩·분할 버튼(45곳) 개별 구성 | 칩 간격 8dp, 분할 버튼 아이콘 규칙 통일 |

## 5. 내비게이션 구조 (결정 필요)

**Navigation bar** 지침은 최상위 목적지 3~5개, 라벨 항상 표시, 활성 표시자를 권한다. 지금은 최상위가 원장 하나라 바가 없고, 예산·자산·고정 지출이 더보기 메뉴 안에 있다.

제안:

| 탭 | 내용 |
|---|---|
| 내역 | 지금 원장의 일별/월별 탭 (`PrimaryTabRow`) |
| 통계 | 지금 카테고리 탭 + 예산 진입 |
| 자산 | 자산 관리(한도·실적 게이지) |
| 더보기 | 카테고리 관리, 고정 지출, 백업/내보내기, 가계부 관리, 설정(동적 색상 등) |

- 거래 추가 FAB 는 내역·통계 탭에만. 입력·상세·관리 화면에서는 바를 숨긴다.
- 대안: 바를 두지 않고 지금 구조를 유지하되 더보기 메뉴를 `ModalNavigationDrawer` 로 바꾸는 방법. 변경이 작지만 자주 쓰는 화면이 여전히 한 번 더 안쪽에 있다.
- 라우트는 바뀌지 않으니 Room·ViewModel 에는 영향이 없다. `AppNavHost` 를 탭 그래프로 나누는 일만 생긴다.

## 6. 화면별 개선

단계 2~4 의 부품이 생긴 뒤 화면 하나씩 옮긴다. 각 화면을 옮길 때 그 화면의 `.dp`·`fontWeight`·`alpha` 직접 지정도 함께 토큰으로 바꾼다.

1. **원장(내역)** — `LedgerScreen`, `DailyTab`, `MonthlyTab`
   - 요약 카드 hero 형태, 날짜 머리글·내역 줄을 공통 부품으로.
   - 필터 칩과 정렬 버튼 줄을 머리글 아래에 붙여 스크롤 시 고정(`stickyHeader`)할지 검토.
   - 월별: 수입/지출 두 막대를 한 줄 겹친 막대 또는 짧은 세로 막대 차트로, 숫자는 tnum.
   - 기간 이동 시 `AnimatedContent` 로 좌우 슬라이드.
2. **입력** — `EntryScreen`(1,720줄, 가장 큼)
   - 큰 금액 표시 + 키패드 구조는 유지(Mobbin 금융 앱 공통 패턴). 금액은 `MoneyTextStyle.hero`.
   - `PickerRow`/`InputRow` 를 `MbListItem` 기반으로: 앞 아이콘, 라벨, 값, 끝 chevron.
   - 오류를 해당 칸 아래 supporting text 로.
   - 파일을 `EntryScreen` / `EntryPickers` / `EntryKeypad` / `EntrySplit` 로 쪼개 미리보기를 붙일 수 있게.
3. **통계(카테고리 탭, 카테고리 상세)** — 카테고리 줄 앞에 아바타, 비율 막대 색은 카테고리 팔레트, 상세 상단에 기간 합계 hero.
4. **검색** — `SearchBar`(M3) 로 교체 검토, 필터 바는 칩 줄 공통 부품으로.
5. **예산** — 게이지 확장 색, 초과 시 `budgetOver` + 아이콘(색만으로 알리지 않기).
6. **자산 관리** — 카드형 목록(자산 그룹 = Outlined card, 안쪽 줄 = `MbListItem`), 한도·실적 게이지 통일.
7. **카테고리 관리 / 고정 지출 / 가계부 관리 / 백업** — 관리 화면 공통 틀(TopAppBar + 목록 + 빈 상태 + FAB 또는 추가 줄)로 맞춤.

## 7. 움직임·접근성·마무리
- 움직임: 기간 전환 슬라이드, 나눈 결제 줄 `animateContentSize`, 게이지·요약 숫자 값 변화 `animate*AsState`. M3 motion 의 짧은 duration(200~300ms) 범위만.
- 접근성: 터치 영역 48dp, 금액 줄 전체를 하나의 semantics 로 묶어 "점심, 식비, 지출 12,000원" 으로 읽히게, 글자 크기 200% 에서 금액이 잘리지 않게(줄바꿈 대신 오른쪽 열 폭 확보).
- 좁은 화면(320dp)·다크 모드·동적 색상 켬/끔 네 조합을 미리보기로 확인.

## 8. 검증
- 모든 `designsystem` 부품과 화면 주요 상태(빈 상태, 데이터 있음, 선택 모드)에 `@ThemePreviews`.
- 선택: Roborazzi 같은 JVM 스크린샷 테스트를 CI(`ci.yml` 단위 테스트 단계)에 붙여, 이후 바뀐 화면을 사진 비교로 확인.
- 단계마다 기존 단위 테스트·마이그레이션 테스트가 그대로 통과하는지 확인(로직은 안 바뀌어야 정상).

## 9. 진행 순서 (커밋 단위)

| # | 작업 | 화면 변화 |
|---|---|---|
| 1 | `designsystem` 패키지 만들고 theme 파일 이동, `ThemePreviews` 추가 | 없음 |
| 2 | 색 전체 역할·확장 색·동적 색상 설정 토글 | 색 전체 |
| 3 | 글자·모양·간격 토큰 | 글자·모서리 |
| 4 | 공통 부품(표 4) + 미리보기 | 없음(아직 안 씀) |
| 5 | 내비게이션 바 (단계 5 결정 후) | 구조 |
| 6~12 | 화면별 이전 (단계 6 순서) | 화면 하나씩 |
| 13 | 움직임·접근성 다듬기 | 세부 |
| 14 | (선택) 스크린샷 테스트 | 없음 |

1~4 는 차례대로 해야 하고, 6~12 는 서로 다른 파일이라 나눠서 해도 된다.

## 정한 것
1. 동적 색상: 기본 끄기, 설정에서 켤 수 있음
2. 내비게이션: 하단 바 4탭(내역 / 통계 / 자산 / 더보기)
3. 카테고리 아바타: 하지 않는다. 내역 줄 앞의 색 점은 그대로 두고 줄 높이·여백만 지침에 맞춘다

## 진행 결과 (2026-11-29, `ui-redesign` 브랜치)

| 커밋 | 내용 |
|---|---|
| 1 | `ui/designsystem/{theme,component,preview}` 로 이동, `@ThemePreviews` |
| 2·3 | 색 전체 역할, `LedgerColors`(수입·지출·이체), 글자 15단계 + 금액 글자, Shapes, Spacing, 동적 색상 기본 끔 |
| 4 | 공통 부품: `MoneyText`, `SummaryCard`, `MbTopAppBar`, `EmptyState`, `SectionHeader`/`SectionLabel`, `ListDivider`, `SheetTitle`, `ConfirmDialog`/`NoticeDialog` |
| 5 | 하단 바(내역 / 통계 / 자산 / 더보기), 더보기 화면과 배경화면 색 토글 |
| 6 | 모든 화면을 토큰·공통 부품으로 |
| 7 | 막대 길이 애니메이션, 기간 제목 슬라이드, 선택 줄 배경 전환 |

화면 코드(designsystem 밖)의 직접 지정 수: `.dp` 509 → 117(대부분 점·막대·아이콘 크기), `fontWeight =` 51 → 15(선택 상태 굵기 등 의도된 것), 표면색 투명도 14 → 7(모두 카테고리 색을 옅게 까는 곳), `RoundedCornerShape` 18 → 1(막대 위쪽만 둥근 모양).

하지 않은 것:
- `MbIcons` 아이콘 모음 — 아이콘을 쓰는 곳이 적어 모을 이득이 작았다
- `EntryScreen` 파일 쪼개기, `MbTextField` 래퍼 — 동작을 건드릴 위험에 비해 화면 변화가 없다. 다음에 입력 화면을 고칠 때 함께
- 검색창을 M3 `SearchBar` 로 바꾸기, 날짜 머리글 고정(stickyHeader)
- 카테고리·자산 관리의 상단 바는 제목 자리에 색 점과 하위 이름이 들어가 `MbTopAppBar` 로 옮기지 않았다
- 스크린샷 테스트(Roborazzi)
- 기기 확인은 라이트 모드에서 내역·월별·통계·카테고리 상세·자산·더보기·입력·예산·고정 지출을 봤다. 다크 모드·큰 글자는 미리보기로만 확인할 수 있다
