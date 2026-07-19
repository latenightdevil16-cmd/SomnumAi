package com.example.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class DiningHallRepository {
    private val db = FirebaseDatabase.getInstance()
    private val studentsRef = db.getReference("students")
    private val mealStatusRef = db.getReference("mealStatus")
    private val bulletinRef = db.getReference("bulletin")

    fun observeStudents(): Flow<List<Student>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<Student>()
                for (child in snapshot.children) {
                    val id = child.key ?: continue
                    val name = child.child("name").getValue(String::class.java) ?: ""
                    val pickedUp = child.child("pickedUp").getValue(Boolean::class.java) ?: false
                    val isAdmin = child.child("isAdmin").getValue(Boolean::class.java) ?: false
                    list.add(Student(id = id, name = name, pickedUp = pickedUp, isAdmin = isAdmin))
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                // Ignore errors
            }
        }
        studentsRef.addValueEventListener(listener)
        awaitClose { studentsRef.removeEventListener(listener) }
    }

    fun observeMealStatus(): Flow<MealStatus> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val text = snapshot.child("text").getValue(String::class.java) ?: "Not set yet"
                val updatedAt = snapshot.child("updatedAt").getValue(Long::class.java)
                trySend(MealStatus(text = text, updatedAt = updatedAt))
            }

            override fun onCancelled(error: DatabaseError) {
                // Ignore errors
            }
        }
        mealStatusRef.addValueEventListener(listener)
        awaitClose { mealStatusRef.removeEventListener(listener) }
    }

    fun observeBulletin(): Flow<List<BulletinPost>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<BulletinPost>()
                for (child in snapshot.children) {
                    val id = child.key ?: continue
                    val author = child.child("author").getValue(String::class.java) ?: ""
                    val text = child.child("text").getValue(String::class.java) ?: ""
                    val status = child.child("status").getValue(String::class.java) ?: "pending"
                    val timestamp = child.child("timestamp").getValue(Long::class.java) ?: 0L
                    list.add(BulletinPost(id = id, author = author, text = text, status = status, timestamp = timestamp))
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                // Ignore errors
            }
        }
        bulletinRef.addValueEventListener(listener)
        awaitClose { bulletinRef.removeEventListener(listener) }
    }

    fun setMealStatus(text: String) {
        val updates = mapOf(
            "text" to text,
            "updatedAt" to System.currentTimeMillis()
        )
        mealStatusRef.setValue(updates)
    }

    fun setStudentPickup(studentId: String, pickedUp: Boolean) {
        studentsRef.child(studentId).child("pickedUp").setValue(pickedUp)
    }

    fun submitBulletinPost(author: String, text: String, autoApprove: Boolean = false) {
        val newRef = bulletinRef.push()
        val post = mapOf(
            "author" to author,
            "text" to text,
            "status" to if (autoApprove) "approved" else "pending",
            "timestamp" to System.currentTimeMillis()
        )
        newRef.setValue(post)
    }

    fun approveBulletinPost(postId: String) {
        bulletinRef.child(postId).child("status").setValue("approved")
    }

    fun rejectOrDeleteBulletinPost(postId: String) {
        bulletinRef.child(postId).removeValue()
    }

    fun addStudent(name: String) {
        val newRef = studentsRef.push()
        val student = mapOf(
            "name" to name,
            "pickedUp" to false,
            "isAdmin" to false
        )
        newRef.setValue(student)
    }

    fun removeStudent(studentId: String) {
        studentsRef.child(studentId).removeValue()
    }

    fun promoteToAdmin(targetId: String, currentAdminId: String) {
        studentsRef.child(targetId).child("isAdmin").setValue(true)
        studentsRef.child(currentAdminId).child("isAdmin").setValue(false)
    }

    fun claimAdminBootstrap(name: String) {
        val newRef = studentsRef.push()
        val student = mapOf(
            "name" to name,
            "pickedUp" to false,
            "isAdmin" to true
        )
        newRef.setValue(student)
    }
}
