# 칸지모리 퀴즈

히라가나를 익힌 한국어 학습자를 위한 Android 한자 연습 앱입니다. 31자를 여섯 과정으로 나누고 글자마다 대표 음독·훈독 단어와 문장 완성 문제를 담았습니다.

## 첫 번째 과정

홈에서 **사람과 나무**를 시작합니다. 休와 体의 오른쪽을 비교하고, 木·林·森에 들어가는 나무를 세어 보세요. 연상법은 기억을 돕기 위한 창작 설명입니다.

- 학습 카드를 넘기거나 바로 퀴즈를 시작합니다. 첫 과정은 5자와 8문제입니다.
- 뜻과 한자, 음독과 훈독 단어, 발음 조립, 문장 완성 문제를 자동 채점합니다. 히라가나를 잘못 골랐다면 채운 칸을 눌러 지울 수 있습니다.
- 결과 화면에서 틀린 문제만 다시 풉니다. 정답을 맞히면 해당 문제가 오답노트에서 사라집니다.
- 도감은 한자와 한국어 뜻, 가나로 검색합니다. 일본어 발음은 기기의 일본어 TTS를 사용합니다.

## 기록과 복습

오늘의 기록에는 공부하거나 문제를 푼 한자의 수와 모든 채점 시도가 들어갑니다. 유형별 정답률은 누적 기록입니다. 틀린 문제는 바로 복습할 수 있고, 맞힌 문제는 1·3·7·14·30·60일 간격으로 돌아옵니다. 복습일 전 정답은 단계를 올리지 않습니다.

현재 기기의 앱 데이터에만 기록을 저장합니다. 디버그 설치 ID는 `dev.kanjimori.quiz`입니다. 기존 `dev.kanjimori`와 함께 설치할 수 있으며 이전 앱 기록은 옮기지 않습니다.

## 빌드

JDK 17, Gradle 8.13, Android SDK 36를 사용합니다. 최소 Android 버전은 8.0입니다.

```sh
gradle :core:domain:test :app:testDebugUnitTest :app:assembleDebug
```

테스트는 전체 문항의 정답 유일성, 중복된 가나 타일, 과정별 문제 구성과 복습일 경계를 확인합니다. [학습 자료](app/src/main/res/raw/lessons.txt)에는 각 한자의 대표 읽기만 수록했습니다.

## 구조와 데이터 흐름

| 모듈 | 책임 |
| --- | --- |
| `:app` | Hilt 의존성 조립, ViewModel, Navigation 3, 음성 합성 |
| `:feature:home`, `:feature:study`, `:feature:quiz`, `:feature:dictionary`, `:feature:statistics` | 학습 상태를 표시하고 사용자 입력 전달 |
| `:core:designsystem` | 공용 Compose 컴포넌트, 색상, 문구 |
| `:core:domain`, `:core:model` | JVM에서 동작하는 문항 생성, 채점, 복습 일정, 상태 모델 |
| `:core:data` | 학습 자료 로딩, Room, DataStore, 이전 기록 가져오기 |
| `:core:testing`, `:benchmark` | 테스트용 저장소, 시작 시간 측정과 프로필 생성 |

정답을 누르면 ViewModel이 입력을 순서대로 처리합니다. 도메인의 `reduce`는 현재 문항과 답안 수를 대조해 같은 위치의 중복 제출을 무시합니다. 저장이 끝나면 `StudyStore`의 StateFlow가 새 상태를 전달합니다. 화면 이동과 스크롤 위치는 Compose가 관리합니다.

기존 퀴즈 앱과 패키지명 및 서명이 같으면 첫 실행 때 `quiz-v1`을 읽습니다. Room에 스냅샷이 있으면 다시 가져오지 않습니다. 오답, 복습일, 답안, 보기 순서를 결정하는 시드와 통계는 한 번에 저장합니다. 마지막 탭은 DataStore로 관리합니다. 현재는 매번 전체 기록을 직렬화하므로 학습 데이터가 커지면 일별 통계와 문항 기록을 테이블로 분리할 수 있습니다.

## 검증

GitHub Actions의 Android 워크플로는 푸시 시 단위 테스트와 빌드를 실행하고 디버그 APK 및 테스트 보고서를 보관합니다. 수동 실행에서는 초기 상태의 에뮬레이터에서 첫 문제 채점 후 화면 재생성도 확인합니다. CI의 디버그 서명 키가 달라질 수 있으므로 학습 기록을 유지하려면 동일한 키로 업데이트하세요.

성능 검증에는 API 28 이상 실기기를 연결합니다. 첫 학습을 여는 시나리오는 학습 이력이 없는 테스트 기기를 기준으로 합니다.

```sh
gradle :app:generateReleaseBaselineProfile
gradle :benchmark:connectedBenchmarkReleaseAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=dev.kanjimori.benchmark.Startup
```

프로필 생성 후 결과 파일을 검토합니다. 시작 시간 테스트는 사전 컴파일을 끈 상태로 콜드 스타트를 5회 측정합니다. 프로필 적용 효과를 비교하려면 같은 기기에서 프로필을 포함한 빌드와 부분 컴파일 조건도 측정해야 합니다.
