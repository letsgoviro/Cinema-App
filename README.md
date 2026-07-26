# 🎬 Cinema App

A native **Java Android** mobile application for discovering movies, watching trailers, and exploring actors — powered by the [TMDb API](https://www.themoviedb.org/documentation/api).

Built as a **DIT Group Assignment (OD23COE)** for Mobile Application Development.

---

## 📱 Screenshots

### Authentication Screens
| Splash | Login | Sign Up | Forgot Password |
|--------|-------|---------|-----------------|
| ![Splash](docs/screenshots/splash.png) | ![Login](docs/screenshots/login.png) | ![Sign Up](docs/screenshots/signup.png) | ![Forgot Password](docs/screenshots/forgot.png) |

### Main App Screens
| Home | Search | Filters | Movie Detail |
|------|--------|---------|--------------|
| ![Home](docs/screenshots/home.png) | ![Search](docs/screenshots/search.png) | ![Filters](docs/screenshots/filter.png) | ![Detail](docs/screenshots/detail.png) |

### Additional Screens
| Favourites | Profile |
|------------|---------|
| ![Favourites](docs/screenshots/favourites.png) | ![Profile](docs/screenshots/profile.png) |

---

## 🎨 Figma Design

The app UI was designed in Figma before implementation. The complete design file is included in this repository:

📄 **[CINEMA APP FIGMA DESIGN.pdf](CINEMA%20APP%20FIGMA%20DESIGN.pdf)**

The design includes all 10 screens: Splash, Login, Sign Up, Home, Search, Filters, Movie Detail, Trailer, Cast Detail, and Favourites.

---

## ✨ Features

- **User Authentication** — Register, login, and logout with local SQLite database and SHA-256 password hashing
- **Movie Discovery** — Browse Popular, Top Rated, and New Release movies
- **Search** — Search movies by title with debounced input
- **Filters** — Filter movies by genre (Action, Comedy, Sci-Fi, Romance, Horror) and year range
- **Movie Details** — View full movie info including rating, genres, release date, description, and cast
- **Watch Trailers** — Open official YouTube trailers directly from the app
- **Cast Details** — View actor biography, age, nationality, and filmography
- **Favourites** — Save and manage your favourite movies locally
- **User Profile** — View account info and logout

---

## 🏗️ Tech Stack

| Component | Technology |
|-----------|------------|
| Language | Java 17 |
| Platform | Android (minSdk 24, targetSdk 34) |
| Build System | Gradle 8.7 + AGP 8.5.0 |
| API | [TMDb API v3](https://developers.themoviedb.org/3) |
| Networking | [Retrofit 2.9](https://square.github.io/retrofit/) + Gson |
| Image Loading | [Glide 4.16](https://bumptech.github.io/glide/) |
| Database | SQLite (via SQLiteOpenHelper) |
| UI | Material Design Components, RecyclerView, CardView, ConstraintLayout |

---

## 📁 Project Structure

```
app/src/main/
├── java/com/example/cinemaapp/
│   ├── activities/          # All screen Activities
│   │   ├── SplashActivity.java
│   │   ├── LoginActivity.java
│   │   ├── SignUpActivity.java
│   │   ├── ForgotPasswordActivity.java
│   │   ├── HomeActivity.java
│   │   ├── SearchActivity.java
│   │   ├── FilterActivity.java
│   │   ├── MovieDetailActivity.java
│   │   ├── TrailerActivity.java
│   │   ├── CastDetailActivity.java
│   │   ├── FavouritesActivity.java
│   │   └── ProfileActivity.java
│   ├── adapters/            # RecyclerView adapters
│   │   ├── PopularMovieAdapter.java
│   │   ├── TopRatedMovieAdapter.java
│   │   ├── NewReleaseMovieAdapter.java
│   │   ├── SearchResultAdapter.java
│   │   ├── CastAdapter.java
│   │   └── FavouritesAdapter.java
│   ├── models/              # Data model classes (POJO)
│   │   ├── Movie.java
│   │   ├── MovieDetail.java
│   │   ├── MovieResponse.java
│   │   ├── CastMember.java
│   │   ├── CreditsResponse.java
│   │   ├── PersonDetail.java
│   │   ├── PersonCreditsResponse.java
│   │   ├── VideoResult.java
│   │   └── VideosResponse.java
│   ├── api/                 # Retrofit API service
│   │   └── TMDbApi.java
│   └── db/                  # SQLite database helper
│       └── UserDbHelper.java
└── res/
    ├── layout/              # XML layout files for each screen
    ├── drawable/             # Shape drawables, vector icons
    ├── values/               # Colors, strings, themes
    └── mipmap-*/             # App launcher icons
```

---

## 🚀 How to Run the Project

### Prerequisites

1. **Android Studio** (Ladybug or newer recommended)
   - Download from: https://developer.android.com/studio
2. **Java 17** (bundled with Android Studio)
3. **Android SDK 34** (install via Android Studio SDK Manager)
4. **An Android emulator or physical device** (minSdk 24 = Android 7.0+)

### Step-by-Step Setup

#### 1. Clone the Repository
```bash
git clone https://github.com/letsgoviro/Cinema-App.git
cd Cinema-App
```

#### 2. Open in Android Studio
- Open Android Studio
- Click **"Open"** and select the `Cinema-App` folder
- Wait for Gradle sync to complete (this downloads all dependencies)

#### 3. Configure the Android SDK
- If prompted, install **SDK Platform 34** via the SDK Manager
- Go to **File → Project Structure → SDK Location** and verify the Android SDK path

#### 4. Set Up an Emulator (if no physical device)
- Go to **Tools → Device Manager → Create Device**
- Select **Pixel 7 Pro** (or any phone)
- Download and select **API 34** system image
- Click **Finish** and **Start** the emulator

#### 5. Run the App
- Click the green **Run ▶** button in Android Studio
- Or from the terminal:
```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.cinemaapp/.activities.SplashActivity
```

#### 6. Create an Account & Explore
1. The app opens on the **Splash screen** (2.5 second intro)
2. You'll land on the **Login screen** — tap **"Sign Up"** to create an account
3. Fill in your details and tap **"CREATE"**
4. Log in with your new credentials
5. Browse movies, search, filter, view details, watch trailers, and save favourites!

---

## 🔑 API Key

This app uses the [TMDb API](https://www.themoviedb.org/documentation/api). The API key is included in the source code for educational purposes:

```
API Key: de6ee22513b9ec1722f4a5c34693f4bf
```

> **Note:** For production apps, API keys should be stored securely using `BuildConfig` fields or a `local.properties` file that's excluded from version control.

---

## 📖 Learning Notes

All source code contains **detailed learning comments** explaining key Android and Java concepts:

- **Activities & Intents** — How screens navigate between each other
- **RecyclerView & Adapters** — Efficiently displaying scrollable lists
- **Retrofit & Callbacks** — Making asynchronous API calls
- **Glide** — Loading and caching images from URLs
- **SQLite & SQLiteOpenHelper** — Local database for users and favourites
- **SharedPreferences** — Storing simple key-value data (login state)
- **SHA-256 Password Hashing** — Security best practices
- **ViewHolder Pattern** — Optimizing list scrolling performance
- **Listener/Callback Interfaces** — Decoupling components

---

## 👥 Group Members

DIT Group Assignment — OD23COE

---

## 📄 License

This project is for educational purposes as part of the DIT Mobile Application Development course.

LOGIN CREDTS
username "john"
email "john@123.com"
psswrd "john@123"