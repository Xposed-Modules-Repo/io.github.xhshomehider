package io.github.xhshomehider.hook

import android.media.AudioTrack
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import io.github.xhshomehider.XLog
import java.util.Collections
import java.util.WeakHashMap

/**
 * 小红书首页视频流 / 直播广场焦点门控静音器（纯客户端 AudioTrack 音量控制）。
 * 仅在屏蔽的首页信息流处于前台焦点时将音量置 0；进入搜索、笔记详情、个人主页或放风时立即恢复 1f。
 */
class XhsAudioSilencer {

    private val audioTracks = Collections.newSetFromMap(WeakHashMap<AudioTrack, Boolean>())
    @Volatile private var muted: Boolean = false

    fun install() {
        try {
            XposedBridge.hookAllConstructors(AudioTrack::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val t = param.thisObject as? AudioTrack ?: return
                    synchronized(audioTracks) { audioTracks.add(t) }
                    if (muted) applyTrackVolume(t, 0f)
                }
            })
            XposedBridge.hookAllMethods(AudioTrack::class.java, "play", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val t = param.thisObject as? AudioTrack ?: return
                    synchronized(audioTracks) { audioTracks.add(t) }
                    if (muted) applyTrackVolume(t, 0f)
                }
            })
            XposedBridge.hookAllMethods(AudioTrack::class.java, "setVolume", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (muted && param.args.isNotEmpty() && param.args[0] is Float) {
                        param.args[0] = 0f
                    }
                }
            })
            XLog.i("已挂 AudioTrack 静音钩子（首页视频与直播防漏音）")
        } catch (t: Throwable) {
            XLog.e("挂载 AudioTrack Hook 失败", t)
        }
    }

    fun setMuted(mute: Boolean, force: Boolean = false) {
        if (!force && muted == mute) return
        muted = mute
        val tracks = synchronized(audioTracks) { audioTracks.toList() }
        val vol = if (mute) 0f else 1f
        for (t in tracks) {
            applyTrackVolume(t, vol)
        }
    }

    private fun applyTrackVolume(track: AudioTrack, vol: Float) {
        try {
            if (track.state != AudioTrack.STATE_UNINITIALIZED) {
                XposedHelpers.callMethod(track, "setVolume", vol)
            }
        } catch (_: Throwable) {}
    }
}
