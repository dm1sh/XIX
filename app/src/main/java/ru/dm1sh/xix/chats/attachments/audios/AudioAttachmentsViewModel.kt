/*
 * xvii - messenger for vk
 * Copyright (C) 2021  TwoEightNine
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package ru.dm1sh.xix.chats.attachments.audios

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import ru.dm1sh.xix.background.music.models.Track
import ru.dm1sh.xix.background.music.services.MusicService
import ru.dm1sh.xix.background.music.utils.TrackManager
import ru.dm1sh.xix.chats.attachments.base.BaseAttachmentsViewModel
import ru.dm1sh.xix.model.Wrapper
import ru.dm1sh.xix.model.attachments.Attachment
import ru.dm1sh.xix.network.ApiService

class AudioAttachmentsViewModel(
        api: ApiService,
        private val context: Context
) : BaseAttachmentsViewModel<Track>(api) {

    private val trackManager by lazy { TrackManager(context) }
    private val playedTrackLiveData = MutableLiveData<Track?>()

    init {
        MusicService.subscribeOnAudioPlaying { track ->
            playedTrackLiveData.value = track
        }
        MusicService.subscribeOnAudioPausing {
            playedTrackLiveData.value = null
        }
    }

    fun getPlayedTrack() = playedTrackLiveData as LiveData<Track?>

    override val mediaType = "audio"

    override fun convert(attachment: Attachment?) = attachment?.audio?.let { trackManager.getTrack(it) }

    fun download(track: Track) {
        trackManager.downloadTrack(track) { loadedTrack ->
            updateTrack(loadedTrack, loadedTrack.cachePath)
        }
    }

    fun removeFromCache(track: Track) {
        if (!track.isCached()) return

        trackManager.removeTrack(track)
        updateTrack(track, null)
    }

    private fun updateTrack(track: Track, cachePath: String?) {
        val tracks = attachmentsLiveData.value?.data ?: return

        val pos = tracks.indexOf(track)
        tracks[pos] = Track(track.audio, cachePath)
        attachmentsLiveData.value = Wrapper(tracks)
    }
}