# 내 이모티콘

내 사진 한 장으로 나를 닮은 이모티콘 캐릭터와 과장 표정 8종을 만드는 앱이에요.
그림은 Google Gemini 이미지 모델이 그리고, 흰 배경을 지워 스티커 테두리를 붙여요.

## 아이폰에서 쓰기
1. 사파리로 이 저장소의 GitHub Pages 주소를 열어요.
2. 공유 버튼 → **홈 화면에 추가**를 눌러요.
3. 앱에서 Gemini API 키를 넣고, 사진을 골라 캐릭터와 표정 세트를 만들어요.
4. 보관함에서 이모티콘을 눌러 카톡으로 보내거나, 사진에 저장한 뒤 아이폰 스티커로 등록해요.

API 키는 앱 코드에 들어 있지 않아요. 각자의 폰(브라우저 저장소)에만 저장되고 Google로만 보내져요.

## 안드로이드에서 쓰기
1. [릴리스 페이지](https://github.com/rightablek-commits/my-emoticon/releases/tag/android-latest)에서 `my-emoticon.apk`를 폰으로 내려받아 설치해요. (출처를 알 수 없는 앱 설치를 허용해야 해요)
2. 앱에서 이모티콘을 만들면 '내 이모티콘 키보드'에 자동으로 들어가요.
3. 앱의 '키보드 켜기'로 키보드를 켜고, 카톡 입력창에서 키보드를 바꿔 이모티콘을 누르면 보내져요.

`android/` 폴더를 고치거나 `index.html`을 고쳐 main에 올리면 GitHub Actions가 새 APK를 자동으로 빌드해요.
`android/app/debug.keystore`는 개인 설치용 디버그 서명 키예요. 플레이 스토어에 낼 때는 따로 만든 비공개 키를 써야 해요.

## 파일
| 파일 | 내용 |
|---|---|
| `index.html` | 아이폰 홈 화면 앱(PWA) 본체 |
| `manifest.webmanifest`, `sw.js`, `icon-*.png` | 홈 화면 설치 정보, 오프라인 캐시, 아이콘 |
| `tools/gemini-emoticon.html` | 컴퓨터에서 바로 여는 단일 파일 버전 |
| `android/` | 안드로이드 앱 (앱 화면 + 이모티콘 키보드) |
| `tools/make-set.mjs` | 같은 프롬프트로 세트를 만드는 Node 스크립트 (앱 서버용 시작점) |
