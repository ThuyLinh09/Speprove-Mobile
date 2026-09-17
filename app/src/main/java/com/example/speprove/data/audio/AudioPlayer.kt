package com.example.speprove.data.audio

import android.media.MediaPlayer
import javax.inject.Inject

class AudioPlayer @Inject constructor() {
    private var mediaPlayer: MediaPlayer? = null

    fun play(
        path : String,
        onStarted: () -> Unit,
        onCompleted: () -> Unit,
        onError: () -> Unit

    ){
        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(path)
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
    fun pause() {
        mediaPlayer?.pause()
    }

    fun resume() {
        mediaPlayer?.start()
    }

    fun seekTo(position: Int) {
        mediaPlayer?.seekTo(position)
    }

    fun getCurrentPosition(): Int {
        return mediaPlayer?.currentPosition ?: 0
    }

    fun getDuration(): Int {
        return mediaPlayer?.duration ?: 0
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