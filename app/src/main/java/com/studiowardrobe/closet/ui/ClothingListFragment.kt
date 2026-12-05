package com.studiowardrobe.closet.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import com.studiowardrobe.closet.R

abstract class ClothingListFragment(
    layoutId: Int,
    private val wardrobeOnly: Boolean
) : BaseScreen(layoutId) {

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        val allClothes =
            if (wardrobeOnly) {
                db.getWardrobe(userId)
            } else {
                db.getCatalog()
            }

        v<TextView>(R.id.tv_title).text =
            if (wardrobeOnly) {
                "Мой гардероб"
            } else {
                "Каталог одежды"
            }

        val search = v<EditText>(R.id.et_search)

        val category =
            v<Spinner>(R.id.sp_category)

        val color =
            v<Spinner>(R.id.sp_color)

        val season =
            v<Spinner>(R.id.sp_season)

        val catalog = db.getCatalog()

        setupSpinner(
            category,
            listOf("Все") +
                    catalog.map { it.category }
                        .distinct().sorted()
        )

        setupSpinner(
            color,
            listOf("Все") +
                    catalog.map { it.color }
                        .distinct().sorted()
        )

        setupSpinner(
            season,
            listOf("Все") +
                    catalog.map { it.season }
                        .distinct().sorted()
        )

        val adapter = initCards()

        // Поиск и фильтрация одежды
        fun render() {

            val query = search.text.toString().trim()

            val selectedCategory =
                category.selectedItem?.toString() ?: "Все"

            val selectedColor =
                color.selectedItem?.toString() ?: "Все"

            val selectedSeason =
                season.selectedItem?.toString() ?: "Все"

            val filtered = allClothes.filter { item ->

                val matchesSearch = item.name.contains(
                    query,
                    ignoreCase = true
                )

                val matchesCategory =
                    selectedCategory == "Все" ||
                            item.category == selectedCategory

                val matchesColor =
                    selectedColor == "Все" ||
                            item.color == selectedColor

                val matchesSeason =
                    selectedSeason == "Все" ||
                            item.season == selectedSeason

                matchesSearch &&
                        matchesCategory &&
                        matchesColor &&
                        matchesSeason
            }

            val cards = filtered.map { clothing ->

                clothingCard(clothing) {

                    open(
                        ClothingDetailFragment.newInstance(
                            clothing.id
                        )
                    )
                }
            }

            display(
                adapter,
                cards,
                if (wardrobeOnly && allClothes.isEmpty()) {
                    "Ваш гардероб пока пуст"
                } else {
                    "Ничего не найдено"
                }
            )
        }

        // Реакция на изменение поискового запроса
        search.addTextChangedListener(

            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    render()
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {}
            }
        )

        // Реакция на изменение фильтров
        val listener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    render()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {}
            }

        category.onItemSelectedListener = listener
        color.onItemSelectedListener = listener
        season.onItemSelectedListener = listener

        if (wardrobeOnly) {

            click(R.id.btn_catalog) {
                open(CatalogFragment())
            }

        } else {

            click(R.id.btn_back) {
                parentFragmentManager.popBackStack()
            }
        }

        render()
    }

    private fun setupSpinner(
        spinner: Spinner,
        values: List<String>
    ) {

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            values
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinner.adapter = adapter
    }
}