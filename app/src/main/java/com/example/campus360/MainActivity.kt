package com.example.campus360

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.campus360.data.MockData

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: CampusAdapter
    // We load the list from your MockData file
    private val fullList = MockData.locationList

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // This line connects to the XML file you created in layout/activity_main.xml
        setContentView(R.layout.activity_main)
        android.util.Log.d("CHECK_DATA", "List Size: ${fullList.size}")

        // 1. Setup the List (RecyclerView)
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        // Setup the adapter to handle clicks
        adapter = CampusAdapter(fullList) { selectedLocation ->
            Toast.makeText(this, "Clicked: ${selectedLocation.name}", Toast.LENGTH_SHORT).show()
        }
        recyclerView.adapter = adapter

        // 2. Setup the Search Bar Logic
        val searchBar = findViewById<EditText>(R.id.searchBar)
        searchBar.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                filter(s.toString())
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    // Helper function to filter the list when typing
    private fun filter(query: String) {
        val filteredList = fullList.filter { location ->
            location.name.contains(query, ignoreCase = true) ||
                    location.type.contains(query, ignoreCase = true)
        }
        adapter.updateList(filteredList)
    }
}