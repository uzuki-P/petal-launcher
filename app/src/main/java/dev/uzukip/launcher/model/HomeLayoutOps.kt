package dev.uzukip.launcher.model

/** Everything a home/dock drag and drop can change, applied as one unit. */
data class HomeLayout(
    val shortcuts: List<HomeShortcutItem>,
    val folders: List<HomeFolderItem>,
    val dockPages: List<DockPage>
)

/** Where a dragged icon was picked up. */
sealed interface DragSource {
    data class HomeShortcut(val shortcutId: String) : DragSource
    data class HomeFolder(val folderId: String) : DragSource
    data class DockSlot(val page: Int, val slot: Int) : DragSource
    data class FolderApp(val folderId: String, val packageName: String) : DragSource
    /** An app in the drawer; dropping it elsewhere copies it, the drawer keeps it. */
    data class DrawerApp(val packageName: String, val categoryId: String?, val orderKey: String) : DragSource
    /** A drawer folder; it can only be reordered inside its category. */
    data class DrawerFolder(val folderId: String, val categoryId: String?, val orderKey: String) : DragSource
}

/** Where a dragged icon was released. */
sealed interface DropTarget {
    /** Free spot on the home canvas; [col]/[row] is the tile's top-left grid cell. */
    data class HomeCanvas(val col: Int, val row: Int) : DropTarget
    data class HomeFolder(val folderId: String) : DropTarget
    /** Another placed home app: dropping an app here makes a folder of the two. */
    data class HomeApp(val shortcutId: String) : DropTarget
    data class DockSlot(val page: Int, val slot: Int) : DropTarget
    /** Drawer-only targets, handled by the drawer rather than [HomeLayoutOps]. */
    data class DrawerFolder(val folderId: String) : DropTarget
    data class DrawerEntry(val categoryId: String, val orderKey: String) : DropTarget
}

object HomeLayoutOps {
    const val DEFAULT_FOLDER_NAME = "Folder"

    private sealed interface Moving {
        /** A whole app; [existing] keeps the home item id when it came from the canvas. */
        data class App(val packageName: String, val existing: HomeShortcutItem?) : Moving
        data class PinnedShortcut(val item: HomeShortcutItem) : Moving
        data class Folder(val folderId: String) : Moving
    }

    /**
     * Applies a drop. Returns null when nothing should change (unknown items, dropping an
     * icon onto itself, or a move the target cannot take).
     *
     * @param labelOf names apps that land on the home canvas as new home items.
     * @param newId supplies ids for created home items and folders.
     */
    fun applyDrop(
        layout: HomeLayout,
        source: DragSource,
        target: DropTarget,
        labelOf: (String) -> String,
        dockColumns: Int,
        newId: () -> String
    ): HomeLayout? {
        if (isSameSpot(layout, source, target)) return null

        var shortcuts = layout.shortcuts
        var folders = layout.folders
        var dock = layout.dockPages

        // 1. Take the icon out of where it was.
        val moving: Moving = when (source) {
            is DragSource.HomeShortcut -> {
                val item = shortcuts.firstOrNull { it.id == source.shortcutId } ?: return null
                shortcuts = shortcuts.filterNot { it.id == item.id }
                if (item.shortcutId != null) Moving.PinnedShortcut(item) else Moving.App(item.packageName, item)
            }
            is DragSource.HomeFolder -> {
                if (folders.none { it.id == source.folderId }) return null
                Moving.Folder(source.folderId)
            }
            is DragSource.DockSlot -> {
                val value = dock.getOrNull(source.page)?.slots?.getOrNull(source.slot) ?: return null
                dock = withSlot(dock, source.page, source.slot, null, dockColumns)
                val folderId = DockPage.folderIdOf(value)
                if (folderId != null) Moving.Folder(folderId) else Moving.App(value, null)
            }
            is DragSource.FolderApp -> {
                val folder = folders.firstOrNull { it.id == source.folderId } ?: return null
                if (source.packageName !in folder.packageNames) return null
                folders = folders.map {
                    if (it.id == folder.id) it.copy(packageNames = it.packageNames - source.packageName) else it
                }
                Moving.App(source.packageName, null)
            }
            is DragSource.DrawerApp -> Moving.App(source.packageName, null)
            is DragSource.DrawerFolder -> return null
        }

        if (moving is Moving.Folder &&
            (target is DropTarget.HomeFolder && target.folderId == moving.folderId)
        ) return null

        // 2. Put it where it was dropped.
        when (target) {
            is DropTarget.DrawerFolder, is DropTarget.DrawerEntry -> return null

            is DropTarget.HomeCanvas -> {
                val col = target.col
                val row = target.row
                when (moving) {
                    is Moving.App -> shortcuts = shortcuts + (moving.existing?.copy(col = col, row = row)
                        ?: HomeShortcutItem(newId(), moving.packageName, labelOf(moving.packageName), null, col, row)).clamped()
                    is Moving.PinnedShortcut -> shortcuts = shortcuts + moving.item.copy(col = col, row = row).clamped()
                    is Moving.Folder -> {
                        folders = folders.map {
                            if (it.id == moving.folderId) it.copy(inDock = false, col = col, row = row).clamped() else it
                        }
                        dock = clearFolderSlots(dock, moving.folderId)
                    }
                }
            }

            is DropTarget.HomeFolder -> {
                val app = moving as? Moving.App ?: return null
                if (folders.none { it.id == target.folderId }) return null
                folders = addToFolder(folders, target.folderId, app.packageName)
            }

            is DropTarget.HomeApp -> {
                val app = moving as? Moving.App ?: return null
                val other = shortcuts.firstOrNull { it.id == target.shortcutId } ?: return null
                if (other.shortcutId != null) return null
                shortcuts = shortcuts.filterNot { it.id == other.id }
                folders = folders + HomeFolderItem(
                    id = newId(),
                    name = DEFAULT_FOLDER_NAME,
                    packageNames = listOf(other.packageName, app.packageName).distinct(),
                    col = other.col,
                    row = other.row
                ).clamped()
            }

            is DropTarget.DockSlot -> {
                if (moving is Moving.PinnedShortcut) return null
                val current = dock.getOrNull(target.page)?.slots?.getOrNull(target.slot)
                val currentFolderId = DockPage.folderIdOf(current)
                when {
                    current == null -> {
                        dock = withSlot(dock, target.page, target.slot, slotValueOf(moving), dockColumns)
                        if (moving is Moving.Folder) folders = setInDock(folders, moving.folderId)
                    }
                    moving is Moving.App && currentFolderId != null ->
                        folders = addToFolder(folders, currentFolderId, moving.packageName)
                    moving is Moving.App -> {
                        if (current == moving.packageName) {
                            // Same app already there: nothing to add, the source copy is just removed.
                        } else {
                            val folder = HomeFolderItem(
                                id = newId(),
                                name = DEFAULT_FOLDER_NAME,
                                packageNames = listOf(current, moving.packageName),
                                inDock = true
                            )
                            folders = folders + folder
                            dock = withSlot(dock, target.page, target.slot, DockPage.folderSlot(folder.id), dockColumns)
                        }
                    }
                    moving is Moving.Folder -> {
                        // Swap: the folder takes the slot, what was there goes back to the folder's old spot.
                        dock = withSlot(dock, target.page, target.slot, DockPage.folderSlot(moving.folderId), dockColumns)
                        folders = setInDock(folders, moving.folderId)
                        when (source) {
                            is DragSource.DockSlot ->
                                dock = withSlot(dock, source.page, source.slot, current, dockColumns)
                            is DragSource.HomeFolder -> {
                                val origin = layout.folders.first { it.id == moving.folderId }
                                if (currentFolderId != null) {
                                    folders = folders.map {
                                        if (it.id == currentFolderId) {
                                            it.copy(inDock = false, col = origin.col, row = origin.row).clamped()
                                        } else {
                                            it
                                        }
                                    }
                                } else {
                                    shortcuts = shortcuts + HomeShortcutItem(
                                        newId(), current, labelOf(current), null, origin.col, origin.row
                                    ).clamped()
                                }
                            }
                            else -> return null
                        }
                    }
                }
            }
        }

        return HomeLayout(shortcuts, folders, dock)
    }

    private fun isSameSpot(layout: HomeLayout, source: DragSource, target: DropTarget): Boolean = when {
        source is DragSource.DockSlot && target is DropTarget.DockSlot ->
            source.page == target.page && source.slot == target.slot
        source is DragSource.HomeShortcut && target is DropTarget.HomeApp -> source.shortcutId == target.shortcutId
        source is DragSource.HomeFolder && target is DropTarget.HomeFolder -> source.folderId == target.folderId
        source is DragSource.FolderApp && target is DropTarget.HomeFolder -> source.folderId == target.folderId
        source is DragSource.FolderApp && target is DropTarget.DockSlot ->
            DockPage.folderIdOf(layout.dockPages.getOrNull(target.page)?.slots?.getOrNull(target.slot)) ==
                source.folderId
        else -> false
    }

    private fun slotValueOf(moving: Moving): String? = when (moving) {
        is Moving.App -> moving.packageName
        is Moving.Folder -> DockPage.folderSlot(moving.folderId)
        is Moving.PinnedShortcut -> null
    }

    private fun addToFolder(folders: List<HomeFolderItem>, folderId: String, packageName: String) =
        folders.map {
            if (it.id == folderId && packageName !in it.packageNames) it.copy(packageNames = it.packageNames + packageName) else it
        }

    private fun setInDock(folders: List<HomeFolderItem>, folderId: String) =
        folders.map { if (it.id == folderId) it.copy(inDock = true) else it }

    private fun clearFolderSlots(pages: List<DockPage>, folderId: String): List<DockPage> {
        val value = DockPage.folderSlot(folderId)
        return pages.map { page -> DockPage(page.slots.map { if (it == value) null else it }) }
    }

    fun withSlot(pages: List<DockPage>, page: Int, slot: Int, value: String?, dockColumns: Int): List<DockPage> {
        val cols = maxOf(dockColumns, slot + 1)
        val mutable = pages.toMutableList()
        while (mutable.size <= page) mutable.add(DockPage(List(cols) { null }))
        val slots = mutable[page].slots.toMutableList()
        while (slots.size < cols) slots.add(null)
        slots[slot] = value
        mutable[page] = DockPage(slots)
        return mutable
    }
}
