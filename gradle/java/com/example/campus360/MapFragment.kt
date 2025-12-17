
package com.example.campus360

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
        // on gonfle le layout fragment_map.xml
        return inflater.inflate(R.layout.fragment_map, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        floorMapImageView = view.findViewById(R.id.floorMap)

        // étage par défaut au démarrage, par exemple 1
        updateFloor(1)
    }

    /**
     * Met à jour l'image de fond en fonction de l'étage.
     * @param floor Numéro d'étage (à adapter à votre modèle : 1,2,3…)
     */
    fun updateFloor(floor: Int) {
        val drawableRes = getDrawableForFloor(floor)
        floorMapImageView?.setImageResource(drawableRes)
    }

    @DrawableRes
    private fun getDrawableForFloor(floor: Int): Int {
        return when (floor) {
            1 -> R.drawable.map_hus_j_plan1_clean   // Rez-de-chaussée par ex.
            2 -> R.drawable.map_hus_h_plan2_clean   // 1er étage
            3 -> R.drawable.map_hus_j_plan3_clean   // 2e étage
            else -> R.drawable.map_hus_j_plan1_clean
        }
    }
}

/**
 * package com.example.campus360
 *
 * import android.os.Bundle
 * import androidx.fragment.app.Fragment
 * import android.view.LayoutInflater
 * import android.view.View
 * import android.view.ViewGroup
 *
 * // TODO: Rename parameter arguments, choose names that match
 * // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
 * private const val ARG_PARAM1 = "param1"
 * private const val ARG_PARAM2 = "param2"
 *
 * /**
 *  * A simple [Fragment] subclass.
 *  * Use the [MapFragment.newInstance] factory method to
 *  * create an instance of this fragment.
 *  */
 * class MapFragment : Fragment() {
 *     // TODO: Rename and change types of parameters
 *     private var param1: String? = null
 *     private var param2: String? = null
 *
 *     override fun onCreate(savedInstanceState: Bundle?) {
 *         super.onCreate(savedInstanceState)
 *         arguments?.let {
 *             param1 = it.getString(ARG_PARAM1)
 *             param2 = it.getString(ARG_PARAM2)
 *         }
 *     }
 *
 *     override fun onCreateView(
 *         inflater: LayoutInflater, container: ViewGroup?,
 *         savedInstanceState: Bundle?
 *     ): View? {
 *         // Inflate the layout for this fragment
 *         return inflater.inflate(R.layout.fragment_map, container, false)
 *     }
 *
 *     companion object {
 *         /**
 *          * Use this factory method to create a new instance of
 *          * this fragment using the provided parameters.
 *          *
 *          * @param param1 Parameter 1.
 *          * @param param2 Parameter 2.
 *          * @return A new instance of fragment MapFragment.
 *          */
 *         // TODO: Rename and change types and number of parameters
 *         @JvmStatic
 *         fun newInstance(param1: String, param2: String) =
 *             MapFragment().apply {
 *                 arguments = Bundle().apply {
 *                     putString(ARG_PARAM1, param1)
 *                     putString(ARG_PARAM2, param2)
 *                 }
 *             }
 *     }
 * }
 *
 */
