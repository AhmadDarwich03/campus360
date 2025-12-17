package com.example.campus360

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.fragment.app.Fragment

class MapFragment : Fragment() {

    private var floorMapImageView: ImageView? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_map, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        floorMapImageView = view.findViewById(R.id.floorMap)

        updateFloor(1)


        val btnFloor1: Button? = view.findViewById(R.id.btnFloor1)
        val btnFloor2: Button? = view.findViewById(R.id.btnFloor2)
        val btnFloor3: Button? = view.findViewById(R.id.btnFloor3)

        btnFloor1?.setOnClickListener { updateFloor(1) }
        btnFloor2?.setOnClickListener { updateFloor(2) }
        btnFloor3?.setOnClickListener { updateFloor(3) }
    }

    fun updateFloor(floor: Int) {
        val drawableRes = getDrawableForFloor(floor)
        floorMapImageView?.setImageResource(drawableRes)

        // makes UI testing possible
        floorMapImageView?.tag = drawableRes
    }

    @DrawableRes
    private fun getDrawableForFloor(floor: Int): Int {
        return when (floor) {
            1 -> R.drawable.map_hus_j_plan1_clean
            2 -> R.drawable.map_hus_h_plan2_clean
            3 -> R.drawable.map_hus_j_plan3_clean
            else -> R.drawable.map_hus_j_plan1_clean
        }
    }
}
