# 그림자료함 (Android MVP)

개인용 Android 앱 프로젝트입니다. Google Play 등록 없이 갤럭시에 APK를 설치하는 것을 목표로 합니다.

## APK 자동 빌드 (최초 1회 설정)
1. GitHub에서 새 비공개(Private) 저장소를 만듭니다.
2. 이 프로젝트 ZIP을 풀고 안의 파일과 숨김 폴더 `.github`를 저장소에 업로드합니다.
3. 저장소의 **Actions** 탭에서 **Build Android APK**를 선택합니다.
4. **Run workflow**를 누릅니다. 또는 main 브랜치에 파일을 올리면 자동 빌드됩니다.
5. 실행이 끝나면 해당 실행 결과의 **Artifacts**에서 `geurimjaryoham-debug-apk`를 다운로드합니다.
6. ZIP을 풀어 `app-debug.apk`를 갤럭시에 옮겨 설치합니다. Android가 출처를 알 수 없는 앱 설치를 허용하라고 안내하면 해당 안내에 따라 허용합니다.

## 포함 기능 (초기 MVP)
- Android 공유 메뉴에서 이미지/텍스트 URL 받기
- 클립보드 이미지 URI 또는 URL 붙여넣기
- 파일 선택기로 여러 이미지 가져오기
- 앱 내부 저장소에 이미지 보관
- Room DB에 분류 및 출처 URL 저장
- 이미지 그리드, 분류 변경, 상세 보기, 삭제

## 주의
- 이 APK는 개인 테스트용 debug 빌드입니다. Play Store 배포용 서명 APK가 아닙니다.
- Pinterest/Google 이미지의 공유 URL이 게시물/검색 페이지인 경우, 이미지 직접 주소가 아니면 현재 MVP에서 자동 이미지 추출이 되지 않습니다.
- 앱을 삭제하면 내부 저장소의 이미지와 DB도 삭제됩니다.
- GitHub Actions 빌드는 GitHub 계정과 저장소 업로드가 필요합니다. 이 대화에서 사용자의 GitHub 계정에 직접 로그인하거나 저장소를 생성할 수는 없습니다.
