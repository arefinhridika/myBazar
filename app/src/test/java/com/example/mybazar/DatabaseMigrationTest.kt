package com.example.mybazar

import com.example.mybazar.data.ShoppingDatabase
import org.junit.Assert.assertEquals
import org.junit.Test

class DatabaseMigrationTest {

    @Test
    fun testMigrationVersions() {
        assertEquals(1, ShoppingDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, ShoppingDatabase.MIGRATION_1_2.endVersion)

        assertEquals(2, ShoppingDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, ShoppingDatabase.MIGRATION_2_3.endVersion)

        assertEquals(3, ShoppingDatabase.MIGRATION_3_4.startVersion)
        assertEquals(4, ShoppingDatabase.MIGRATION_3_4.endVersion)

        assertEquals(3, ShoppingDatabase.MIGRATION_3_1.startVersion)
        assertEquals(1, ShoppingDatabase.MIGRATION_3_1.endVersion)

        assertEquals(3, ShoppingDatabase.MIGRATION_3_2.startVersion)
        assertEquals(2, ShoppingDatabase.MIGRATION_3_2.endVersion)

        assertEquals(2, ShoppingDatabase.MIGRATION_2_1.startVersion)
        assertEquals(1, ShoppingDatabase.MIGRATION_2_1.endVersion)
    }
}
