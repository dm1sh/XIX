package ru.dm1sh.xix.chats.attachments.gallery

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseFragment
import ru.dm1sh.xix.chats.attachments.gallery.model.DeviceItem
import ru.dm1sh.xix.databinding.FragmentDeviceAttachBinding
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.uikit.extensions.setVisible
import ru.dm1sh.xix.utils.AsyncUtils
import ru.dm1sh.xix.utils.showError
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.subjects.PublishSubject

/**
 * attaches media and files from device using system pickers
 */
class DeviceAttachFragment : BaseFragment<FragmentDeviceAttachBinding>() {

    private var copying: AsyncUtils.Cancellable? = null

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentDeviceAttachBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.apply {
            btnMedia.setOnClickListener {
                DevicePicker.pickMedia(this@DeviceAttachFragment, REQUEST_PICK_MEDIA)
            }
            btnDoc.setOnClickListener {
                DevicePicker.pickFiles(this@DeviceAttachFragment, REQUEST_PICK_FILES)
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_PICK_MEDIA && requestCode != REQUEST_PICK_FILES) return
        if (resultCode != Activity.RESULT_OK) return

        val uris = DevicePicker.getUris(data)
        if (uris.isEmpty()) return

        val context = context?.applicationContext ?: return
        val asDocs = requestCode == REQUEST_PICK_FILES
        setLoading(true)
        copying?.cancel()
        copying = AsyncUtils.onIoThread({
            DevicePicker.copyToCache(context, uris, asDocs)
        }, { throwable ->
            L.tag(TAG).throwable(throwable).log("unable to copy picked files")
            onCopied(emptyList(), uris.size)
        }, { items ->
            onCopied(items, uris.size)
        })
    }

    override fun onDestroyView() {
        copying?.cancel()
        copying = null
        super.onDestroyView()
    }

    private fun onCopied(items: List<DeviceItem>, pickedCount: Int) {
        copying = null
        if (_binding != null) {
            setLoading(false)
        }
        if (items.size != pickedCount) {
            showError(context, R.string.unable_to_pick_file)
        }
        if (items.isNotEmpty()) {
            selectedSubject.onNext(items)
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.apply {
            progressBar.setVisible(isLoading)
            btnMedia.isEnabled = !isLoading
            btnDoc.isEnabled = !isLoading
        }
    }

    companion object {

        private const val TAG = "device attach"

        private const val REQUEST_PICK_MEDIA = 8268
        private const val REQUEST_PICK_FILES = 8269

        private val disposables = CompositeDisposable()
        private val selectedSubject = PublishSubject.create<List<DeviceItem>>()

        fun newInstance(onSelected: (List<DeviceItem>) -> Unit): DeviceAttachFragment {
            disposables.clear()
            selectedSubject.subscribe(onSelected).let { disposables.add(it) }
            return DeviceAttachFragment()
        }
    }
}
