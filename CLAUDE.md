claude --resume 49e0f199-2f25-4783-a050-14370e67cf7d

# CLAUDE.md — GitHub Release Tracker + Hot Repositories

## 1. Project purpose

This is an Android application built with Kotlin. Its goal is to become a useful GitHub companion with two main capabilities:

1. **Release Tracker:** users follow GitHub repositories and see when new releases or tags appear.
2. **Hot Repositories:** users discover repositories that are gaining attention, using measurable activity such as star growth and recent releases.

The project started from an existing GitHub profile/repository browser. Preserve useful existing functionality while evolving it into the product described above.

## 2. Read project context before making changes

- Treat the repository's current source code and Gradle configuration as the authority for what is actually implemented.
- The project plan is intended to live at `docs/PROJECT_PLAN.md`. Read it when working on product scope, feature priorities, or the roadmap. If it is not present, do not assume its contents are already implemented; ask for or locate the project plan only when it is needed.
- Distinguish clearly between **existing functionality**, **planned functionality**, and **ideas for later**. Do not describe a planned feature as implemented unless you verify it in the code.
- Before changing a subsystem, inspect its existing implementation, callers, tests, and dependency setup.

## 3. Existing technical context

The starting application uses:

- Android with Kotlin
- Jetpack Compose for UI
- Material 3 direction for the UI
- Hilt for dependency injection
- Retrofit for GitHub API calls
- A layered structure covering networking, repositories, ViewModels, and UI
- A sealed `Resource` type for representing operation state

Room, WorkManager, token-based authentication, and a shared Hot Repositories data feed are part of the intended product direction. Verify whether each is already present before implementing or modifying it.

Do not assume package names, module names, library versions, or exact class names. Inspect the repository first.

## 4. General development rules

- Make focused, incremental changes for the task requested.
- Do not attempt to implement the entire roadmap in one operation.
- Preserve existing behavior unless the requested change requires changing it.
- Do not refactor unrelated code or redesign the architecture without a clear reason.
- Reuse existing patterns and components when they are appropriate.
- Avoid adding a dependency when the existing project can solve the problem cleanly. Explain why a new dependency is needed before adding it.
- Do not upgrade Kotlin, Android Gradle Plugin, Compose, or other major dependencies as a side effect of an unrelated task.
- Do not invent API fields, endpoint behavior, or product requirements. Verify them in the current code or official documentation when necessary.
- If requirements are ambiguous or two existing approaches conflict, explain the uncertainty and choose the smallest safe change. Ask a question only when the ambiguity blocks implementation.

## 5. Architecture and Kotlin guidelines

- Keep UI, presentation logic, and data access responsibilities separated.
- Composables should primarily render state and forward user actions; do not put networking or substantial business logic directly in Composables.
- Keep screen state and screen-related operations in the appropriate ViewModel, following the existing project pattern.
- Keep GitHub data access behind the repository/data layer rather than calling Retrofit services directly from UI code.
- Use dependency injection consistently with the project's existing Hilt setup.
- Prefer immutable UI state and predictable state updates.
- Use Kotlin null-safety and model API fields according to their actual optionality. Do not use `!!` to silence a nullability issue without a strong, documented reason.
- Use structured concurrency. Do not swallow `CancellationException`; rethrow it when handling coroutine failures.
- Avoid blocking the main thread. Use suspend functions and appropriate dispatchers for work that should not run on the main thread.
- Keep naming and package conventions consistent with the surrounding code.

## 6. Jetpack Compose and UI guidelines

- Use the project's Material 3 theme and `MaterialTheme.colorScheme` rather than hardcoded colors for normal UI styling.
- Use theme typography and shapes instead of replacing defaults unnecessarily.
- Respect `Scaffold` content padding and system insets so content is not hidden behind app bars or system UI.
- Provide clear loading, success, empty, and error states where relevant.
- Make retry actions available for recoverable network errors where appropriate.
- Use stable keys for lazy lists when a reliable unique key is available.
- Preserve state appropriately across recomposition and configuration changes; use `rememberSaveable` for suitable user-entered UI state.
- Add meaningful accessibility descriptions to informative images and icons. Do not add redundant descriptions to purely decorative elements.
- Keep user-facing strings in Android resources when consistent with the existing project structure.
- Follow current project navigation conventions. Avoid scattering route strings throughout the UI.

## 7. GitHub API and data handling

- Verify endpoint paths, response fields, pagination behavior, and rate-limit handling before relying on them.
- GitHub repository lists may be paginated. Do not silently assume the first response contains every repository; implement pagination when the relevant feature requires complete results.
- Distinguish repository stars from watchers: use `stargazers_count` for stars. Use the appropriate watchers/subscribers field only when the UI specifically means watchers.
- Handle expected failures distinctly where possible, including missing users or repositories, rate limits, connectivity failures, and unexpected server responses.
- Keep API models aligned with the actual JSON response and handle nullable fields safely.
- Do not log access tokens, authorization headers, or other secrets.
- Do not commit personal access tokens, OAuth secrets, or other credentials. Use local configuration or a secure runtime storage approach appropriate to the feature.
- If implementing conditional requests, pagination, or rate-limit optimizations, preserve correct behavior for cached and uncached responses.

## 8. Release Tracker feature rules

The intended Release Tracker experience includes:

- A local watchlist of repositories the user follows.
- Periodic background checks for new releases, with notifications when appropriate.
- A release details view that can display release notes and link to GitHub.
- A feed of recent releases across followed repositories, including unread state.
- Offline access to data that has been cached locally.

When implementing these features:

- Verify whether Room and WorkManager are already configured before adding them.
- Keep local persistence behind the data/repository layer.
- Make background work safe to retry and avoid duplicate notifications for the same release.
- Respect per-repository notification preferences and the user's pre-release setting if those settings exist.
- Define clearly whether a feature tracks GitHub Releases, tags, or both. Do not treat a tag as a published release unless the product logic explicitly says to do so.
- Handle repositories that have no releases or tags without treating that as an application failure.

## 9. Hot Repositories feature rules

The intended Hot tab surfaces repositories that appear to be gaining attention. GitHub does not provide an official general-purpose Trending API for this product, so the planned approach is to calculate rankings from GitHub data.

The project plan describes three signals:

1. Repository discovery through GitHub Search API.
2. Star velocity, based on stored star-count snapshots over time.
3. Recent release activity as an additional activity signal.

It also proposes a shared, precomputed `hot.json` feed generated by a scheduled GitHub Actions workflow and published through GitHub Pages or another static hosting option. Verify the actual implementation and hosting setup before relying on it.

When working on this feature:

- Treat scoring weights and thresholds as provisional until they are explicitly agreed and tested against real results.
- Keep the scoring calculation deterministic and testable.
- Handle missing historical snapshots; do not fabricate growth data for repositories without history.
- Explain why a repository is shown as hot. Do not imply that popularity proves quality or safety.
- Filter or label suspicious growth cautiously; simple heuristics cannot guarantee that stars are genuine.
- Keep the app's feed parsing tolerant of missing or newly added JSON fields where practical.
- Avoid making every user's device perform expensive discovery and historical snapshot collection if the shared feed is intended to provide that data.

## 10. Testing and verification

- Add or update tests for new business logic and bug fixes.
- Prioritize unit tests for ViewModels, repositories, release comparison logic, and Hot score calculations where appropriate.
- Use fakes or test doubles instead of depending on live GitHub API calls in ordinary unit tests.
- Add UI or instrumented tests when they provide meaningful coverage for critical user flows.
- Do not claim tests passed unless you actually ran them and checked the result.
- After changes, run the narrowest relevant tests first, then the appropriate Gradle build or broader test task when practical.
- If a build or test cannot run because of the environment, report that clearly and include the command and failure reason.

Use the Gradle wrapper already present in the repository. First inspect the project to determine the correct module and tasks. Common examples (adjust to the actual project):

- Windows: `gradlew.bat test`
- macOS/Linux: `./gradlew test`
- Windows: `gradlew.bat assembleDebug`
- macOS/Linux: `./gradlew assembleDebug`

Do not assume these generic tasks cover every module or test type.

## 11. Build configuration and maintenance

- Inspect the current Gradle setup before changing plugins or dependencies.
- Keep plugin and library versions compatible with one another.
- Prefer the project's established dependency-management approach. If introducing a version catalog or changing annotation processing (for example, KAPT to KSP), do it as a deliberate, separately verifiable change.
- Remove unused dependencies or configuration only after confirming they are unused.
- Do not change manifest settings, backup behavior, or Android configuration flags without understanding their impact.
- Keep generated files, local secrets, and machine-specific configuration out of version control.

## 12. Recommended task workflow

For each requested task:

1. **Inspect:** find the relevant files, understand the current behavior, and check related tests.
2. **Plan:** state the intended change briefly, including important files and any assumptions.
3. **Implement:** make the smallest coherent change that solves the task.
4. **Verify:** run relevant tests and build tasks; inspect the final diff for accidental changes.
5. **Report:** summarize what changed, what was tested, and any known limitations or follow-up work.

Do not stop after describing a plan when the user has asked you to implement the change. Conversely, do not start implementing unrelated roadmap items without being asked.

## 13. Product priorities

Use the roadmap in `docs/PROJECT_PLAN.md` as product context. The broad intended order is:

1. Stabilize the existing application and its foundations.
2. Build the watchlist and release-checking flow.
3. Start collecting Hot Repositories history early, in parallel where practical, because future star-velocity calculations need historical snapshots.
4. Build the Hot tab and its discovery-to-follow flow.
5. Add release notes, the combined feed, settings, widget, and final polish.

This is guidance, not permission to implement every item automatically. Follow the user's current task and the project's actual state.

## 14. Communication style

- Be direct and specific.
- Explain meaningful trade-offs, especially when changing architecture, persistence, API behavior, or dependencies.
- Separate verified facts from assumptions and recommendations.
- Mention important files changed and tests/build commands run.
- Call out incomplete work honestly; never claim a feature is complete or verified when it is not.
## Project Documentation

The product direction, planned features, architecture ideas
and development roadmap are documented in:

`docs/PROJECT_PLAN.md`

Read this document when working on features or making
architectural decisions.

Treat it as project context, not an instruction to implement
all planned features at once.

Always prioritize the user's current request and the
established development roadmap.