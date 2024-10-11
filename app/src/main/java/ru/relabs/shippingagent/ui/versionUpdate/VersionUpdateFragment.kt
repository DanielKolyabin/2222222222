package ru.relabs.shippingagent.ui.versionUpdate

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.content.FileProvider
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.github.razir.progressbutton.hideProgress
import com.github.razir.progressbutton.showProgress
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import ru.relabs.shippingagent.BuildConfig
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.databinding.FragmentUpdateBinding
import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.ui.design.Colors
import ru.relabs.shippingagent.ui.host.BackPressed
import java.io.File

class VersionUpdateFragment : Fragment, BackPressed {

    @Deprecated("", level = DeprecationLevel.ERROR)
    constructor() : super(R.layout.fragment_update)

    constructor(version: Int, url: String, force: Boolean) : super(R.layout.fragment_update) {
        arguments = bundleOf(
            "version" to version,
            "url" to url,
            "force" to force
        )
    }

    private val viewModel: VersionUpdateVM by viewModel {
        parametersOf(
            arguments?.getInt("version"),
            arguments?.getString("url"),
            arguments?.getBoolean("force"),
        )
    }
    private val errorUI: ErrorUI by inject()

    override fun onBackPressed() {
        viewModel.onBack()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentUpdateBinding.bind(view)
        if (viewModel.force) {
            binding.toolbar.navigationIcon = null
        } else {
            binding.toolbar.setNavigationIcon(R.drawable.ic_baseline_arrow_back_24)
        }
        binding.description.text = getString(
            if (viewModel.force) R.string.update_required
            else R.string.update_available,
            viewModel.version,
        )
        binding.update.setOnClickListener { viewModel.update { installUpdate(it) } }
        binding.toolbar.setNavigationOnClickListener { viewModel.onBack() }

        lifecycleScope.launch {
            launch { viewModel.progress.collect { renderLoading(binding.update, it) } }
            launch { errorUI.processErrors(view, viewModel.error) }
        }
    }

    private fun renderLoading(button: TextView, isLoading: Boolean) {
        if (isLoading) {
            button.showProgress {
                progressColor = Colors.white()
                buttonTextRes = R.string.loading
            }
        } else {
            button.hideProgress(R.string.update_do)
        }
    }

    private fun installUpdate(file: File) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                setDataAndType(
                    FileProvider.getUriForFile(requireContext(), "${BuildConfig.APPLICATION_ID}.file_provider", file),
                    "application/vnd.android.package-archive"
                )
            } else {
                setDataAndType(Uri.fromFile(file), "application/vnd.android.package-archive")
            }
        }
        startActivity(intent)
    }
}
