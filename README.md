# FitnessManager

[Видеообзор на iOS и Android](docs/videos/README.md) · [Открыть локальную страницу сравнения](docs/videos/index.html)

This is a Kotlin Multiplatform project targeting Android, iOS.

* `/composeApp` is for code that will be shared across your Compose Multiplatform applications.
  It contains several subfolders:
  - `commonMain` is for code that’s common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
    `iosMain` would be the right folder for such calls.

* `/iosApp` contains iOS applications. Even if you’re sharing your UI with Compose Multiplatform, 
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.


Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…

## Вход и режимы API

По умолчанию Android и iOS используют режим **Mock**. Введите `demo@example.com` для входа с демоданными или другой корректный адрес для проверки нового профиля. Для подтверждения в Mock используйте `012345`. Адрес `delivery-failure@example.com` воспроизводит ошибку отправки. Mock работает локально, письма не отправляются.

- **Android, Mock** — `./gradlew :composeApp:assembleDebug`
- **Android, Server** — `./gradlew :composeApp:assembleDebug -PfitnessApiEndpoint=https://fitness.example.com/`
- **iOS, Mock** — откройте `iosApp/iosApp.xcodeproj` и запустите схему `iosApp`.
- **iOS, Server** — скомпилируйте ту же схему с параметром Xcode `FITNESS_API_ENDPOINT=https://fitness.example.com/`. Его можно передать в командной строке `xcodebuild` как параметр сборки.

Замените `https://fitness.example.com/` на адрес вашего сервера. Проверки клиента выполняются с MockEngine. В режиме Server приложение требует HTTPS и использует отдельные токены для каждого адреса сервера.

Поле кода поддерживает системную подстановку через Email OTP в Android Autofill и One Time Code в iOS. Появление предложения зависит от версии ОС, настроек и установленного поставщика автозаполнения. Код также можно ввести вручную или вставить в поле целиком. [Android Autofill](https://developer.android.com/reference/androidx/autofill/HintConstants#AUTOFILL_HINT_EMAIL_OTP) · [Apple AutoFill](https://developer.apple.com/documentation/security/enabling-password-autofill-on-a-text-input-view)

Токены и идентификатор установки хранятся отдельно от обычных настроек. После переноса приложения, восстановления резервной копии или обновления со сборки, где сессия хранилась в обычных настройках, потребуется войти снова. Обычный перезапуск сохраняет сессию. Если хранилище сессии недоступно, вход действует до закрытия процесса.
