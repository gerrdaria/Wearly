package com.studiowardrobe.closet.ui

import android.os.Bundle
import android.view.View
import com.studiowardrobe.closet.R

class AboutFragment :
    BaseScreen(R.layout.fragment_about) {

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        click(R.id.btn_back) {

            parentFragmentManager.popBackStack()
        }
    }
}