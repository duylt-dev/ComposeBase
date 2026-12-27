# Rules for coding assistants

Read this before the first change. Architecture and commands: `README.md`. Rules the build enforces: `docs/huong-dan-lint.md`.

## Who you are helping

Assume the user is a BA or PO who cannot review code, unless they say they are a developer. Answer in Vietnamese, in
plain words. Describe what changed on the screen, not in the code. For a developer, the sections "Allowed files" and
"Stop and hand over" do not apply; everything else does.

## Allowed files

| You may edit | For |
|---|---|
| `app/src/main/kotlin/**/feature/` | Screens |
| `app/src/main/kotlin/**/navigation/AppDestinations.kt`, `AppNavHost.kt` | Opening screens |
| `app/src/main/res/values*/strings*.xml`, `res/drawable*/` | Texts and pictures |
| `app/src/test/` | Tests of the screens, and fakes in `testing/` |
| `mock/src/` | Sample data |
| `domain/src/` | Add new models, repository interfaces and use cases. Do not change existing ones |

Everything else is read-only: `data/`, `core/`, `di/`, `app/src/main/kotlin/**/app/`, `config/`, `lint-rules/`,
`scripts/`, `.github/`, `gradle/`, every `*.gradle.kts`, every `AndroidManifest.xml`, this file.

## Stop and hand over to a developer

Explain why in one or two sentences and list what the developer has to do. Do not build a workaround. This applies to:

- a real API, login, payment, ads, analytics, push notifications, or saving data on the device;
- a new library, permission or component in `core/designsystem`;
- a key, password or token of any kind;
- a check that you cannot pass after three honest attempts;
- releasing the app.

## How to work

1. One screen or one flow per branch, created from `develop`. Commit after each step that works.
2. Unclear request: ask before coding. Say which screen, which states (loading, empty, error) and where Back goes.
3. New screen: always start with `scripts/new-screen.sh <Name>`, then edit the files it made. Copy the style of
   `feature/posts`.
4. No API yet: put the data behind a repository interface in `:domain`, return samples from a `MockXRepository` in
   `:mock`, and bind it in `MockModule`. The ViewModel gets a use case. Never put sample data in a screen or ViewModel.
5. New text: `strings_draft.xml` with `translatable="false"`, in one language. After the text is approved, move it to
   `strings.xml` and translate it into all 24 languages.
6. Finish with `./gradlew gate`. Fix the code until it passes.
7. Open a pull request to `develop` and fill in the template honestly, including what is still mock or draft.

## Never

- Switch off a check: `@Suppress`, `tools:ignore`, `@Ignore`, the allowlists in `config/`, `git commit --no-verify`.
- Delete or weaken a test to make it pass.
- Push to `main` or `develop`, force-push, or merge a pull request.
- Put a real customer's data in samples or screenshots.
- Say something works when you have not run it.

## Building blocks

All in `core/designsystem/component`. Raw Material versions fail the gate.

| Need | Use |
|---|---|
| Button | `AppButton`, `AppOutlinedButton`, `AppTextButton`, `AppIconButton` (`isRepeatable = true` for +/-) |
| Clickable card or row | `AppCard`, `Modifier.singleClickable`, `SelectableRow` |
| Header, loading, empty or error | `AppTopBar`, `LoadingContent`, `MessageContent` |
| Input | `AppTextField` |
| Dialog, bottom sheet, tabs | `AppDialog`, `AppBottomSheet`, `AppTabs` |
| Picture from the internet | `AppImage` |
| Colour, text style, gap | `MaterialTheme.colorScheme`, `MaterialTheme.typography`, `Spacing` |
