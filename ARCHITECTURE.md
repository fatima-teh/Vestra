# VESTRA — Application Architecture

## Overview

VESTRA is a native Android application developed using Java and XML. Its architecture separates user interface, application logic, data management, and 3D rendering.

## Main Components

### Presentation Layer

Manages application screens, user interactions, navigation, and clothing previews.

### Recommendation Engine

Generates personalized outfit combinations based on clothing categories, color compatibility, occasion, and season.

### Data Management

Manages user-specific wardrobe items, saved outfits, favorites, and outfit planning.

### Authentication

Uses Firebase Authentication to manage user registration, login, and account security.

### 3D Rendering

Uses Google Filament and GLB models to provide interactive male and female avatars for garment color customization.

## Application Flow

User Authentication → Digital Wardrobe → Outfit Recommendation → Outfit Selection → Save or Plan Outfit

## Design Approach

The application focuses on modular development, usability, personalized styling, and maintainable Java code.
