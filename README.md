<p align="center">
  <img src="app/src/main/res/drawable/vestra_logo.png" width="160" alt="VESTRA Logo" />
</p>

<h1 align="center">V E S T R A</h1>

<p align="center">
  <b>Smart Personal Wardrobe & Outfit Recommendation App</b><br />
  <i>Organize. Style. Personalize.</i>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Language-Java-007396?style=for-the-badge&logo=java&logoColor=white" alt="Java" />
  <img src="https://img.shields.io/badge/Backend-Firebase-FFCA28?style=for-the-badge&logo=firebase&logoColor=black" alt="Firebase" />
  <img src="https://img.shields.io/badge/3D%20Engine-Google%20Filament-4285F4?style=for-the-badge&logo=google&logoColor=white" alt="Google Filament" />
  <img src="https://img.shields.io/badge/Min%20SDK-API%2024%20(7.0)-blueviolet?style=for-the-badge" alt="Min SDK" />
</p>

---

> **VESTRA** is an intelligent Android application designed to elevate personal wardrobe management and simplify daily outfit selection. Combining digital wardrobe cataloging, rule-based AI outfit recommendations, interactive 3D virtual avatars, and outfit calendar scheduling into a single seamless, modern mobile experience.

---

## 📋 Project Information

| Attribute | Details |
| :--- | :--- |
| **Developer** | Fatima Tehreem |
| **Roll Number** | `242201073` |
| **Semester** | BSCS 5B |
| **Course** | Mobile App Development |
| **Submitted To** | Sir Uzair |
| **Institute** | KICSIT, IST Kahuta Campus |
| **Project Type** | Semester Project |
| **Target Platform** | Android (API 24+) |

---

## ✨ Key Features

### 🔐 1. User Authentication & Security
- Secure registration and login powered by **Firebase Authentication**.
- Google Sign-In and Credential Manager integration.
- Password recovery and persistent session support (`Keep Me Logged In`).
- Isolated per-user wardrobe and preference data storage.

### 👔 2. Digital Wardrobe Cataloging
- Add, view, edit, and delete clothing items digitally.
- Upload high-resolution clothing images from device storage or camera.
- Categorize by tops, bottoms, dresses, shoes, and accessories.
- Tag items with color profiles, seasonal suitability, and occasion types.
- Instant search, filtering, and wardrobe inventory tracking.

### 🤖 3. Smart Outfit Recommendation Engine
- Rule-based recommendation algorithm evaluating existing wardrobe items.
- Multi-factor scoring analyzing:
  - **Color Harmony**: Color wheel and contrast compatibility matching.
  - **Occasion Matching**: Formal, casual, academic, or party appropriateness.
  - **Seasonal Suitability**: Summer, winter, spring, or fall alignment.
  - **Category Synergy**: Top + Bottom + Shoes structural balance.
- Ranks candidate combinations with compatibility percentage scores.

### 👗 4. Manual Outfit Builder & Custom Styling
- Interactive canvas to mix and match individual wardrobe items manually.
- Save created combinations into personal outfit collections for future use.

### 🎨 5. Smart 3D Dressing Room
- Interactive 3D styling environment powered by **Google Filament** and WebGL renderer.
- Photorealistic **Male** and **Female 3D GLB Avatars**.
- Real-time 360° model rotation, pan, zoom, and dynamic lighting controls.
- Customized material color customization based on avatar mesh structure:
  - **Male Avatar (`avatar.glb`)**: Supports **independent top (shirt) and bottom (trousers) color customization** through separate material meshes (`shirt_material` and `trousers_material`).
  - **Female Avatar (`female_avatar.glb`)**: Uses a **shared outfit material mesh** (`female_casualsuit01`) for unified garment color updates across the outfit.

### 📳 6. Shake to Style
- Motion-activated outfit discovery using the device's **Accelerometer Sensor**.
- Shaking the device instantly generates a fresh randomized outfit recommendation.

### 📅 7. Outfit Planner & Calendar
- Assign saved outfits to specific dates on an integrated calendar planner.
- Prepare outfits in advance for university, formal meetings, and events.

### ⭐ 8. Saved Outfits & Favorites
- Bookmark top recommendations and custom creations.
- Sync favorites seamlessly across devices via **Cloud Firestore**.

---

## 🚻 Male & Female Wardrobe Support

VESTRA supports personalized wardrobes tailored for both male and female profiles through isolated user accounts.

- **Male Wardrobe Collection & Avatar Customization**:
  - Formal shirts, casual T-shirts, and sweaters paired with formal trousers, chinos, or jeans.
  - Independent top and bottom color styling on the 3D male avatar via distinct shirt and trousers material meshes.
- **Female Wardrobe Collection & Avatar Customization**:
  - Blouses, casual tops, dresses, skirts, trousers, and outerwear.
  - Unified outfit color styling on the 3D female avatar using a shared suit material mesh (`female_casualsuit01`).

Users can generate formal, semi-formal, and casual outfit combinations dynamically based on their personalized wardrobe collection, color compatibility rules, occasion, and seasonal preferences.

---

## 🛠️ Technology Stack

| Domain | Technology / Library | Purpose |
| :--- | :--- | :--- |
| **Core Language** | Java (JDK 11) | Native application logic |
| **UI Design** | XML Layouts & Material Design 3 | Elegant, responsive user interfaces |
| **Authentication** | Firebase Auth & Credential Manager | Account management & Google Sign-In |
| **Cloud Database** | Cloud Firestore | User wardrobe & outfit sync |
| **3D Rendering** | Google Filament & WebGL (Three.js) | Native & web avatar rendering |
| **3D Assets** | Binary glTF (`.glb`) | Male and female virtual avatars |
| **Sensors** | Android SensorManager (Accelerometer) | Motion-triggered "Shake to Style" |
| **Local Storage** | SharedPreferences & WebView AssetLoader | Session state & offline asset loading |
| **Build System** | Gradle (Kotlin DSL) | Dependency management & compilation |

---

## 🎨 Color Palette & Design System

VESTRA features a minimalist fashion-inspired visual theme with a warm, natural color palette:

| Color | Hex Code | Visual Preview | Description |
| :--- | :--- | :---: | :--- |
| **Warm Ivory** | `#F7F4EE` | `████████` | Background & container fill |
| **Beige** | `#DED5C7` | `████████` | Secondary cards & subtle dividers |
| **Sage Green** | `#899582` | `████████` | Primary buttons & accent highlights |
| **Charcoal** | `#343832` | `████████` | Primary text & high-contrast elements |
| **Muted Terracotta** | `#B98268` | `████████` | Badges, alerts & secondary accents |

---

## 🔄 Application Workflow

```mermaid
graph TD
    A[User Registration / Login] --> B[Digital Wardrobe Management]
    B --> C{Styling Choice}
    C -->|AI Engine| D[Rule-Based Recommendation Engine]
    C -->|Manual| E[Custom Outfit Builder]
    C -->|Motion| F[Shake to Style Discovery]
    C -->|3D Virtual| G[Smart 3D Dressing Room Avatar]
    D --> H[Compatibility Scoring & Outfit Output]
    E --> H
    F --> H
    G --> H
    H --> I[Save to Favorites & Schedule on Calendar]
```

---

## 📁 Related Documentation

- 📐 **[ARCHITECTURE.md](ARCHITECTURE.md)**: System design, layer separation, and component architecture details.
- 🧪 **[TESTING.md](TESTING.md)**: Test environments, functional verification matrix, and device validation reports.

---

## ⚙️ Installation & Setup

1. **Clone the repository**:
   ```bash
   git clone https://github.com/fatima-teh/Vestra.git
   cd Vestra
   ```

2. **Open in Android Studio**:
   - Launch Android Studio (Ladybug or newer recommended).
   - Select **Open an existing Android Studio project** and choose the `Vestra` directory.

3. **Firebase Configuration**:
   - Ensure `google-services.json` is located in the `app/` directory.

4. **Build & Run**:
   - Sync project with Gradle files (`Sync Project with Gradle Files`).
   - Connect a physical device (API 24+) or launch an emulator.
   - Click **Run `app`** (`Shift + F10`).

---

## 🚀 Future Roadmap

- 🌦️ **Weather Integration**: Dynamic recommendations based on real-time local weather reports.
- 🧠 **On-Device Machine Learning**: Advanced ML kit for automated clothing item detection and color extraction.
- ☁️ **Cloud Image Storage**: High-resolution image hosting for expanded digital wardrobes.
- 👓 **AR Try-On Support**: Augmented Reality preview of clothing garments on physical camera feed.

---

<hr />

<p align="center">
  Developed with ❤️ by <b>Fatima Tehreem</b><br />
  BSCS 5B • Mobile App Development • KICSIT (IST Kahuta Campus)<br />
  <i><b>VESTRA</b> — Style Made Simple.</i>
</p>
