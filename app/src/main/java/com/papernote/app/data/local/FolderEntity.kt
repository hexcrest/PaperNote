package com.papernote.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.papernote.app.domain.model.Folder

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconName: String,
    val colorHex: String,
    val sortOrder: Int,
    val isSystem: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean,
    val isDirty: Boolean
) {
    fun toDomain(): Folder = Folder(
        id = id,
        name = name,
        iconName = iconName,
        colorHex = colorHex,
        sortOrder = sortOrder,
        isSystem = isSystem,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        isDirty = isDirty
    )
}

fun Folder.toEntity(): FolderEntity = FolderEntity(
    id = id,
    name = name,
    iconName = iconName,
    colorHex = colorHex,
    sortOrder = sortOrder,
    isSystem = isSystem,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
    isDirty = isDirty
)
