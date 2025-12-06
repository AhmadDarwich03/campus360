package com.example.campus360

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.campus360.data.MockData
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: CampusAdapter
    private val fullList = MockData.locationList
    private lateinit var bottomNav: BottomNavigationView // Declare globally to save state

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // --- SETUP HOME SCREEN ---
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = CampusAdapter(fullList) { selectedLocation ->
            Toast.makeText(this, "Navigating to: ${selectedLocation.name}", Toast.LENGTH_SHORT).show()
        }
        recyclerView.adapter = adapter

        val searchBar = findViewById<EditText>(R.id.searchBar)
        searchBar.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { filter(s.toString()) }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // --- SETUP UI REFERENCES ---
        val homeContainer = findViewById<LinearLayout>(R.id.home_container)
        val settingsContainer = findViewById<ScrollView>(R.id.settings_container)
        bottomNav = findViewById(R.id.bottom_navigation)

        // --- SETTINGS LOGIC ---
        val switchDarkMode = findViewById<SwitchMaterial>(R.id.switchDarkMode)

        // Fix: Set the switch position based on the current system mode
        val currentNightMode = AppCompatDelegate.getDefaultNightMode()
        switchDarkMode.isChecked = currentNightMode == AppCompatDelegate.MODE_NIGHT_YES

        switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }

        // --- BOTTOM NAVIGATION LOGIC ---
        bottomNav.setOnItemSelectedListener { item ->
            when(item.itemId) {
                R.id.nav_home -> {
                    homeContainer.visibility = View.VISIBLE
                    settingsContainer.visibility = View.GONE
                    true
                }
                R.id.nav_map -> {
                    Toast.makeText(this, "Map Coming Soon!", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.nav_saved -> {
                    Toast.makeText(this, "Saved Items Coming Soon!", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.nav_settings -> {
                    homeContainer.visibility = View.GONE
                    settingsContainer.visibility = View.VISIBLE
                    true
                }
                else -> false
            }
        }

        // --- RESTORE STATE (Fixes the reset issue) ---
        if (savedInstanceState != null) {
            val savedTabId = savedInstanceState.getInt("SELECTED_TAB", R.id.nav_home)
            bottomNav.selectedItemId = savedTabId // This triggers the listener above automatically!
        }
    }

    // This saves the current tab ID before the app restarts
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("SELECTED_TAB", bottomNav.selectedItemId)
    }

    private fun filter(query: String) {
        val filteredList = fullList.filter { location ->
            location.name.contains(query, ignoreCase = true) ||
                    location.type.contains(query, ignoreCase = true)
        }
        val emptyView = findViewById<LinearLayout>(R.id.empty_view)
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)

        if (filteredList.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyView.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyView.visibility = View.GONE
            adapter.updateList(filteredList)
        }
    }
}