package com.sitecheck.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "custom_templates")
data class CustomTemplate(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_template_items",
    foreignKeys = [
        ForeignKey(
            entity = CustomTemplate::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("templateId")]
)
data class CustomTemplateItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val templateId: Long,
    val title: String
)

data class CustomTemplateWithItems(
    @Embedded val template: CustomTemplate,
    @Relation(
        parentColumn = "id",
        entityColumn = "templateId"
    )
    val items: List<CustomTemplateItem>
)