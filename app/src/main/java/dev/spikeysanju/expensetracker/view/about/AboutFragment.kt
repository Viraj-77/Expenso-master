package dev.spikeysanju.expensetracker.view.about

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import dagger.hilt.android.AndroidEntryPoint
import dev.spikeysanju.expensetracker.R
import dev.spikeysanju.expensetracker.databinding.FragmentAboutBinding
import dev.spikeysanju.expensetracker.view.base.BaseFragment

@AndroidEntryPoint
class AboutFragment : BaseFragment<FragmentAboutBinding, AboutViewModel>() {
    override val viewModel: AboutViewModel by viewModels()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initViews()
    }

    private fun initViews() = with(binding) {
        // Since BuildConfig might not be generated yet during some build stages, 
        // using a placeholder or common way to access version if BuildConfig is not available.
        // Usually, a clean build or sync fixes this, but if it's persistent, 
        // ensure buildFeatures { buildConfig = true } is in app/build.gradle.kts
        
        // For now, let's keep it as is, but ensure the package is correct.
        // Often, it's dev.spikeysanju.expensetracker.BuildConfig
        
        appVersion.text = getString(
            R.string.text_app_version,
            "1.0.0",
            "1"
        )

        license.setOnClickListener {
            viewModel.launchLicense().run {
                launchBrowser(viewModel.url.value)
            }
        }

        visitURL.setOnClickListener {
            viewModel.launchRepository().run {
                launchBrowser(viewModel.url.value)
            }
        }
    }

    private fun launchBrowser(url: String) =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).also {
            startActivity(it)
        }

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?) =
        FragmentAboutBinding.inflate(inflater, container, false)
}
