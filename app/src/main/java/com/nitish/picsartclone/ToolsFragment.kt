package com.nitish.picsartclone

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.fragment.app.Fragment

class ToolsFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_tools, container, false)

        val btnCropRotate = view.findViewById<Button>(R.id.btnCropRotate)
        val btnFilters = view.findViewById<Button>(R.id.btnFilters)
        val btnText = view.findViewById<Button>(R.id.btnText)
        val btnRemoveBackground = view.findViewById<Button>(R.id.btnRemoveBackground)

        btnCropRotate.setOnClickListener {
            // Handle Crop & Rotate logic
        }

        btnFilters.setOnClickListener {
            // Handle Filters logic
        }

        btnText.setOnClickListener {
            // Handle Text logic
        }

        btnRemoveBackground.setOnClickListener {
            // Handle Remove Background logic
        }

        return view
    }
}