package com.guardy.guardyapp.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Junction
import androidx.room.Relation

@Entity(primaryKeys = ["routine_id", "contactId"])
data class RoutineContactCrossRef(
    @ColumnInfo(name = "routine_id")
    val routineId: String, // This should match the primary key of the Routine entity
    val contactId: String  // This should match the primary key of the Contact entity
)


data class RoutineWithContacts(
    @Embedded val routine: Routine,
    @Relation(
        parentColumn = "routine_id", // This refers to the column in the Routine entity
        entityColumn = "id", // This refers to the column in the Contact entity
        associateBy = Junction(
            value = RoutineContactCrossRef::class,
            parentColumn = "routine_id", // This should match the column name in RoutineContactCrossRef that refers to Routine
            entityColumn = "contactId"  // This should match the column name in RoutineContactCrossRef that refers to Contact
        )
    )
    val contacts: List<Contact>
)
