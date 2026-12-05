package com.mh.surprisebox.data

import com.mh.surprisebox.domain.model.SurpriseCategory
import com.mh.surprisebox.domain.model.SurpriseItem

interface SurpriseRepository {
    fun getAllSurprises(): List<SurpriseItem>
    fun getSurprisesByCategory(category: SurpriseCategory): List<SurpriseItem>
    fun getTotalCount(): Int
}

class LocalSurpriseRepository : SurpriseRepository {
    override fun getAllSurprises(): List<SurpriseItem> = SurpriseCatalog.allSurprises

    override fun getSurprisesByCategory(category: SurpriseCategory): List<SurpriseItem> =
        SurpriseCatalog.allSurprises.filter { it.category == category }

    override fun getTotalCount(): Int = SurpriseCatalog.allSurprises.size
}
