package dev.uzukip.launcher

import dev.uzukip.launcher.ui.home.DrawerReorderPreview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DrawerReorderPreviewTest {
    private val keys = listOf("a", "b", "c", "d")

    /** Same move the view model applies: remove, then insert at the target's original index. */
    private fun applyReorder(from: String, to: String): List<String> {
        val list = keys.toMutableList()
        val toIndex = list.indexOf(to)
        list.remove(from)
        list.add(toIndex, from)
        return list
    }

    @Test
    fun previewDropMatchesSavedOrder() {
        val forward = DrawerReorderPreview("cat", "a", keys, keys).movedOnto("c")
        assertEquals(listOf("b", "c", "a", "d"), forward.keys)
        assertEquals(forward.keys, applyReorder("a", forward.dropTargetKey()!!))

        val back = DrawerReorderPreview("cat", "d", keys, keys).movedOnto("b").movedOnto("a")
        assertEquals(listOf("d", "a", "b", "c"), back.keys)
        assertEquals(back.keys, applyReorder("d", back.dropTargetKey()!!))
    }

    @Test
    fun movingBackToStartIsNoChange() {
        val there = DrawerReorderPreview("cat", "b", keys, keys).movedOnto("d")
        val returned = there.movedOnto("c")
        assertEquals(keys, returned.keys)
        assertNull(returned.dropTargetKey())
    }
}
