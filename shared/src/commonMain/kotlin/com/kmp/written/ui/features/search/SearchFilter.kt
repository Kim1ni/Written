package com.kmp.written.ui.features.search

import com.kmp.written.domain.models.AuthorInfo
import com.kmp.written.domain.models.CollectionInfo
import com.kmp.written.domain.models.TagInfo
import org.jetbrains.compose.resources.DrawableResource
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_list
import written.shared.generated.resources.ic_person
import written.shared.generated.resources.ic_tag

sealed interface SearchFilter {

    val icon: DrawableResource
    val label: String

    data class ByAuthorInfo(val author: AuthorInfo): SearchFilter {
        override val icon: DrawableResource
            get() = Res.drawable.ic_person
        override val label: String
            get() = author.name
    }

    data class ByTagInfo(val tag: TagInfo): SearchFilter {
        override val icon: DrawableResource
            get() = Res.drawable.ic_tag
        override val label: String
            get() = "#${tag.name}"
    }

    data class ByCollectionInfo(val collection: CollectionInfo): SearchFilter {
        override val icon: DrawableResource
            get() = Res.drawable.ic_list
        override val label: String
            get() = collection.name
    }
}
