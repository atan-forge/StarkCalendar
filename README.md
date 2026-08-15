# Stark Calendar

An offline Android calendar for personal events, reminders, widgets, and Indonesian holiday data.

## Features

- Month, day, and event views
- Recurring events and local reminders
- Home-screen widget
- JSON event backup and import
- Offline holiday data

The app has no accounts, analytics, automatic sync, or internet access. Data stays on the device unless you export or share a file.

## Holiday Data

Download a JSON file from [Stark holiday data](https://stark-apps.vercel.app/holidays), then choose Settings > Import holiday file.

~~~json
[
  {
    "date": "2026-08-17",
    "name": "Independence Day",
    "isNational": true
  }
]
~~~

## Build

Open the project in Android Studio, or run:

~~~text
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
.\gradlew.bat assembleDebug
~~~

Keep signing files and release credentials private.
