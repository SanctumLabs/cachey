# AGENTS.md

## What this is

`cachey` is a small in-memory cache library for the JVM, written in Kotlin. Its group is `com.sanctumlabs`, its artifact
`cachey`, and its version comes from `version` in `gradle.properties`. It has no runtime dependencies beyond the Kotlin
stdlib.

Each cache implements `GenericCache<K, V>` (`src/main/kotlin/com/sanctumlabs/cachey/GenericCache.kt`):

- `PerpetualCache<K : Any, V : Any>`: a `ConcurrentHashMap`-backed store with no
  eviction.
- `LRUCache(delegate, maximumSize = 100)`: evicts the least recently accessed key.
- `FifoCache(delegate, maximumSize = 100)`: evicts the first inserted key.
- `ExpirableCache(delegate, flushInterval = 60_000 ms)`: clears the whole delegate once the interval has passed. The
  check runs lazily on `set`/`get`/`remove`/`size`, with no background thread and no per-entry TTL.
- `SoftCache<K, V : Any>(delegate)` and `WeakCache<K, V : Any>(delegate)`: hold values through soft or weak references
  and drop entries whose values were collected. The delegate stores the references, so it is a `GenericCache<K, Any>`.

All caches except `PerpetualCache` are decorators around another
`GenericCache`. All of them are thread-safe: `PerpetualCache` relies on
`ConcurrentHashMap`, and each decorator runs every operation under its own
private lock (`synchronized(lock)`), so its bookkeeping and its delegate change
together. A delegate must only be used through its decorator.

## Layout

```
src/main/kotlin/com/sanctumlabs/cachey/   library code, one package per cache type
src/test/kotlin/com/sanctumlabs/cachey/   JUnit 5 tests; BaseCacheTest is shared by all caches
buildSrc/                                 versions (Versions.kt, Plugins.kt, Dependencies.kt) and the
                                          detekt / githooks convention plugins
conf/linting/detekt.yml                   detekt config (detekt-formatting rules included)
scripts/githooks/                         pre-commit (detekt), pre-push (tests), prepare-commit-msg
.github/workflows/                        CI (see below)
```

## Setup

- JDK 17 or later is required to run Gradle 9.9.4. CI uses Temurin 17; `.sdkmanrc` pins JetBrains Runtime
  `17.0.14-jbr` for sdkman's auto-env. The output is Java 11 bytecode.
- Use the wrapper (`./gradlew`). Dependencies come from Maven Central and the Gradle Plugin Portal.
- `assemble` and `clean` copy `scripts/githooks/*.sh` into `.git/hooks`. After that, every commit that touches a `.kt`
  file runs `detektAll`, and every push runs `./gradlew test` on the working tree, not on the ref being pushed.

## Commands (verified)

| Purpose                     | Command                                                                   |
|-----------------------------|---------------------------------------------------------------------------|
| Resolve dependencies        | `make install` (`./gradlew dependencies`)                                 |
| Lint (detekt + formatting)  | `make lint` (`./gradlew detektAll`)                                       |
| Tests                       | `make test` (`./gradlew test`)                                            |
| Tests + coverage (JaCoCo)   | `make test-coverage`, which writes `build/reports/jacoco/test/jacocoTestReport.xml` |
| Build jar without tests     | `make build` (`./gradlew build -x test`), which writes `build/libs/cachey-<version>.jar` |
| Everything (lint + tests)   | `./gradlew build`                                                         |
| Publish locally             | `./gradlew publishToMavenLocal`                                           |

The tests take about 20–40 s. `ExpirableCacheTest` sleeps, and `SoftCacheTest`/`WeakCacheTest` allocate several GB to
force garbage collection.

## Publishing

`./gradlew publish` pushes the `gpr` publication to GitHub Packages (`maven.pkg.github.com/sanctumlabs/cachey`). It
reads the `GH_RELEASE_ACTOR` and `GH_PACKAGE_TOKEN` environment variables. In CI, `publish.yml` runs it once for
each GitHub release that semantic-release publishes, as `./gradlew publish -Pversion=<tag without the v>`, using the
workflow's own `GITHUB_TOKEN` (job permission `packages: write`) and `github.actor`, so no repository secrets are
needed. `version` in `gradle.properties` is only the local default. It hasn't been run from a local machine.

## CI

`lint_test_build.yml` runs on every push: Dependency Resolution, then Linting, then Unit Tests (with a Codecov upload),
then Build. `release.yml` runs semantic-release after it completes on `main`.
On a release, semantic-release sets the version in the README install snippets,
commits `README.md` as `chore(release): <version> [skip ci]`, then creates the
GitHub release, which triggers `publish.yml`.
The other workflows are Danger CI on PRs, Gradle wrapper validation, GitLab and Bitbucket mirror sync, and Slack
notifications.

## Conventions

- Conventional commits, `<type>(<scope>): <subject>`, with lower-case subjects. semantic-release uses the default
  commit-analyzer and the types listed in `scripts/githooks/prepare-commit-msg.sh`. The repo has no commitlint config.
- `main` is the release branch; `beta` is a prerelease branch in `.releaserc`. Work happens on feature branches merged
  by PR. Dependabot opens weekly Gradle PRs.
- Detekt runs with `maxIssues: 0`, so any finding fails lint.
