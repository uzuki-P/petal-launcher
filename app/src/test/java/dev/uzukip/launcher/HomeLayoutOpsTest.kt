package dev.uzukip.launcher

import dev.uzukip.launcher.model.DockPage
import dev.uzukip.launcher.model.DragSource
import dev.uzukip.launcher.model.DropTarget
import dev.uzukip.launcher.model.HomeFolderItem
import dev.uzukip.launcher.model.HomeLayout
import dev.uzukip.launcher.model.HomeLayoutOps
import dev.uzukip.launcher.model.HomeShortcutItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutOpsTest {
    private var ids = 0
    private fun drop(layout: HomeLayout, source: DragSource, target: DropTarget) =
        HomeLayoutOps.applyDrop(layout, source, target, labelOf = { "L:$it" }, dockColumns = 5, newId = { "new${ids++}" })

    private val dock = listOf(DockPage(listOf("cam", "gal", null, null, null)))
    private val camHome = HomeShortcutItem("s1", "cam", "Camera", null, 1, 29)
    private val mapsHome = HomeShortcutItem("s2", "maps", "Maps", null, 6, 29)
    private val tools = HomeFolderItem("f1", "Tools", listOf("set", "con"), col = 11, row = 21)

    @Test
    fun dockAppMovesToEmptySlot() {
        val out = drop(HomeLayout(emptyList(), emptyList(), dock), DragSource.DockSlot(0, 0), DropTarget.DockSlot(0, 3))!!
        assertEquals(listOf(null, "gal", null, "cam", null), out.dockPages[0].slots)
    }

    @Test
    fun homeAppIntoHomeFolder() {
        val out = drop(HomeLayout(listOf(camHome), listOf(tools), dock), DragSource.HomeShortcut("s1"), DropTarget.HomeFolder("f1"))!!
        assertTrue(out.shortcuts.isEmpty())
        assertEquals(listOf("set", "con", "cam"), out.folders.single().packageNames)
    }

    @Test
    fun homeAppOntoHomeAppCreatesFolderAtTarget() {
        val out = drop(HomeLayout(listOf(camHome, mapsHome), emptyList(), dock), DragSource.HomeShortcut("s1"), DropTarget.HomeApp("s2"))!!
        assertTrue(out.shortcuts.isEmpty())
        val folder = out.folders.single()
        assertEquals(listOf("maps", "cam"), folder.packageNames)
        assertEquals(6 to 29, folder.col to folder.row)
        assertFalse(folder.inDock)
    }

    @Test
    fun dockAppOntoDockAppCreatesDockFolder() {
        val out = drop(HomeLayout(emptyList(), emptyList(), dock), DragSource.DockSlot(0, 1), DropTarget.DockSlot(0, 0))!!
        val folder = out.folders.single()
        assertTrue(folder.inDock)
        assertEquals(listOf("cam", "gal"), folder.packageNames)
        assertEquals(listOf(DockPage.folderSlot(folder.id), null, null, null, null), out.dockPages[0].slots)
    }

    @Test
    fun folderAppDraggedOutToCanvas() {
        val out = drop(HomeLayout(emptyList(), listOf(tools), dock), DragSource.FolderApp("f1", "con"), DropTarget.HomeCanvas(2, 3))!!
        assertEquals(listOf("set"), out.folders.single().packageNames)
        val placed = out.shortcuts.single()
        assertEquals("con", placed.packageName)
        assertEquals("L:con", placed.label)
        assertEquals(2 to 3, placed.col to placed.row)
    }

    @Test
    fun homeFolderSwapsWithDockApp() {
        val out = drop(HomeLayout(emptyList(), listOf(tools), dock), DragSource.HomeFolder("f1"), DropTarget.DockSlot(0, 0))!!
        assertEquals(DockPage.folderSlot("f1"), out.dockPages[0].slots[0])
        assertTrue(out.folders.single().inDock)
        val displaced = out.shortcuts.single()
        assertEquals("cam", displaced.packageName)
        assertEquals(11 to 21, displaced.col to displaced.row)
    }

    @Test
    fun dockFolderToCanvasLeavesDock() {
        val docked = tools.copy(inDock = true)
        val pages = listOf(DockPage(listOf(DockPage.folderSlot("f1"), "gal", null, null, null)))
        val out = drop(HomeLayout(emptyList(), listOf(docked), pages), DragSource.DockSlot(0, 0), DropTarget.HomeCanvas(4, 5))!!
        assertNull(out.dockPages[0].slots[0])
        val folder = out.folders.single()
        assertFalse(folder.inDock)
        assertEquals(4 to 5, folder.col to folder.row)
    }

    @Test
    fun rejectedDrops() {
        val pinned = HomeShortcutItem("p1", "cam", "Scan", "deep", 1, 1)
        assertNull(drop(HomeLayout(listOf(pinned), emptyList(), dock), DragSource.HomeShortcut("p1"), DropTarget.DockSlot(0, 3)))
        assertNull(drop(HomeLayout(emptyList(), listOf(tools), dock), DragSource.FolderApp("f1", "set"), DropTarget.HomeFolder("f1")))
        assertNull(drop(HomeLayout(emptyList(), emptyList(), dock), DragSource.DockSlot(0, 0), DropTarget.DockSlot(0, 0)))
        assertNotNull(drop(HomeLayout(listOf(pinned), emptyList(), dock), DragSource.HomeShortcut("p1"), DropTarget.HomeCanvas(3, 3)))
    }

    @Test
    fun drawerAppCopiesOntoCanvasAndDock() {
        val start = HomeLayout(emptyList(), listOf(tools), dock)
        val onCanvas = drop(start, DragSource.DrawerApp("maps", "travel", "maps"), DropTarget.HomeCanvas(4, 5))!!
        val placed = onCanvas.shortcuts.single()
        assertEquals("maps", placed.packageName)
        assertEquals(4 to 5, placed.col to placed.row)
        assertEquals(start.dockPages, onCanvas.dockPages)

        val inDock = drop(start, DragSource.DrawerApp("maps", null, "maps"), DropTarget.DockSlot(0, 2))!!
        assertEquals(listOf("cam", "gal", "maps", null, null), inDock.dockPages[0].slots)
        assertEquals(listOf("set", "con", "maps"), drop(start, DragSource.DrawerApp("maps", null, "maps"), DropTarget.HomeFolder("f1"))!!.folders.single().packageNames)
    }

    @Test
    fun drawerOnlySourcesAndTargetsAreNotHomeDrops() {
        val start = HomeLayout(listOf(camHome), listOf(tools), dock)
        assertNull(drop(start, DragSource.DrawerFolder("d1", "travel", "folder:d1"), DropTarget.HomeCanvas(0, 0)))
        assertNull(drop(start, DragSource.HomeShortcut("s1"), DropTarget.DrawerFolder("d1")))
    }
}
