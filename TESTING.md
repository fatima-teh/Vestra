# VESTRA — Application Testing and Validation

## Testing Overview

VESTRA uses functional testing and physical device testing to evaluate application usability, reliability, and responsiveness.

## Testing Environment

- Development IDE: Android Studio
- Programming Language: Java
- Test Device: TECNO Camon 17
- Platform: Android

## Functional Testing

| Test Area | Expected Result |
|---|---|
| User Registration | New account is created successfully |
| User Login | Registered users can access their accounts |
| Wardrobe Management | Clothing items can be added, edited, and deleted |
| AI Recommendations | Suitable outfit combinations are generated |
| Manual Outfit Builder | Users can create customized outfits |
| Saved Outfits | Outfit combinations are stored for future use |
| Outfit Planner | Outfits can be assigned to selected dates |
| Smart Dressing Room | Male and female avatars render correctly |
| Shake to Style | Device movement triggers outfit recommendations |
| Image Display | Complete clothing images appear without cropping |

## Error Handling

- Validation of required input fields.
- Handling invalid login credentials.
- Notifications when insufficient clothing items are available.
- Handling unavailable clothing images.

## User Interface Testing

The application is evaluated for readable typography, consistent navigation, image proportions, responsive layouts, and ease of use.

## Final Validation

Before release, all core features should be verified on a physical Android device, including account authentication, data persistence, outfit generation, and 3D model rendering.
