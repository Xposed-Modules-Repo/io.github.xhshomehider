package io.github.xhshomehider.hook

object HookAnchors {
    val FRAGMENT_BASE_CLASSES = listOf(
        "androidx.fragment.app.Fragment"
    )

    val FRAGMENT_LIFECYCLE_METHODS = listOf(
        "onResume",
        "onViewCreated"
    )

    const val MAX_TREE_DEPTH = 40

    const val KEY_OVERLAY_REF = 0x5A01_0001
    const val KEY_OVERLAY_VERSION = 0x5A01_0002
    const val KEY_KEEPER = 0x5A01_0003
    const val KEY_FEED_KEY = 0x5A01_0004
    const val KEY_IS_FOLLOW_FEED = 0x5A01_0005
    const val KEY_BOTTOM_BAR_GUARDED = 0x5A01_0006

    const val OVERLAY_TAG = "xhs_home_hider_overlay_v2"
}
