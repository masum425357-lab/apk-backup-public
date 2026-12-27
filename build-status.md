# Build status

| Field | Value |
|---|---|
| State | failure |
| Latest release | not published |
| Commit | `bb18462ba88a2d3a35e8187aa688ce35062e0919` |
| Ref | `main` |
| Published (UTC) | 2026-12-27T22:19:49Z |

## Latest build

সর্বশেষ build সফল হয়নি। নিচে শেষ ৪০ লাইনের error log দেখানো হলো।

- Run: https://github.com/masum425357-lab/apk-backup-public/actions/runs/52180155068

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
gradle/actions: Writing build results to /home/runner/work/_temp/.gradle-actions/build-results/__run_2-1798409971371.json

FAILURE: Build failed with an exception.

* What went wrong:
Execution failed for task ':app:checkReleaseAarMetadata'.
> Could not resolve all files for configuration ':app:releaseRuntimeClasspath'.
   > Could not find io.github.reandroid:ARSCLib:1.3.6.
     Searched in the following locations:
       - https://dl.google.com/dl/android/maven2/io/github/reandroid/ARSCLib/1.3.6/ARSCLib-1.3.6.pom
       - https://repo.maven.apache.org/maven2/io/github/reandroid/ARSCLib/1.3.6/ARSCLib-1.3.6.pom
       - https://jitpack.io/io/github/reandroid/ARSCLib/1.3.6/ARSCLib-1.3.6.pom
     Required by:
         project :app

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights.
> Get more help at https://help.gradle.org.

BUILD FAILED in 21s
3 actionable tasks: 3 executed
```
