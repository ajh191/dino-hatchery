# Firebase 설정 (FN-SYS-003 로그인 · FN-SYS-004 클라우드 저장)

> **v1 은 게스트 전용이다(D-320, `docs/RELEASE_CHECKLIST.md` R-1).** `gradle.properties` 의 `dinohatchery.cloudSave=false` 가 기본값이라
> json 이 있어도 Firebase 가 빌드에 들어가지 않는다. 이 문서의 설정을 쓰려면 `dinohatchery.cloudSave=true` 로 바꾸거나
> 한 번만 `./gradlew -Pdinohatchery.cloudSave=true assembleDebug` 로 빌드한다(Android Studio 는 gradle.properties 값을 바꾼 뒤 Sync).

Google 로그인과 클라우드 저장을 켜려면 Firebase 콘솔에서 아래 순서대로 한 번만 설정하면 된다.
**코드는 고칠 필요가 없다.** 클라우드 빌드(`dinohatchery.cloudSave=true`)에서 `app/google-services.json` 파일을 넣고 다시 빌드하면 로그인이 켜진다.

- 파일이 없어도 앱은 빌드되고, 게스트로 모든 게임을 할 수 있다. 그때 [Google로 로그인] 을 누르면
  "지금은 로그인할 수 없어요. 게스트로 먼저 놀아 볼까요?" 안내만 나온다(D-163).
- 앱이 쓰는 Firebase 기능은 **Authentication(Google)** 과 **Cloud Firestore** 두 가지뿐이다.
  Google 애널리틱스·광고 등 다른 기능은 켜지 않는다(명세 9절 아동 정책).

---

## 1. Firebase 프로젝트 만들기

1. <https://console.firebase.google.com> 에 Google 계정으로 들어가 **[프로젝트 추가]**(또는 [Firebase 프로젝트 만들기]).
2. 프로젝트 이름 예: `dino-hatchery` → 계속.
3. **"이 프로젝트에 Google 애널리틱스 사용 설정"을 끈다**(아동 대상 앱, 분석 SDK 사용 안 함) → [프로젝트 만들기].
4. Gemini·기타 AI 도우미를 켜라는 화면이 나오면 꺼 둔 채 넘어가도 된다.

## 2. Android 앱 등록 (패키지 이름 + SHA-1)

1. 프로젝트 개요 화면에서 **Android 아이콘**([앱 추가] → Android)을 누른다.
2. **Android 패키지 이름**: `com.dinohatchery` (정확히 이대로. `app/build.gradle.kts` 의 `applicationId`).
3. 앱 닉네임: `공룡알 부화장` (아무 이름이나 괜찮다).
4. **디버그 서명 인증서 SHA-1** 을 넣는다. Google 로그인에 꼭 필요하다(없으면 로그인 창이 바로 실패한다).
   PowerShell 에서 아래 명령을 실행하고 `SHA1:` 줄의 값을 복사한다(Android Studio 에 들어 있는 keytool 사용).

   ```powershell
   & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
   ```

   > Android Studio 로 처음 빌드할 때 이 디버그 키가 만들어진다. 다른 PC 에서 빌드하면 그 PC 의 SHA-1 도
   > [프로젝트 설정] → [내 앱] → [디지털 지문 추가] 로 더해야 한다.
5. [앱 등록] → 다음 화면의 **google-services.json** 은 아직 받지 않아도 된다(4단계 뒤에 받는다). 나머지 "SDK 추가" 안내는
   이미 코드에 들어 있으니 [다음] → [콘솔로 이동].

## 3. Google 로그인 켜기

1. 왼쪽 메뉴 **빌드 → Authentication** → [시작하기].
2. **Sign-in method(로그인 방법)** 탭 → **Google** → **사용 설정** 스위치를 켠다.
3. **프로젝트 지원 이메일** 을 고른다(본인 Gmail) → [저장].
   - 이때 Firebase 가 Google 로그인에 쓸 **웹 클라이언트 ID** 를 자동으로 만든다. 앱은 이 값을 `google-services.json` 에서 읽는다.

## 4. google-services.json 받기 → `app/` 에 넣기

1. 톱니바퀴 **[프로젝트 설정]** → **일반** 탭 → 아래 "내 앱"의 `com.dinohatchery` → **google-services.json** 다운로드.
   - **반드시 3단계(Google 로그인 켜기)와 2단계(SHA-1) 뒤에 받는다.** 그 전에 받은 파일에는 웹 클라이언트 ID 가 없다.
   - 확인: 파일 안 `"oauth_client"` 목록에 `"client_type": 3` 항목이 있어야 한다.
2. 파일을 **`app/google-services.json`** 에 둔다(`app/build.gradle.kts` 바로 옆).

   ```
   dino-hatchery/
   └─ app/
      ├─ build.gradle.kts
      └─ google-services.json   ← 여기
   ```
3. Android Studio 에서 **[Sync Project with Gradle Files]** 후 다시 빌드한다. 파일이 있으면 `google-services` 플러그인이
   저절로 적용된다(`app/build.gradle.kts`).
   - 이 파일은 `.gitignore` 에 넣어 저장소에 올라가지 않게 했다. 비밀 키는 아니지만(데이터는 5단계 규칙이 지킨다)
     공개 저장소에서 경고가 뜨는 것을 막으려는 것이다. 올리고 싶으면 `.gitignore` 의 해당 줄을 지우면 된다.

## 5. Cloud Firestore 만들기 + 보안 규칙 게시

1. 왼쪽 메뉴 **빌드 → Firestore Database** → [데이터베이스 만들기].
2. 버전을 묻는다면 **Standard**.
3. 데이터베이스 ID 는 **`(default)`** 그대로(앱은 기본 데이터베이스를 쓴다).
4. 위치: **`asia-northeast3 (서울)`** 권장. **나중에 바꿀 수 없다.**
5. **프로덕션 모드에서 시작** → [만들기].
6. 만들어지면 **규칙** 탭 → 편집기 내용을 모두 지우고 저장소의 **`firestore.rules`** 내용을 그대로 붙여 넣는다 → **[게시]**.
   - 규칙: 로그인한 사람이 자기 문서 `users/{uid}/save/main` 하나만 읽고 쓸 수 있다. 나머지는 모두 막힌다.
   - (선택) 규칙 탭의 **[규칙 플레이그라운드]** 에서 `get /users/abc/save/main` 을 "인증됨, UID = abc" 로 실행하면 허용,
     UID 를 다르게 하면 거부되는 것을 볼 수 있다.

여기까지 하면 콘솔 설정은 끝이다.

---

## 6. 확인하기 (완료 기준)

준비: 에뮬레이터라면 **Google Play 가 들어 있는 시스템 이미지**여야 하고(AVD 목록에 Play Store 아이콘),
기기 **설정 → Google** 에서 테스트용 Google 계정으로 로그인해 둔다. Credential Manager 가 기기의 계정 목록을 보여 준다.

### 6-1. 게스트 → 계정 연결 → 재설치 → 복원

1. 앱을 지우고 새로 설치한다 → **시작 화면**: [게스트로 시작하기].
2. 공룡을 3마리 모은다(도감 위 "3 / 30마리"). 튜토리얼 알 + 인벤토리 알을 부화시키고, 상점에서 일반 알을 하나 더 사서 부화시키면 된다.
   (같은 공룡이 나오면 마리 수가 늘지 않으니 알을 더 사서 부화시킨다.) 골드·다이아 숫자를 적어 둔다.
3. 오른쪽 위 톱니 → **설정 → 계정** → [Google 계정 연결하기] → 계정 선택 → **"계정에 연결했어요! 지금까지의 기록을 계정에 저장했어요"**.
   - 계정 카드에 "○○ 님으로 로그인했어요", "마지막 저장: 11월 15일 오후 3시 20분" 이 보인다.
   - 콘솔 Firestore **데이터** 탭에서 `users / {uid} / save / main` 문서가 생긴 것을 확인할 수 있다(지갑·공룡 목록 등).
4. 앱을 **삭제**하고 다시 설치한다 → 시작 화면이 나온다.
5. [Google로 로그인] → 같은 계정 → 곧바로 부화장으로 들어가고 **공룡 3마리(도감 3 / 30)와 골드·다이아가 그대로**다.
   (기기가 막 설치한 초기 상태라 묻지 않고 계정 기록을 내려받는다.)

### 6-2. 비행기 모드

| 상황 | 기대 동작 |
|---|---|
| 게스트로 알 두드리기·부화·상점·미니게임·탐험 | 모두 그대로 된다(게스트는 Firebase 를 쓰지 않는다) |
| 시작 화면 / 설정에서 Google 로그인 | "지금은 로그인할 수 없어요. 게스트로 먼저 놀아 볼까요?" → 게스트로 계속 |
| 로그인 상태에서 [지금 저장하기] | "인터넷이 연결되면 저장할게요" (기기에 쌓였다가 연결되면 자동으로 올라간다) |
| 로그인 상태에서 [로그아웃] | "지금은 로그아웃할 수 없어요" — 계정에 저장을 확인하기 전에는 기기 기록을 지우지 않는다(D-173) |

### 6-3. 둘 다 기록이 있을 때

로그인 상태로 놀다가 로그아웃 → 게스트로 시작해서 공룡을 1마리 이상 깨움 → 설정에서 같은 계정 연결
→ **"어떤 기록으로 이어서 할까요?"** 팝업에 두 기록(모은 공룡 수, 골드, 마지막으로 논 때)이 나란히 나온다.

---

## 7. 문제 해결

`adb logcat -s GoogleSignIn AuthRepository` 로 원인을 볼 수 있다.

| 증상 / 로그 | 원인 · 해결 |
|---|---|
| `Firebase 가 설정되지 않았어요(app/google-services.json 없음)` | 4단계 파일 위치 확인 → Gradle Sync → 다시 빌드 |
| `default_web_client_id 가 없어요` | 3단계(Google 로그인 켜기)를 한 뒤 json 을 **다시** 받아 바꿔 넣는다 |
| `Developer console is not set up correctly` | 2단계 SHA-1 이 빠졌거나 다른 PC 의 키다. SHA-1 추가 → json 다시 받기 |
| `No credentials available` / 계정 고르기 창이 안 뜸 | 기기에 Google 계정이 없다(설정 → Google → 계정 추가) 또는 Play 서비스가 없는 에뮬레이터 이미지 |
| 로그인 직후 "로그인할 수 없어요" + `PERMISSION_DENIED` | 5단계 규칙을 게시하지 않았거나 다른 내용이다 |
| 로그인 직후 "로그인할 수 없어요" + `NOT_FOUND` / database not found | 5단계 Firestore 데이터베이스를 만들지 않았다 |

## 8. 출시 전에 (나중에)

- **출시 키 SHA-1** 과 Play Console **앱 서명 키 SHA-1**(Play Console → 설정 → 앱 서명)도 2단계처럼 디지털 지문에 더하고 json 을 다시 받는다.
- Google Cloud 콘솔 **OAuth 동의 화면** 에 앱 이름·로고·개인정보처리방침 주소를 넣는다(로그인 창에 보이는 이름).
- 개인정보처리방침·Play Console **데이터 보안** 양식에 "Google 로그인 시 계정 식별자(uid)·표시 이름, 사용자가 정한 닉네임, 게임 저장 데이터를 Firebase 에 저장" 을 적는다.
  앱은 이메일·사진 등 다른 계정 정보는 쓰지 않는다(명세 9절). **하지만 Firebase Auth 는 Google 로그인만으로 계정의 이메일(과 사진 URL)을
  Firebase 프로젝트에 저장하므로, 이메일도 수집 항목으로 신고해야 한다**(2026-12-10 grill, `docs/RELEASE_CHECKLIST.md`).
- 로그인을 다시 켜기 전에 고칠 것(2026-12-10 release 빌드 확인): `default_web_client_id` 가 release 빌드의 리소스 축소로 빠져
  Google 로그인이 늘 실패한다. `res/raw/keep.xml` 에 `@string/default_web_client_id` 를 더한다.
- Play 는 계정을 만들 수 있는 앱에 앱 안 계정 삭제와 웹 삭제 링크를 요구한다. 아동 대상이면 로그인 앞에 부모 확인 단계도 둔다.
- 아동 대상(가족 정책) 앱의 로그인 기능 요건을 Play Console 정책 안내에서 한 번 더 확인한다.
