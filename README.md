cachey
=================================================================

[![codecov](https://codecov.io/gh/SanctumLabs/cachey/branch/main/graph/badge.svg?token=QaXhB4f8Fk)](https://codecov.io/gh/SanctumLabs/cachey)
[![Lint, Test & Build](https://github.com/SanctumLabs/cachey/actions/workflows/lint_test_build.yml/badge.svg)](https://github.com/SanctumLabs/cachey/actions/workflows/lint_test_build.yml)
[![Codacy Badge](https://app.codacy.com/project/badge/Grade/011ee06ae46e468eadbda6d604a944d2)](https://www.codacy.com/gh/SanctumLabs/cachey/dashboard?utm_source=github.com&amp;utm_medium=referral&amp;utm_content=SanctumLabs/cachey&amp;utm_campaign=Badge_Grade)
[![Kotlin Version](https://img.shields.io/badge/Kotlin-2.5.0-blue.svg)](https://kotlinlang.org)
[![Release](https://img.shields.io/github/v/release/SanctumLabs/cachey?label=release)](https://github.com/SanctumLabs/cachey/releases/latest)

A feather weight cache implementation in Kotlin

## Usage

The build publishes to [GitHub Packages](https://github.com/SanctumLabs/cachey/packages) only (not Maven Central).
Add the `https://maven.pkg.github.com/sanctumlabs/cachey` repository, with a GitHub token that has `read:packages`,
then:

Replace `VERSION` below with the latest release shown in the release badge
above ([all releases](https://github.com/SanctumLabs/cachey/releases)).

```gradle
implementation("com.sanctumlabs:cachey:VERSION")
```

> with gradle

```xml
<dependency>
    <groupId>com.sanctumlabs</groupId>
    <artifactId>cachey</artifactId>
    <version>VERSION</version>
</dependency>
```

> with maven


Each cache implements `GenericCache<K, V>` (`set`/`[]=`, `get`/`[]`, `remove`,
`clear`, `size`). `PerpetualCache` is a `ConcurrentHashMap`-backed store (no
`null` keys or values); the other caches are decorators that wrap another
`GenericCache`:

```kotlin
val cache = LRUCache<String, Int>(PerpetualCache(), maximumSize = 100)
cache["a"] = 1
cache["a"] // 1
```

All caches are thread-safe. `PerpetualCache` relies on `ConcurrentHashMap`;
each decorator runs every operation under its own lock, so its bookkeeping and
the cache it wraps change together. Use a wrapped cache only through its
decorator.

## Background

Caching is a critical technology in many high performance scalable applications. There are many choices in caching
framework, including (but not limited to) [Memcache](https://memcached.org/)
, [cache2k](https://cache2k.org/) etc.

## LRU Cache

LRU cache uses **[Least Recently Used](https://en.wikipedia.org/wiki/Cache_replacement_policies#LRU)** strategy to
evict the least recently used items. This keeps only a certain number of entries that are recently used and removes
others.

We only keep `maximumSize` entries at most. Here we leverage the class `java.util.LinkedHashMap` to trace the usage of
entries in access order, and `oldestKeyToRemove` is the one to be removed, which is the least recently accessed entry.
Method `cycleKeyMap` is responsible for removing entries that are too old and less used. Simple and straightforward.

## Expirable Cache

This uses a `flushInterval`, and will clear the whole cache every `flushInterval` milliseconds (there is no per-entry
TTL). It's typically a **scheduled task**, we can use a background thread to do the task, but again, to make it simple,
we just `recycle` before every operation in our cache.

## Other Implementations

Besides the implementations above, there are `FifoCache`, `SoftCache`
and `WeakCache`, implemented
with **[First-in-first-out algorithm](https://en.wikipedia.org/wiki/FIFO_%28computing_and_electronics%29)**
, **[Soft Reference](https://en.wikipedia.org/wiki/Soft_reference)**,
and **[Weak Reference](https://en.wikipedia.org/wiki/Weak_reference)** respectively.
