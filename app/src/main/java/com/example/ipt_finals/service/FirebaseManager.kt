package com.example.ipt_finals.service

import android.util.Log
import com.example.ipt_finals.model.Booking
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseManager {

    private const val TAG = "FirebaseManager"

    private val isFirebaseAvailable: Boolean
        get() {
            return try {
                FirebaseAuth.getInstance()
                FirebaseDatabase.getInstance()
                true
            } catch (e: Exception) {
                Log.w(TAG, "Firebase SDK not initialized with google-services.json; operating in local fallback mode.", e)
                false
            }
        }

    val currentUserEmail: String
        get() {
            return if (isFirebaseAvailable && FirebaseAuth.getInstance().currentUser != null) {
                FirebaseAuth.getInstance().currentUser?.email ?: "traveler@skywings.com"
            } else {
                "guest@skywings.com"
            }
        }

    val currentUserId: String
        get() {
            return if (isFirebaseAvailable && FirebaseAuth.getInstance().currentUser != null) {
                FirebaseAuth.getInstance().currentUser!!.uid
            } else {
                ""
            }
        }

    fun isLoggedIn(): Boolean {
        return isFirebaseAvailable && FirebaseAuth.getInstance().currentUser != null
    }

    // AUTHENTICATION: Sign Up
    fun registerUser(
        email: String,
        pass: String,
        name: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        if (!isFirebaseAvailable) {
            onResult(false, "Firebase is not initialized. Please check google-services.json.")
            return
        }

        try {
            FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, pass)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val user = FirebaseAuth.getInstance().currentUser
                        val profileUpdates = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                            .setDisplayName(name)
                            .build()
                        user?.updateProfile(profileUpdates)
                        onResult(true, "Registration successful!")
                    } else {
                        val errorMessage = task.exception?.localizedMessage ?: "Registration failed."
                        onResult(false, errorMessage)
                    }
                }
        } catch (e: Exception) {
            onResult(false, e.localizedMessage ?: "An unexpected error occurred.")
        }
    }

    // AUTHENTICATION: Sign In
    fun loginUser(
        email: String,
        pass: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        if (!isFirebaseAvailable) {
            onResult(false, "Firebase is not initialized. Please check google-services.json.")
            return
        }

        try {
            FirebaseAuth.getInstance().signInWithEmailAndPassword(email, pass)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        onResult(true, "Welcome back to SkyWings!")
                    } else {
                        val errorMessage = task.exception?.localizedMessage ?: "Authentication failed."
                        onResult(false, errorMessage)
                    }
                }
        } catch (e: Exception) {
            onResult(false, e.localizedMessage ?: "An unexpected error occurred.")
        }
    }

    // AUTHENTICATION: Sign Out
    fun logoutUser() {
        if (isFirebaseAvailable) {
            try {
                FirebaseAuth.getInstance().signOut()
            } catch (e: Exception) {
                Log.e(TAG, "Signout exception", e)
            }
        }
    }

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    // CRUD: CREATE Booking (Firestore)
    fun createBooking(booking: Booking, onResult: (Boolean, String?) -> Unit) {
        val uid = currentUserId
        if (uid.isEmpty()) {
            onResult(false, "User not authenticated")
            return
        }
        val bookingId = db.collection("users").document(uid).collection("bookings").document().id
        booking.bookingId = bookingId
        booking.userId = uid

        db.collection("users").document(uid).collection("bookings").document(bookingId)
            .set(booking)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, "Flight ticket successfully booked!")
                } else {
                    onResult(false, task.exception?.localizedMessage ?: "Booking failed")
                }
            }
    }

    // CRUD: READ Bookings for current authenticated user (Firestore Snapshot Listener)
    fun getUserBookings(onResult: (List<Booking>) -> Unit) {
        val uid = currentUserId
        if (uid.isEmpty()) {
            onResult(emptyList())
            return
        }
        db.collection("users").document(uid).collection("bookings")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onResult(emptyList())
                    return@addSnapshotListener
                }
                val list = mutableListOf<Booking>()
                if (snapshot != null) {
                    for (doc in snapshot.documents) {
                        val b = doc.toObject(Booking::class.java)
                        if (b != null) {
                            list.add(b)
                        }
                    }
                }
                onResult(list.sortedByDescending { it.createdAt })
            }
    }

    // CRUD: UPDATE Booking (Firestore)
    fun updateBooking(booking: Booking, onResult: (Boolean, String?) -> Unit) {
        val uid = currentUserId
        if (uid.isEmpty()) {
            onResult(false, "User not authenticated")
            return
        }
        db.collection("users").document(uid).collection("bookings").document(booking.bookingId)
            .set(booking)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, "Booking details updated successfully!")
                } else {
                    onResult(false, task.exception?.localizedMessage ?: "Update failed")
                }
            }
    }

    // CRUD: DELETE Booking (Cancel Flight - Firestore)
    fun deleteBooking(bookingId: String, onResult: (Boolean, String?) -> Unit) {
        val uid = currentUserId
        if (uid.isEmpty()) {
            onResult(false, "User not authenticated")
            return
        }
        db.collection("users").document(uid).collection("bookings").document(bookingId)
            .delete()
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, "Booking cancelled successfully.")
                } else {
                    onResult(false, task.exception?.localizedMessage ?: "Cancellation failed")
                }
            }
    }
}
