# Linkage Airlines: Technical Project Documentation
**System Architecture, Data Model, and Implementation Specification**

---

## 1. Executive Summary
**Linkage Airlines** is a mobile airline booking and flight management application developed for Android. The system provides secure user authentication, a flight catalog discovery interface, and a full suite of CRUD (Create, Read, Update, Delete) operations backed by **Firebase Cloud Firestore** and **Firebase Authentication**.

---

## 2. System Design Choices

### 2.1 User Interface & Visual Aesthetics
- **Theme Palette**: Designed with an aviation-inspired professional palette featuring Deep Sky Orange/Navy (`#E65100`), clean card surfaces (`#FFFFFF`), and neutral background tones (`#FFF8F6`).
- **Boarding Pass Paradigm**: Booked tickets are formatted to resemble digital boarding passes, presenting flight numbers, route codes (`Origin ➔ Destination`), passenger names, seat assignments, cabin classes, and confirmation status badges.
- **Navigation Model**: Implements tabbed navigation separating **Explore Flights** (catalog discovery) from **My Bookings** (active ticket management).

### 2.2 Architecture & Engineering Patterns
- **ViewBinding**: Utilized across all activities and dialogs for type-safe view references, eliminating boilerplate code and null-pointer risks.
- **Service Abstraction (`FirebaseManager`)**: Centralized architecture managing authentication state and Cloud Firestore asynchronous listeners.

---

## 3. Authentication & Security Model
- **Firebase Authentication**: Handles secure user sign-up and sign-in using email and password credentials.
- **Route Protection (Auth Guard)**: `MainActivity` enforces an authentication check upon initialization (`FirebaseManager.isLoggedIn()`). Unauthenticated sessions are immediately redirected to `LoginActivity`.
- **Firestore Security Rules**: Database access is secured via user-isolation rules ensuring authenticated users can only read and write their own records:
  ```javascript
  match /users/{userId}/{document=**} {
    allow read, write: if request.auth != null && request.auth.uid == userId;
  }
  ```

---

## 4. Data Model & Database Structure (Tree Model)

Data is stored in **Cloud Firestore** utilizing a hierarchical document and collection tree structure. Each authenticated user owns an isolated subcollection of flight bookings.

### Firestore Database Tree Structure
```text
root/
 └── users/
      └── {userId} (Firebase Auth UID)
           └── bookings/
                └── {bookingId}
                     ├── bookingId: String
                     ├── userId: String
                     ├── flightNumber: String
                     ├── origin: String
                     ├── destination: String
                     ├── departureDate: String
                     ├── departureTime: String
                     ├── passengerName: String
                     ├── seatNumber: String
                     ├── cabinClass: String
                     ├── price: String
                     ├── status: String
                     └── createdAt: Long
```

---

## 5. Data-Flow Architecture

The following sequence outlines the system data-flow during application runtime:

1. **Authentication Flow**: User enters credentials in `LoginActivity` ➔ `FirebaseManager` calls Firebase Auth ➔ Upon success, session token and `UID` are established ➔ App navigates to `MainActivity`.
2. **Create Flow**: User selects a flight and submits booking details ➔ `FirebaseManager` generates a unique document ID in `users/{uid}/bookings` ➔ Firestore persists the `Booking` object.
3. **Read Flow**: `MainActivity` attaches a realtime snapshot listener (`addSnapshotListener`) to `users/{uid}/bookings` ➔ Firestore streams booking updates ➔ `BookingAdapter` populates the RecyclerView.
4. **Update/Delete Flow**: User edits or cancels a ticket ➔ `FirebaseManager` executes `.set()` or `.delete()` on the specific Firestore document reference ➔ UI updates in real-time.

---

## 6. CRUD Functionality Specification

| Operation | Trigger Action | Technical Implementation |
| :--- | :--- | :--- |
| **CREATE** | Tap **"Book Flight"** on a destination card | Opens `dialog_book_flight.xml`, captures passenger input, assigns auto-generated document ID, and writes record to `users/{uid}/bookings`. |
| **READ** | Navigate to **"My Bookings"** tab | Attaches a realtime snapshot listener to `users/{uid}/bookings`, sorting records by timestamp (`createdAt`). |
| **UPDATE** | Tap **"Edit Ticket"** on a booking card | Opens `dialog_edit_booking.xml`, prepopulates current ticket data, and overwrites the document in Firestore upon confirmation. |
| **DELETE** | Tap **"Cancel Ticket"** on a booking card | Prompts confirmation dialog and executes `.delete()` on the target booking document reference. |
