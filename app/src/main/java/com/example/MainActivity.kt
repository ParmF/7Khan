package com.example

import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.game.ui.GameViewModel
import com.example.game.ui.HaftKhanApp
import com.example.ui.theme.HaftKhanTheme

class MainActivity : ComponentActivity() {

    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HaftKhanTheme {
                HaftKhanApp(viewModel = gameViewModel)
            }
        }
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (gameViewModel.handleGenericMotion(event)) return true
        return super.onGenericMotionEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (gameViewModel.handleKeyDown(keyCode)) return true
        return super.onKeyDown(keyCode, event)
    }
}
