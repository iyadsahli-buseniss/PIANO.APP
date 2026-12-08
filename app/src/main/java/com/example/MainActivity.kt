package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.KlaviaStudioScreen
import com.example.ui.StudioViewModel
import com.example.ui.theme.KlaviaTheme

class MainActivity : ComponentActivity() {

    private val studioViewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KlaviaTheme {
                KlaviaStudioScreen(viewModel = studioViewModel)
            }
        }
    }
}
