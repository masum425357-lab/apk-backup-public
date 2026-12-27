# Build status

| Field | Value |
|---|---|
| State | failure |
| Latest release | not published |
| Commit | `961d0eaa3095fa1b5a76aa9b262b17964b9eee83` |
| Ref | `main` |
| Published (UTC) | 2026-12-27T22:12:40Z |

## Latest build

সর্বশেষ build সফল হয়নি। নিচে শেষ ৪০ লাইনের error log দেখানো হলো।

- Run: https://github.com/masum425357-lab/apk-backup-public/actions/runs/52179244408

### Build error

```
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/8.5/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
Warning: SDK processing. This version only understands SDK XML versions up to 3 but an SDK XML file of version 4 was encountered. This can happen if you use versions of Android Studio and the command-line tools that were released at different times.
> Task :app:buildKotlinToolingMetadata
> Task :app:checkKotlinGradlePluginConfigurationErrors
> Task :app:preBuild UP-TO-DATE
> Task :app:preReleaseBuild UP-TO-DATE
> Task :app:checkReleaseAarMetadata FAILED
gradle/actions: Writing build results to /home/runner/work/_temp/.gradle-actions/build-results/__run_2-1798409506486.json

FAILURE: Build failed with an exception.

* What went wrong:
Execution failed for task ':app:checkReleaseAarMetadata'.
> Could not resolve all files for configuration ':app:releaseRuntimeClasspath'.
   > Could not find com.github.REAndroid:APKEditor:1.4.2.
     Searched in the following locations:
       - https://dl.google.com/dl/android/maven2/com/github/REAndroid/APKEditor/1.4.2/APKEditor-1.4.2.pom
       - https://repo.maven.apache.org/maven2/com/github/REAndroid/APKEditor/1.4.2/APKEditor-1.4.2.pom
       - https://jitpack.io/com/github/REAndroid/APKEditor/1.4.2/APKEditor-1.4.2.pom
     Required by:
         project :app

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights.
> Get more help at https://help.gradle.org.

BUILD FAILED in 57s
3 actionable tasks: 3 executed
```
