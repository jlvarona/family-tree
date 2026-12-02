package com.moxietech.family_tree

import androidx.compose.ui.window.ComposeUIViewController
import com.moxietech.family_tree.ios.FamilyTreeIos
import com.moxietech.family_tree.ios.FamilyTreeIosApp
import platform.UIKit.UIViewController

/** FT-021: one app (session, API client, controller) for the process, however often the view is made. */
private val app: FamilyTreeIos by lazy { FamilyTreeIos(FamilyTreeIos.settingsFromBundle()) }

/** The iOS entry point (`ContentView.swift`): the shared app in a Compose view controller. */
fun MainViewController(): UIViewController {
    val viewController = ComposeUIViewController { FamilyTreeIosApp(app) }
    app.start(viewController)
    return viewController
}
