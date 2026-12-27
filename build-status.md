# Build status

| Field | Value |
|---|---|
| State | failure |
| Latest release | not published |
| Commit | `1031abec4c0a04f3593915d0d6c3734b91edce35` |
| Ref | `main` |
| Published (UTC) | 2026-12-27T22:15:52Z |

## Latest build

সর্বশেষ build সফল হয়নি। নিচে শেষ ৪০ লাইনের error log দেখানো হলো।

- Run: https://github.com/masum425357-lab/apk-backup-public/actions/runs/52179548132

### Build error

```
> Task :app:extractReleaseNativeSymbolTables NO-SOURCE
> Task :app:mergeReleaseNativeDebugMetadata NO-SOURCE
> Task :app:desugarReleaseFileDependencies
> Task :app:checkReleaseDuplicateClasses
> Task :app:mergeReleaseArtProfile
> Task :app:processReleaseManifestForPackage
> Task :app:mergeExtDexRelease
> Task :app:mergeReleaseShaders
> Task :app:compileReleaseShaders NO-SOURCE
> Task :app:generateReleaseAssets UP-TO-DATE
> Task :app:mergeReleaseAssets
> Task :app:compressReleaseAssets
> Task :app:collectReleaseDependencies
> Task :app:sdkReleaseDependencyData
> Task :app:validateSigningRelease
> Task :app:writeReleaseAppMetadata
> Task :app:writeReleaseSigningConfigVersions
> Task :app:processReleaseResources
> Task :app:optimizeReleaseResources

> Task :app:compileReleaseKotlin FAILED
e: file:///home/runner/work/apk-backup-public/apk-backup-public/app/src/main/java/com/masum/apkbackup/ApkMergerUtil.kt:4:38 Unresolved reference: ApkBundle
e: file:///home/runner/work/apk-backup-public/apk-backup-public/app/src/main/java/com/masum/apkbackup/ApkMergerUtil.kt:19:26 Unresolved reference: ApkBundle
gradle/actions: Writing build results to /home/runner/work/_temp/.gradle-actions/build-results/__run_2-1798409670131.json

FAILURE: Build failed with an exception.

* What went wrong:
Execution failed for task ':app:compileReleaseKotlin'.
> A failure occurred while executing org.jetbrains.kotlin.compilerRunner.GradleCompilerRunnerWithWorkers$GradleKotlinCompilerWorkAction
   > Compilation error. See log for more details

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights.
> Get more help at https://help.gradle.org.

BUILD FAILED in 1m 25s
31 actionable tasks: 31 executed
```
