# 🚀 TryIt — Real-Time Collaborative Task Management (Android)

**TryIt** is a production-grade **Android application** that demonstrates **scalable mobile architecture**, **real-time data synchronization**, and **modern UI development** using **Jetpack Compose** and **Firebase**.

The project is intentionally built to reflect **FAANG-level Android engineering practices**, focusing on:

* Clean architecture
* State-driven UI
* Real-time systems
* Maintainability and extensibility

> **Target roles:** Android Intern · SDE-1 · Mobile Software Engineer

---

## ✨ Key Capabilities

### 👤 User & Identity

* User onboarding with persistent profiles
* Profile image upload via Firebase Storage
* UID-based identity resolution with name caching
* Reactive user state via `StateFlow`

### 📊 Boards, Lists & Cards

* Board-centric task organization
* Nested task lists and cards
* Card assignment to multiple users
* Color-safe ARGB persistence for UI consistency
* Deterministic sorting for stable UI rendering

### 🔄 Real-Time Synchronization

* Live Firestore listeners for instant updates
* Automatic UI recomposition on data change
* Optimized Firestore reads with in-memory caches
* Listener lifecycle cleanup to avoid leaks

### 🎨 UI & UX

* 100% Jetpack Compose UI
* Material 3 design system
* Explicit loading & error states
* Splash screen with lifecycle-aware delay

---

## 🧱 Architecture

```
Jetpack Compose (UI)
        ↓
ViewModels (State & Business Logic)
        ↓
Repository / Firestore Managers
        ↓
Firebase (Auth · Firestore · Storage)
```

### Design Decisions

* **MVVM** for separation of concerns
* **Single source of truth** per feature
* **StateFlow & Compose state** for predictable UI
* **Firestore logic isolated** from UI layer
* **Coroutine-based async** (no callbacks in UI)

---

## 🛠 Tech Stack

| Layer        | Technology                  |
| ------------ | --------------------------- |
| Language     | Kotlin                      |
| UI           | Jetpack Compose, Material 3 |
| Architecture | MVVM                        |
| State        | StateFlow, mutableState     |
| Backend      | Firebase Firestore          |
| Auth         | Firebase Authentication     |
| Storage      | Firebase Storage            |
| Async        | Kotlin Coroutines           |
| Images       | Coil                        |
| Navigation   | Navigation Compose          |

---

## 📸 Screenshots

<p align="center">
  <img src="https://raw.githubusercontent.com/Sourasamanta/ScreenShots/main/TryIt/TryIt0.jpeg" width="240" />
  <img src="https://raw.githubusercontent.com/Sourasamanta/ScreenShots/main/TryIt/TryIt0.5.jpeg" width="240" />
  <img src="https://raw.githubusercontent.com/Sourasamanta/ScreenShots/main/TryIt/TryIt1.jpeg" width="240" />
</p>

<p align="center">
  <img src="https://raw.githubusercontent.com/Sourasamanta/ScreenShots/main/TryIt/TryIt2.jpeg" width="240" />
  <img src="https://raw.githubusercontent.com/Sourasamanta/ScreenShots/main/TryIt/TryIt3.jpeg" width="240" />
  <img src="https://raw.githubusercontent.com/Sourasamanta/ScreenShots/main/TryIt/TryIt5.jpeg" width="240" />
</p>

---

## 🎥 Demo (240px)

<p align="center">
  <img src="https://raw.githubusercontent.com/Sourasamanta/ScreenShots/main/TryIt/TryItDemo.gif" width="240" />
</p>

---

## 🔐 Firebase Setup (Required)

This repository **does not include Firebase credentials**.
To run the project, you must configure your **own Firebase project**.

### Steps

1. Create a Firebase project at [https://console.firebase.google.com](https://console.firebase.google.com)
2. Enable:

   * **Firebase Authentication**
   * **Cloud Firestore**
   * **Firebase Storage**
3. Add an **Android app** to the Firebase project
4. Download `google-services.json`
5. Place it in:

   ```
   app/google-services.json
   ```
6. Sync the project and run

> 🔒 `google-services.json` is intentionally excluded from version control via `.gitignore` (security best practice).

---

## 📁 Project Structure

```
com.example.tryit
│
├── Screens/        # Compose UI (stateless where possible)
├── viewmodel/     # ViewModels (state + logic)
├── FireStore/     # Firestore data access layer
├── data/          # DTOs & UI models
├── storage/       # Firebase Storage utilities
├── navigation/    # Navigation graph
└── MainActivity.kt
```

---

## 🧪 Engineering Highlights

* Safe ARGB color serialization
* UID → Name resolution with cache
* Cascade deletes across collections
* Firestore listeners with lifecycle cleanup
* Deterministic state updates
* Explicit error propagation

---

## 📈 What This Demonstrates to Recruiters

* End-to-end Android app ownership
* Modern Compose-first development
* Real-time backend integration
* Scalable architecture decisions
* Production-level Firebase usage
* Code clarity over shortcuts

---

## 👨‍💻 Author

**Soura Samanta**
GitHub → [https://github.com/Sourasamanta](https://github.com/Sourasamanta)

---

## ⭐ Feedback

If you found this project useful or insightful, consider giving it a ⭐
Feedback and code reviews are welcome.
