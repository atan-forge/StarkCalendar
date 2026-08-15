# Contributing

Keep changes focused and preserve the offline-only behavior.

Before opening a pull request, run:

~~~text
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
.\gradlew.bat assembleDebug
~~~

Do not commit secrets, signing files, local configuration, or build output.
