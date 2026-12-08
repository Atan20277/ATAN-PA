package com.atanpa.app.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.atanpa.app.viewmodel.AppScreen
import com.atanpa.app.viewmodel.AppViewModel

@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    when (vm.screen) {
        AppScreen.GALLERY -> GalleryScreen(vm)
        AppScreen.EDITOR -> EditorScreen(vm)
    }
}
