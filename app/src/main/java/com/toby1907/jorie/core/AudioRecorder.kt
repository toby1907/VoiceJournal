package com.toby1907.jorie.core

interface AudioRecorder{
    fun start(outputFile: String)
    fun stop()
    fun pause()
    fun resume()
    fun release()
    fun prepare()
}