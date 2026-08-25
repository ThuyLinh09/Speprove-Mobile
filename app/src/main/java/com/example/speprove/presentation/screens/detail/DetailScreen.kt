package com.example.speprove.presentation.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.speprove.network.NetworkUIState
import com.example.speprove.presentation.components.AppProgressBar
import com.example.speprove.presentation.components.ToolBarComponent
import com.example.speprove.presentation.screens.detail.components.DetailQuote

@Composable
fun DetailScreen(
    detailVM: DetailVM = hiltViewModel(),
    onBackPress: () -> Unit
){

    val state = detailVM.singleQuoteData.collectAsStateWithLifecycle().value
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            ToolBarComponent(
                showBackButton = true,
                title = "Detail",
                onBackPress = onBackPress
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier.padding(paddingValues)
                .fillMaxSize()
                .background(Color.LightGray),
            contentAlignment = Alignment.Center
        ){
            when(state){
                is NetworkUIState.LOADING -> {
                    AppProgressBar()
                }
                is NetworkUIState.SUCCESS -> {
                    DetailQuote(state.data)
                }
                else -> Unit
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DetailScreenPreview(){
    DetailScreen{}
}