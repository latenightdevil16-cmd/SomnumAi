package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ui.DiningHallViewModel
import com.example.ui.MainLayout
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.database.FirebaseDatabase

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Firebase manually with the project's direct config
        if (FirebaseApp.getApps(this).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApiKey("AIzaSyBUnO_5mTukoE6K7QPN_IKmnkZWWHeHzcM")
                .setApplicationId("1:808298156461:android:1db3106ce6e9a4781a1124")
                .setDatabaseUrl("https://ma-mas-meals-database-default-rtdb.asia-southeast1.firebasedatabase.app")
                .setProjectId("ma-mas-meals-database")
                .build()
            FirebaseApp.initializeApp(this, options)
            
            try {
                FirebaseDatabase.getInstance().setPersistenceEnabled(true)
            } catch (e: Exception) {
                // Ignore if already configured
            }
        }

        val viewModel = ViewModelProvider(this)[DiningHallViewModel::class.java]

        setContent {
            MainLayout(viewModel = viewModel)
        }
    }
}
