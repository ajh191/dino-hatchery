# v1 출시 체크리스트 (Google Play)

2026-12-10 grill 세션에서 정한 결정과 v1 출시 전에 할 일을 모은 문서다. 끝낸 항목은 `[x]` 로 바꾸고, 날짜나 메모를 옆에 적는다.

## 정한 것

| # | 결정 | 이유 |
|---|---|---|
| R-1 | 최종 목표는 **Google Play 출시**. **v1은 게스트 전용**: Google 로그인·시작 화면·닉네임은 숨기고, v1 빌드에는 Firebase 를 넣지 않는다. | 로그인은 부모 확인 단계, 계정 삭제(앱 안 + 웹), Firebase Auth 가 저장하는 이메일 신고까지 필요해서 심사 위험이 가장 크다. 게스트 전용이면 데이터 보안 양식이 "수집 없음"이 된다. |
| R-2 | Play 개발자 계정은 **개인 계정**으로 만든다. | — |
| R-3 | **v1 기능 동결.** 이제부터는 이 문서의 할 일, 버그, 플레이 테스트 결과만 작업한다. 새 아이디어는 아래 "v1.1 목록"에 적기만 한다. | 출시 준비로 일의 종류를 바꿀 때다. |
| R-4 | **전설 알 10,000탭 유지.** | v1.1에서 희귀와 전설 사이에 새 등급이 들어온다. 탭 수는 나중에 낮추기(선물)가 올리기보다 쉽다. |
| R-5 | **개발자용 이메일을 새로 만든다.** 개인정보처리방침은 **정책 페이지만 담은 별도 공개 저장소의 GitHub Pages** 에 둔다. | 스토어에는 연락처 이메일이 공개된다. 이 저장소는 비공개라 무료 요금제로는 Pages 를 쓸 수 없다. |
| R-6 | 게임 시작 때 넘기는 튜토리얼은 만들지 않는다. 글자 대신 **손가락 아이콘 안내 2개**(처음 보는 알, 첫 러닝의 첫 장애물)만 넣고, 아이가 한 번 해내면 사라진다. | 대상 아이(5~7세)는 글을 못 읽을 수 있고, 어디서 막히는지는 플레이 테스트로 확인한다. |
| R-7 | 크래시는 **Play Console Android vitals** 로만 본다. Crashlytics 등 SDK 는 넣지 않는다. | SDK 를 넣으면 R-1 의 "수집 없음"이 깨진다. |

## 할 일

### 코드

- [x] **release 빌드 확인** (2026-12-10, 에뮬레이터 API 37, debug 키로 서명): 빌드·R8·lintVital 통과, 아래 "release 빌드 확인 목록" 1~7 통과. 결과는 아래 "release 빌드 확인 결과".
- [x] 탐험 완료 알림 문구 고치기 (2026-12-10, D-321): "탐험 탭에서 받아 보세요!"
- [x] 로그인·시작 화면·닉네임 숨기기 + v1 빌드에서 Firebase 의존성 빼기 (2026-12-10, R-1 → D-320). `gradle.properties` 의 `dinohatchery.cloudSave=false`. release APK 13.6MB → 9.1MB, Firebase·GMS 없음. 처음 실행하면 바로 부화장, 기기에 Firebase 파일이 생기지 않는다.
- [ ] 실제 휴대폰에서 release 빌드 콜드 스타트 시간 재기 (에뮬레이터: 설치 직후 11.2초, 두 번째 4.9초. 에뮬레이터가 느린 탓일 수 있다)
- [x] 손가락 안내 2개 (R-6, D-322) — 플레이 테스트에서 아이가 손가락을 보고 누르는지, 러닝 안내 시점(0.8초 전)이 맞는지 볼 것
- [x] release 서명 설정과 versionCode 올리는 규칙 (2026-12-10, D-323): 아래 "release 서명과 버전". 업로드 키 만들기는 직접 한다(코드 밖 할 일).
- [x] 개인정보처리방침 문구 초안 (2026-12-10, D-324): `docs/privacy-policy/index.md`(한국어 + 영어 요약). `{개발자 이름}`·`{연락 이메일}`·`{시행일}` 세 곳은 비워 두었다.
- [ ] `strings.xml` 의 `app_info_privacy_value` 에 방침 주소 넣기 (Pages 주소가 생긴 뒤. 그 전에는 `bundleRelease` 가 멈춘다, D-324)
- [x] 개인정보처리방침·설정 5.2 문구에서 로그인·닉네임 이야기 빼기 (2026-12-10, D-320): 게스트 빌드는 5.2 계정 관리를 그리지 않고 5.3 안내는 `app_info_privacy_body_guest`

### 코드 밖

- [ ] 개발자용 이메일 만들기 (R-5)
- [ ] 업로드 키 만들고 `keystore.properties` 채우기 + 키·비밀번호를 저장소 밖 두 곳에 백업하기 (아래 "release 서명과 버전")
- [ ] Play 개발자 계정(개인) 만들기: 신원 확인에 며칠 걸릴 수 있어서 먼저 시작한다 (R-2)
- [ ] 정책 페이지용 공개 저장소 + GitHub Pages (개인 GitHub 사용자 이름을 주소에 남기기 싫으면 새 이메일로 GitHub 계정도 따로 만든다). `docs/privacy-policy/index.md` 의 빈칸을 채워 그 저장소 맨 위에 `index.md` 로 올리고, 설정 → Pages 에서 main 브랜치를 켠다.
- [ ] 비공개 테스트: 테스터 12명 이상 × 14일 이상 (어른 누구나 가능. 개인 계정의 출시 조건이니 Play Console 에서 현재 기준을 확인한다)
- [ ] 아이 플레이 테스트: 나이가 다른 아이 2~3명, 설명 없이 15분 지켜보고 막힌 곳·지루해한 곳·물어본 말만 적는다
- [ ] 스토어 등록 정보: 스크린샷, 그래픽 이미지(1024×500), 짧은 설명·긴 설명, 아이콘(`docs/store/icon_512.png`)
- [ ] Play Console 설문: 콘텐츠 등급, 대상 연령, 데이터 보안("수집 없음"), 가족 정책
  - 데이터 보안 답변 초안(D-324): 사용자 데이터를 수집하거나 공유하나요? → **아니요**. 근거: 게스트 release 의 매니페스트에 `INTERNET` 권한이 없다(2026-12-10 확인: 알림·진동·부팅 완료·WAKE_LOCK·FOREGROUND_SERVICE·ACCESS_NETWORK_STATE 뿐, 뒤의 넷은 WorkManager 가 넣음). Android 자동 백업(사용자 Google 계정에 저장)을 "수집" 에서 빼도 되는지는 설문을 채울 때 Play Console 도움말의 데이터 보안 안내에서 확인한다. 광고 ID 사용: 아니요. 개인정보처리방침 주소: Pages 주소.
  - 업데이트에 `INTERNET` 권한이나 새 SDK 가 들어오면 이 답과 방침을 다시 본다(`merged_manifests/release` 의 `uses-permission` 확인).

## release 서명과 버전 (D-323)

### 업로드 키 (한 번만)

Play 앱 서명(Play App Signing)을 쓴다. 기기에 설치되는 앱은 Google 이 가진 **앱 서명 키**로 서명되고, 우리는 **업로드 키**로 서명한 AAB 를 올린다.

1. 키 만들기: Android Studio 의 jbr 에 있는 keytool 을 쓴다. 비밀번호는 직접 정하고, 키 파일은 저장소 밖에 둔다.
   ```
   "C:/Program Files/Android/Android Studio/jbr/bin/keytool" -genkeypair -v -keystore C:/Users/<사용자>/keys/dino-hatchery-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
   ```
   이름(CN)·조직은 무엇을 적어도 되고 앱에는 보이지 않는다. 다만 인증서 정보는 APK 를 풀어 보면 누구나 볼 수 있으므로, 실명·주소를 적기 싫으면 비워 둔다.
2. 저장소 맨 위에서 `keystore.properties.example` 을 `keystore.properties` 로 복사하고 경로·비밀번호를 채운다. 이 파일과 `*.jks`, `*.keystore` 는 `.gitignore` 에 있다.
3. **백업:** `.jks` 파일과 비밀번호를 저장소 밖 두 곳(예: 비밀번호 관리자 + 개인 클라우드)에 둔다. 업로드 키를 잃으면 Play Console 에서 재설정을 요청할 수 있지만 며칠 걸리고 그동안 업데이트를 못 올린다.
4. 확인: `./gradlew :app:signingReport` 의 `Variant: release` 가 `Config: upload` 이면 된다.

`keystore.properties` 가 없으면 release 는 서명 없이 만들어진다(`app-release-unsigned.apk`). 키가 없는 컴퓨터에서도 빌드·테스트는 되고, 기기 테스트는 지금처럼 debug 키로 따로 서명한다.

### Play 에 올릴 파일

- `./gradlew :app:bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`(업로드 키로 서명됨).
- 올리기 전에 `gradle.properties` 의 `dinohatchery.cloudSave=false` 인지 확인한다(v1 은 게스트 전용, R-1).

### versionCode · versionName 규칙

- `versionCode`(`app/build.gradle.kts`): Play 에 올릴 때마다(내부·비공개 테스트 포함) **1 올린다**. 한 번 올린 번호는 다시 쓸 수 없다. 처음 올리는 v1 은 1.
- `versionName`: 사람이 보는 이름(설정 5.3 앱 정보). 기능을 더한 업데이트는 `1.1`, 고치기만 한 업데이트는 `1.0.1`. 같은 이름으로 테스트 빌드를 여러 번 올려도 된다(versionCode 만 다르면 된다).
- 올린 뒤 바꾼 번호를 커밋하고 `v<versionName>-<versionCode>` 태그를 단다(예: `v1.0-1`) → 어떤 코드가 올라갔는지 찾을 수 있다.

## release 빌드 확인 목록

업데이트를 낼 때마다 release 빌드로 다시 확인한다.

1. 앱 데이터를 지우고 처음 실행 → 새 사용자 초기 상태(골드 1,000 · 다이아 50 · 벨로키랍토르 · 알 2개)
2. 알 부화 → 부화 결과 팝업 → 도감 등록(공룡 이름·상식이 보이면 `dinosaurs.json` 파싱 정상)
3. 도감 상세에서 울음소리, 퀴즈 1문제
4. 공룡 러닝 1판(능력 버튼 포함, `abilities.json`), 운석 부수기 1판
5. 상점에서 알 구매, 자동 망치 사용 → 부화 알림
6. 탐험 보내기 → 끝났을 때 알림 (WorkManager 워커)
7. 강제 종료 후 다시 실행 → 기록이 그대로인지
8. BGM · 효과음 · 진동이 모두 나는지

### release 빌드 확인 결과 (2026-12-10)

- R8 은 `packageScope`(`androidx.**`, `kotlin.**`, `kotlinx.**`) 안만 줄이고 이름을 바꾼다. 앱 코드(`com.dinohatchery`)와 Firebase 는 그대로라 위험이 작다. APK 13.6MB.
- 확인된 것: 새 사용자 초기 상태, 알 부화와 `dinosaurs.json`, 도감 상세, 러닝과 `abilities.json`, 운석, 상점 구매, 자동 망치 오프라인 진행, Hilt 워커(`HatchReadyWorker`, `ExpeditionDoneWorker`), 시계 변경 뒤 다시 예약(`TimeChangeReceiver`), 탐험 완료 알림, 강제 종료 뒤 복원, 퀴즈.
- 소리: `res/raw` 의 `.ogg` 112개가 모두 APK 에 있고 `raw/*` 이름도 남아 있다(`keep.xml`). 귀로 듣는 확인은 하지 않았다(8번은 휴대폰에서).
- **버그(v1.1 로그인용):** `default_web_client_id` 문자열이 리소스 축소로 release APK 에서 빠진다. `GoogleIdTokenRequester` 가 이름(getIdentifier)으로 찾으므로 release 에서는 Google 로그인이 늘 실패한다. 로그인을 다시 켤 때 `keep.xml` 에 `@string/default_web_client_id` 를 더하거나 `R.string` 으로 바로 참조한다.
- 알림 권한 창은 자동 망치를 쓴 순간 요청됐고, 에뮬레이터에서 뜨는 데 약 4.5초 걸렸다(앱 문제 아님).

## v1.1 목록 (동결 중에는 적기만 한다)

- 희귀와 전설 사이의 새 등급 알 (영웅 등). DB 마이그레이션 7 → 8 은 `MigrationTestHelper` 테스트를 꼭 함께 쓴다 (게스트 전용이라 기기 DB 가 유일한 사본이다).
- 공룡 추가 (1마리 = 도트 스프라이트, 도감 정보와 사실 확인, 울음소리, 러닝 능력, 퀴즈, 호감도 상식)
- Google 로그인 + 클라우드 저장 다시 켜기(`dinohatchery.cloudSave=true`, D-320): 부모 확인 단계, 계정 삭제(앱 안 + 웹), Firebase Auth 가 저장하는 이메일까지 데이터 보안 신고, `default_web_client_id` 보존(`keep.xml`)
- 탭 수 다시 보기 (전설 10,000, 새 등급 포함)
