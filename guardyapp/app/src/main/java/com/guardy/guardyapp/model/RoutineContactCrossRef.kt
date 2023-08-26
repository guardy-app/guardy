package com.guardy.guardyapp.model

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Junction
import androidx.room.Relation

@Entity(primaryKeys = ["routineId", "contactId"])
data class RoutineContactCrossRef(
    val routineId: String, // This should match the primary key of the Routine entity
    val contactId: String  // This should match the primary key of the Contact entity
)


data class RoutineWithContacts(
    @Embedded val routine: Routine,
    @Relation(
        parentColumn = "routineId", // This refers to the column in the Routine entity
        entityColumn = "id", // This refers to the column in the Contact entity
        associateBy = Junction(
            value = RoutineContactCrossRef::class,
            parentColumn = "routineId", // This should match the column name in RoutineContactCrossRef that refers to Routine
            entityColumn = "contactId"  // This should match the column name in RoutineContactCrossRef that refers to Contact
        )
    )
    val contacts: List<Contact>
)
