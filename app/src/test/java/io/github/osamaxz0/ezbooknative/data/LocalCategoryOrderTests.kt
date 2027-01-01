package io.github.osamaxz0.ezbooknative.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalCategoryOrderTests {
    @Test
    fun `local category save reorders the stored arrays by displayOrder`() {
        val root = JSONObject(
            """{"2":[
                {"id":"1","name":"Food","displayOrder":1,"subCategories":[
                    {"id":"11","name":"Lunch","displayOrder":1},
                    {"id":"12","name":"Coffee","displayOrder":0}
                ]},
                {"id":"2","name":"Transport","displayOrder":0}
            ]}""",
        )
        reorderLocalCategoryTree(root, 2)
        val arr = root.getJSONArray("2")
        assertEquals("2", arr.getJSONObject(0).getString("id"))
        assertEquals("1", arr.getJSONObject(1).getString("id"))
        val subs = arr.getJSONObject(1).getJSONArray("subCategories")
        assertEquals("12", subs.getJSONObject(0).getString("id"))
        assertEquals("11", subs.getJSONObject(1).getString("id"))
    }
}
