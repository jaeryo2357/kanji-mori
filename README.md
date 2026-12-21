# 칸지모리 퀴즈

히라가나를 익힌 한국어 학습자를 위한 상용한자 2,136자 연습 앱입니다. 학습 탭에서 N5부터 N1까지 권장 단계를 고릅니다. 급수는 JLPT 공식 출제 범위가 아닙니다.

## 단어의 고저 악센트

학습 카드와 도감에서 화살표가 있는 예시 단어를 누르면 발음 상세가 열립니다. 길게 누르면 손을 뗄 때까지 높낮이를 미리 볼 수 있습니다. 스피커 버튼은 바로 발음을 재생합니다. 점 하나가 한 박자이며 숫자는 높이가 떨어지기 직전의 박자입니다. 0은 어휘적인 하강이 없습니다. 명사는 が를 붙여 비교할 수 있습니다. 복수 패턴이 있으면 다른 높이 버튼으로 전환합니다. 기록 탭에서 필요할 때만 표시(기본), 항상 표시, 끄기 중 선택하고 箸・橋・端을 비교할 수 있습니다. 기기 음성과 일치한다고 보장하지 않으며 지역·문맥에 따라 실제 발화가 달라집니다.

[UniDic 2.1.2](https://github.com/polm/unidic-lite) 어휘 자료에서 표기와 읽기가 일치하는 기본형을 추출했습니다. 예시 2,581개 중 2,299개에 표시하며 서로 다른 표기·읽기 조합 기준으로는 2,381개 중 2,126개입니다. 동형어의 뜻을 일일이 감수한 자료는 아닙니다. 미확인 단어는 원래 읽기만 표시합니다. 자료나 표기가 바뀌면 저장소에서 `generate_pitch.py`를 다시 실행하세요. 앱은 오프라인에서 동작합니다.

Copyright (c) 2011-2013, The UniDic Consortium. [BSD 고지 전문과 추출 자료](app/src/main/res/raw/pitches.txt)는 앱에도 포함되며 발음 비교 창에서 확인할 수 있습니다.

## 부수로 연결해서 외우기

- 도감 상단의 **부수 도감**에서 2,136자를 사전 부수 198개로 살펴봅니다. 핵심 50개에는 한글 이름과 기억 단서를 붙였습니다. 부수는 사전 분류이며 모양을 나눈 조각이나 암기용 설명이 실제 어원과 항상 일치하지는 않습니다.
- 같은 부수의 한자를 세 글자 만나면 학습 화면과 도감에서 공통점을 확인할 수 있습니다. 글자 73개에는 누를 수 있는 조각을, 8개 글자군에는 공통 음독을 표시합니다.
- 부수 찾기, 한자 조합, 같은 음독 찾기는 한 번에 최대 5문제입니다. 부수 오답은 별도 보관하며 학습일과 전체 정답 수에 반영합니다. 기존 한자 퀴즈와 복습 일정은 유지합니다. 부수 퀴즈를 나가면 해당 라운드는 종료됩니다.
- 부수 트로피 5개는 기존 트로피 화면과 부수 도감에 표시됩니다. 도감의 발견 수는 접한 글자 기준이고, 부수 마스터는 핵심 부수마다 서로 다른 세 글자를 맞혀야 합니다. 기존 백업은 그대로 읽습니다. 새 부수 이력이 담긴 파일은 이 기능이 포함된 버전에서 복원하세요.

## 급수별 학습

| 권장 단계 | 한자 | 과정 |
|---|---:|---:|
| N5 | 93 | 17 |
| N4 | 164 | 28 |
| N3 | 385 | 65 |
| N2 | 396 | 66 |
| N1 | 1,098 | 183 |

- 기존 89자와 16개 과정은 학습 이력을 위해 순서와 문항 ID를 유지합니다. 다른 단계로 분류되던 입문 글자도 이 범위에서는 N5에 둡니다.
- 각 단계에서 한자별로 한 번이라도 맞히면 달성률이 오릅니다. 모두 맞힌 급수에는 트로피가 표시됩니다. 복습일의 숙달 기록은 별도로 계산합니다.
- 급수별 모의고사는 한자 20자를 뽑아 뜻, 글자, 단어 읽기, 빈칸, 발음 조립을 연습합니다. 실제 JLPT 점수 예측 기능은 없습니다. 누적 복습은 선택한 단계와 그보다 쉬운 단계의 학습 이력에서 최대 20자를 뽑습니다.
- 추가 2,047자에는 한국어 핵심 뜻과 대표 단어 한 개의 읽기·풀이, 사전 읽기, 부수, 획수, 연상 단서를 넣었습니다. 가능한 경우 다른 단어의 읽기도 표시합니다. 빈칸은 단어 속 한자를 찾는 형식입니다. 부수별 공통 연상 장면과 개별 연상법은 창작이며 어원 설명이 아닙니다. 한국어 뜻과 일본어 예시는 전문 감수 전입니다.

### 자료와 라이선스

추가한 학습 데이터는 [OpenJLPT](https://github.com/evanclan/OpenJLPT)의 한자와 단어 자료에서 상용한자를 선별하고 한국어 풀이, 예시, 연상 단서와 학습 분류를 수정·추가한 파생 자료입니다. 해당 파생 데이터는 [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)으로 배포합니다. [OpenJLPT 기여자와 원자료 고지](https://github.com/evanclan/OpenJLPT/blob/main/NOTICE.md), [Jonathan Waller의 JLPT 목록](https://www.tanos.co.uk/jlpt/), [EDRDG](https://www.edrdg.org/edrdg/licence.html)의 JMdict와 KANJIDIC2를 사용합니다. 기존 입문 자료는 [JLPT Sensei N5 목록](https://jlptsensei.com/jlpt-n5-kanji-list/)의 80자와 연습용 9자를 포함합니다.

## 첫 번째 과정

홈에서 **사람과 나무**를 시작합니다. 休와 体의 오른쪽을 비교하고, 木·林·森에 들어가는 나무를 세어 보세요. 연상법은 기억을 돕기 위한 창작 설명입니다.

- 학습 카드를 넘기거나 바로 퀴즈를 시작합니다. 첫 과정은 5자와 8문제입니다.
- 뜻과 한자, 음독과 훈독 단어, 발음 조립, 문장 완성 문제를 자동 채점합니다. 히라가나를 잘못 골랐다면 채운 칸을 눌러 지울 수 있습니다.
- 결과 화면에서 틀린 문제만 다시 풉니다. 정답을 맞히면 해당 문제가 오답노트에서 사라집니다.
- 도감은 한자와 한국어 뜻, 가나로 검색합니다. 일본어 발음은 기기의 일본어 TTS를 사용합니다.

## 매번 달라지는 퀴즈

- 각 과정에서 모든 글자를 한 번 이상 다루고 세 문제를 더 풉니다. 같은 과정의 직전 문제 조합을 피하고 한자·유형별 정답률과 최근 오답을 반영합니다. 처음 보는 유형에는 중간 가중치를 줍니다.
- 기존 89자는 글자마다 단어 6개와 문장 3개를 제공합니다. 발음 조립과 읽기 문제는 예시 단어를 바꿔 냅니다. 추가 읽기에는 활용형과 고유명사가 포함됩니다.
- 학습 탭의 무한 퀴즈에는 카드를 열거나 문제를 푼 글자만 등장합니다. 틀린 문항은 다른 세 문제 후 같은 예시로 다시 나옵니다. 닫으면 이어 풀 수 있고 종료하면 점수, 최장 연속 정답, 아직 틀린 문제를 확인할 수 있습니다.
- 세션은 예시 번호와 보기 시드를 저장하며 복습 주기는 기존 한자·유형 ID를 유지합니다. 유형별 세부 정답률과 연속 기록은 이번 버전부터 쌓입니다.

## 기록과 복습

오늘의 기록에는 공부하거나 문제를 푼 한자의 수와 모든 채점 시도가 들어갑니다. 유형별 정답률은 누적 기록입니다. 틀린 문제는 바로 복습할 수 있고, 맞힌 문제는 문항별 복습 이력에 따라 다시 등장합니다. 복습일 전 정답은 단계를 올리지 않습니다.

### 기억을 확인하는 방법

- 모든 퀴즈는 터치로 풉니다. 발음 조립에서는 화면의 가나 타일을 순서대로 고릅니다. 이전 버전의 키보드 문제와 오답은 발음 조립으로 이어집니다. 도감 상세 화면에서는 한 글자씩 연습할 수 있습니다.
- 닮은 한자 훈련은 최근에 틀린 문제가 포함된 묶음을 우선합니다. 도감의 분수는 해당 글자의 출제 유형 중 복습일에 다시 맞혀 연속 두 단계 이상 도달한 유형 수입니다. 오답이면 해당 유형의 단계가 초기화됩니다.
- [FSRS 4.5](https://github.com/open-spaced-repetition/awesome-fsrs/wiki/The-Algorithm)의 기본 계수와 목표 기억 유지율 90%를 사용합니다. 오답은 Again, 정답은 Good으로 처리합니다. 오답은 당일 재시도하고 바로 고치면 다음 날 다시 확인합니다. 개인별 계수 학습은 하지 않습니다. 구버전의 복습일은 보존하고 첫 복습 때 기존 단계로 안정성을 추정합니다.
- 자료의 설명은 창작 연상법이며 부수나 어원의 학술적 풀이가 아닙니다. 일상적인 훈독 예시를 넣기 어려운 경우 추가 읽기를 제공합니다.

현재 기기의 앱 데이터에만 기록을 저장합니다. GitHub Actions의 미리보기 앱은 `dev.kanjimori.preview`로 별도 설치하며 기존 기록은 공유되지 않습니다. 로컬 디버그 설치 ID는 `dev.kanjimori.quiz`입니다. 기존 `dev.kanjimori`와 함께 설치할 수 있으며 이전 앱 기록은 옮기지 않습니다.

## 학습 기록 옮기기

기록 탭 아래에서 **기록 내보내기**로 JSON을 저장하고 **기록 불러오기**로 파일을 선택합니다. 학습한 날짜 수와 마지막 학습일, 풀이 수, 오답 수를 비교한 뒤 복원합니다. 현재 기록 전체를 바꾸며 여러 기록을 합치지 않습니다. 기존 기록이 있으면 **복원 직전 기록 보기**로 한 단계 되돌릴 수 있습니다. 기기에서 앱을 지우면 이 사본도 사라집니다. 알림 설정은 이전하지 않습니다.

이전 테스트 앱에 내보내기 기능이 없다면 PC에서 Python 3.9 이상과 Android SDK Platform-Tools를 준비합니다. USB 디버깅을 허용한 기기 한 대를 연결한 후 퀴즈를 마치고 홈으로 돌아가 저장이 끝날 때까지 기다리세요. `python move.py --backup-only`를 실행하면 구버전 디버그 앱을 종료하고 Room DB와 WAL의 사본에서 기록을 꺼냅니다. PC 홈의 KanjiMoriBackups와 폰 다운로드 폴더에 앱별로 JSON이 저장됩니다. DB가 없는 초기 버전이나 디버그 접근이 안 되는 앱은 건너뜁니다. 휴대폰에서 복원을 확인하기 전에는 기존 앱을 지우지 마세요. JSON은 암호화되지 않으니 보관에 주의하세요.

**PC에서 직접 서명하는 방법**도 있습니다. Android 워크플로 수동 실행이 성공하면 unsigned-personal 아티팩트의 unsigned.apk를 내려받아 move.py와 같은 폴더에 둡니다. 신뢰하는 빌드인지 확인한 다음 SHA-256 지문만 소문자로 sha256.txt에 저장합니다. JDK 17과 Android SDK Build-Tools가 설치된 PC에서 `python move.py`로 백업과 설치를 함께 하거나 `python move.py --install-only`로 서명과 설치만 실행합니다. 키는 아래 절차와 같은 홈 디렉터리의 kanji-personal.jks를 사용하며, 없으면 최초 설치 시 생성합니다. 이 키는 개인 테스트용입니다. 파일을 별도로 백업하고 커밋하지 마세요.

## 개인 테스트 APK 업데이트

최초 한 번만 `dev.kanjimori.personal`을 새로 설치합니다. 이전 미리보기의 기록은 자동으로 옮겨지지 않으므로 기존 앱을 지우지 마세요. 이후 같은 인증서로 서명한 `kanji-mori-update-번호`의 `KanjiMori.apk`를 열어 업데이트합니다. 일반 CI의 `kanji-mori-debug`는 호환되지 않습니다.

### 최초 설정

개인 PC에서 JDK 17과 GitHub CLI를 준비하고 `gh auth status`로 개인 계정을 확인합니다. 아래 PowerShell은 개인 테스트 전용 키를 홈 디렉터리에 만들고 저장소에 등록합니다. 표준 디버그 암호를 사용하므로 키 파일 자체를 비밀로 관리하고 안전한 곳에 백업하세요. 출시 키를 사용하거나 키 내용을 채팅이나 저장소에 붙여 넣지 마세요.

```powershell
$repo = "jaeryo2357/kanji-mori"
$key = Join-Path $HOME "kanji-personal.jks"
if (!(Test-Path $key)) {
    keytool -genkeypair -storetype JKS -keystore $key -storepass android -keypass android -alias kanji -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=KanjiMori Personal"
    if ($LASTEXITCODE) { throw "keytool failed" }
}
$cert = keytool -list -v -keystore $key -storepass android -alias kanji
if ($LASTEXITCODE -or !(($cert -join " ") -match 'SHA256:\s*([0-9A-Fa-f:]{95})')) { throw "Check certificate" }
$sha = $Matches[1].Replace(":", "").ToLowerInvariant()
$old = gh variable get KANJI_PERSONAL_SHA256 -R $repo 2>$null
if ($old -and $old -ne $sha) { throw "Restore the original key from backup" }
if (!$old) {
    gh variable set KANJI_PERSONAL_SHA256 -R $repo --body $sha
    if ($LASTEXITCODE) { throw "Check repository access" }
}
[Convert]::ToBase64String([IO.File]::ReadAllBytes($key)) | gh secret set KANJI_PERSONAL_KEYSTORE -R $repo
if ($LASTEXITCODE) { throw "Check secret access" }
```

### 이후 APK 전달

GitHub Actions → Android → Run workflow에서 `main`을 선택하고 `personal`을 켜서 새 실행을 시작합니다. 빌드와 에뮬레이터 테스트 후 별도 작업에서 서명합니다. 키가 없거나 지문이 다르면 업데이트 APK를 배포하지 않습니다. 버전 코드는 이 워크플로의 실행 번호이며 재실행은 같은 번호를 씁니다. 같은 ID와 키를 계속 유지하고 앱을 삭제하거나 저장 공간을 초기화하지 마세요.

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
