package com.nitish.picsartclone

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.fragment.app.Fragment
import androidx.navigation.NavController
import androidx.navigation.Navigation
import androidx.navigation.fragment.NavHostFragment

class ToolsFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_tools, container, false)
        val btnCropRotate = view.findViewById<Button>(R.id.btnCropRotate)
        val btnFilters = view.findViewById<Button>(R.id.btnFilters)
        val btnText = view.findViewById<Button>(R.id.btnText)
        val btnRemoveBackground = view.findViewById<Button>(R.id.btnRemoveBackground)

        btnCropRotate.setOnClickListener {
            val navController = Navigation.findNavController(requireActivity(), R.id.navHost)
            navController.navigate(R.id.cropActivity)
        }
        btnFilters.setOnClickListener {
            val navController = Navigation.findNavController(requireActivity(), R.id.navHost)
            navController.navigate(R.id.filterActivity)
        }
        btnText.setOnClickListener {
            val navController = Navigation.findNavController(requireActivity(), R.id.navHost)
            navController.navigate(R.id.textEditorActivity)
        }
        btnRemoveBackground.setOnClickListener {
            val navController = Navigation.findNavController(requireActivity(), R.id.navHost)
            navController.navigate(R.id.backgroundRemovalActivity)
        }
        return view
    }
}