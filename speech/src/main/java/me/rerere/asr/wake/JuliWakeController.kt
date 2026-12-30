package me.rerere.asr.wake

import android.content.Context
import me.rerere.asr.ASRController
import me.rerere.asr.DisabledASRController

class JuliWakeController(context: Context) : ASRController by DisabledASRController()
