# Purchases App

Android application written in Java for tracking purchases, with local storage in SQLite. Created as a university lab project. The interface is mostly in Ukrainian.

## Features

- Shopping list with five preset products: double-tap "buy" to record the purchase time, then enter the price
- Saving purchases to a SQLite database
- Viewing, adding and deleting database records
- Search by product name and date on a separate screen
- Sorting search results or records with Ukrainian collation
- Options, context, popup and contextual action mode menus
- Reading words from the system `UserDictionary` content provider
- Intents that open maps, alarms, calendar and the dialer

## Tech stack

- Java 11
- Android SDK (min API 24, target API 37)
- SQLite (`SQLiteOpenHelper`)
- AndroidX AppCompat, Material Components, ConstraintLayout
- Gradle (Kotlin DSL)

## Project structure

| File | Responsibility |
|---|---|
| `MainActivity.java` | Main screen, menus, dialogs and intents |
| `SearchActivity.java` | Search results screen |
| `DbHelper.java` | Database schema and queries |
| `DictionaryAccessService.java` | Input method service that grants access to `UserDictionary` |

All sources are in `app/src/main/java/com/example/lab_5/`.

## Getting started

1. Clone the repository:
   ```
   git clone https://github.com/Vadym-Hryhorash/Purchases-App.git
   ```
2. Open the folder in a recent version of Android Studio and wait for Gradle sync.
3. Run the `app` configuration on an emulator or a device with Android 7.0 or newer.

To view the user dictionary, enable the "Lab 6 Dictionary Access" keyboard in the system settings when the app asks. You do not need to switch to it.

## Limitations

In the content provider menu, only `UserDictionary` is implemented. The other entries are placeholders.
