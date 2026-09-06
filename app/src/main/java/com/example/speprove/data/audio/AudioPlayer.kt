package com.example.speprove.data.audio

import android.media.MediaPlayer
import javax.inject.Inject

class AudioPlayer @Inject constructor() {
    private var mediaPlayer: MediaPlayer? = null

    fun play(
        url : String,
        onStarted: () -> Unit,
        onCompleted: () -> Unit,
        onError: () -> Unit

    ){
        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(url)
            setOnPreparedListener {
                start()
                onStarted()
            }

            setOnCompletionListener {
                onCompleted()
            }
            
            setOnErrorListener { player, i, i1 ->
                onError()
                true
            }

            prepareAsync()
        }
    }

    fun stop() {
        mediaPlayer?.let {
            if(it.isPlaying){
                it.stop()
            }
            it.release()
        }

        mediaPlayer = null
    }

    fun release(){
        mediaPlayer?.release()
        mediaPlayer = null
    }
}