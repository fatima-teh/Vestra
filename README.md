# VESTRA — Smart Personal Wardrobe & Outfit Recommendation App

**Organize. Style. Personalize.**

VESTRA is an intelligent Android application designed to simplify personal wardrobe management and everyday outfit selection. It combines digital wardrobe organization, smart outfit recommendations, outfit planning, and interactive 3D styling within a single mobile application.

## Project Information

| Information | Details |
|---|---|
| Developer | Fatima Tehreem |
| Roll Number | 242201073 |
| Semester | BSCS 5B |
| Course | Mobile App Development |
| Submitted To | Sir Uzair |
| Institute | KICSIT, IST Kahuta Campus |
| Project Type | Semester Project |
| Platform | Android |

## Project Objectives

- Simplify personal wardrobe management.
- Reduce the time spent selecting everyday outfits.
- Provide personalized outfit recommendations.
- Recommend clothing based on occasion, season, and color compatibility.
- Provide an interactive and user-friendly styling experience.
- Support personalized wardrobes for male and female users.

## Key Features

### 1. User Authentication

- User registration and login.
- Firebase Authentication integration.
- Password reset functionality.
- Personalized user accounts.
- User-specific wardrobe management.
- Persistent login support.

### 2. Digital Wardrobe

Users can create and manage their personal clothing collection digitally.

- Add, view, edit, and delete clothing items.
- Upload clothing images from the device.
- Organize clothes into different categories.
- Assign colors, occasions, and seasons.
- Search and filter wardrobe items.

### 3. AI Outfit Recommendation

VESTRA uses a rule-based recommendation engine to generate suitable outfit combinations from the user's existing wardrobe.

Recommendations consider:

- Color compatibility.
- Selected occasion.
- Seasonal suitability.
- Clothing categories.
- Outfit compatibility scores.

The recommendation system helps users discover different ways to style their existing clothes.

### 4. Manual Outfit Builder

Users can create personalized outfits by manually combining:

- Tops and dresses.
- Bottoms.
- Shoes.
- Accessories.

Created outfits can be saved for future use.

### 5. Smart 3D Dressing Room

An interactive 3D styling environment that allows users to explore different clothing color combinations on virtual avatars.

- Male and female 3D avatars.
- Interactive model rotation.
- Garment color customization.
- Wardrobe-based color selection.
- Real-time visual styling.

The 3D Dressing Room uses Google Filament for native 3D rendering.

### 6. Shake to Style

Users can shake their mobile device to discover a recommended outfit.

This feature uses the device's motion sensor to provide a more interactive styling experience.

### 7. Outfit Planner

Users can organize their outfits in advance by assigning saved outfits to specific dates.

This feature helps users prepare for university, formal events, casual outings, and everyday activities.

### 8. Saved Outfits and Favorites

- Save generated and manually created outfits.
- Mark preferred outfits as favorites.
- View previously saved combinations.
- Manage personal outfit collections.

### 9. User Profile

- Personalized account information.
- Wardrobe statistics.
- Saved outfit overview.
- Profile and account management.

## Technologies Used

| Technology | Purpose |
|---|---|
| Java | Application development |
| XML | User interface design |
| Android Studio | Development environment |
| Firebase Authentication | User authentication |
| Firebase | User-specific data synchronization |
| Google Filament | Interactive 3D rendering |
| GLB Models | Male and female 3D avatars |
| SharedPreferences | Local preferences and session management |
| JSON | Structured application data |
| Android Sensor API | Shake to Style functionality |
| Git and GitHub | Version control |

## Application Workflow

1. The user creates an account or logs in.
2. Clothing items are added to the digital wardrobe.
3. Each item is categorized by color, season, and occasion.
4. The user selects styling preferences.
5. The recommendation engine evaluates available clothing combinations.
6. Suitable outfits are generated with compatibility scores.
7. The user can save outfits, mark favorites, or plan future outfits.
8. The Smart 3D Dressing Room provides an interactive styling experience.

## Recommendation Engine

The recommendation engine follows a rule-based approach rather than relying on a paid external AI service.

It analyzes wardrobe items, evaluates color compatibility, checks occasion and seasonal suitability, and ranks possible outfit combinations according to their compatibility scores.

This approach provides personalized recommendations using the user's own clothing collection.

## User Interface and Experience

VESTRA features a premium, minimal fashion-inspired interface with a soft and elegant color palette.

| Color | Hex Code |
|---|---|
| Warm Ivory | #F7F4EE |
| Beige | #DED5C7 |
| Sage Green | #899582 |
| Charcoal | #343832 |
| Muted Terracotta | #B98268 |

The interface focuses on usability, consistency, readable typography, intuitive navigation, and responsive mobile layouts.

## Installation and Setup

1. Clone or download this repository.
2. Open the project in Android Studio.
3. Configure the required Firebase project settings.
4. Sync the Gradle dependencies.
5. Connect an Android device or launch an emulator.
6. Build and run the application.

### Minimum Requirements

- Android 7.0 (API Level 24) or above.
- Android Studio.
- Java development environment.
- Internet connection for Firebase services.

## Testing and Validation

The application includes input validation, error handling, and wardrobe management operations.

Development testing focused on:

- User authentication.
- Clothing CRUD operations.
- Outfit generation.
- Clothing image display and aspect ratios.
- Outfit saving and planning.
- Male and female avatar rendering.
- Shake detection.
- Navigation and mobile responsiveness.

Physical device testing was performed using a TECNO Camon 17.

## Future Enhancements

- Weather-based outfit recommendations.
- Advanced machine learning personalization.
- Cloud-based clothing image storage.
- Automated clothing recognition.
- Advanced virtual try-on functionality.

## Male and Female Wardrobe Support

VESTRA supports personalized wardrobes through separate user accounts.

The male wardrobe demonstration includes:

- Formal shirts and casual T-shirts.
- Formal trousers and denim jeans.
- Formal shoes and sneakers.

Users can generate formal and casual outfit combinations based on their wardrobe collection, color compatibility, occasion, and seasonal preferences.
## Conclusion

VESTRA provides a practical solution for everyday wardrobe organization and outfit selection. By integrating intelligent recommendations, digital wardrobe management, outfit planning, and interactive 3D visualization, the application delivers a personalized and modern mobile styling experience.

This project demonstrates the practical implementation of Android development, authentication, data management, recommendation algorithms, sensor integration, and 3D rendering.

---

**Developed by Fatima Tehreem**

BSCS 5B | Mobile App Development | Semester Project

**VESTRA — Style Made Simple.**
