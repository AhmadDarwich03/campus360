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
        // Lie ce fragment au fichier fragment_map.xml
        return inflater.inflate(R.layout.fragment_map, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Récupérer l’ImageView de la carte
        floorMapImageView = view.findViewById(R.id.floorMap)

        // ➜ Par défaut, on affiche l'étage 1 (exemple)
        updateFloor(1)

        // -----------------------------
        // TEST : Boutons pour changer d’étage
        // -----------------------------

        val btnFloor1: Button? = view.findViewById(R.id.btnFloor1)
        val btnFloor2: Button? = view.findViewById(R.id.btnFloor2)
        val btnFloor3: Button? = view.findViewById(R.id.btnFloor3)

        btnFloor1?.setOnClickListener { updateFloor(1) }
        btnFloor2?.setOnClickListener { updateFloor(2) }
        btnFloor3?.setOnClickListener { updateFloor(3) }
    }

    /** Met à jour l’image de fond en fonction de l’étage */
    fun updateFloor(floor: Int) {
        val drawableRes = getDrawableForFloor(floor)
        floorMapImageView?.setImageResource(drawableRes)

        // makes UI testing possible
        floorMapImageView?.tag = drawableRes
    }

    /** Associe un numéro d’étage à l’image correspondante */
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
