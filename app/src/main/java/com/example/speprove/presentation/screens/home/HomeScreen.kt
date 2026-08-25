package com.example.speprove.presentation.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.network.NetworkUIState
import com.example.speprove.presentation.components.AppProgressBar
import com.example.speprove.presentation.components.ToolBarComponent
import com.example.speprove.presentation.screens.home.components.HomeBody

@Composable
fun HomeScreen(
    homeVM: HomeVM = hiltViewModel(),
    onClick: (id: String) -> Unit
) {
    val state = homeVM.quotesData.collectAsStateWithLifecycle().value

    Scaffold(
        modifier = Modifier
            .fillMaxSize(),
        topBar = {
            ToolBarComponent(title = "Home")
        }
    ){paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ){
//            when(state){
//                is NetworkUIState.LOADING ->{
//                    AppProgressBar()
//                }
//                is NetworkUIState.SUCCESS -> {
//                    HomeBody(state.data, onClick = onClick )
//                }
//                else -> Unit
//            }
        }
    }
}

@Preview(showSystemUi = true, showBackground = true)
@Composable
private fun HomeScreenPreview(){
    HomeScreen{}
}
