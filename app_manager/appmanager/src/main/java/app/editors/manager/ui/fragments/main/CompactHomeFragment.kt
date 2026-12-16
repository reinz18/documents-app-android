package app.editors.manager.ui.fragments.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import app.editors.manager.ui.activities.main.MainActivity
import app.editors.manager.ui.compose.compact.CompactHome
import lib.compose.ui.theme.ManagerTheme

class CompactHomeFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { ManagerTheme { CompactHome { (activity as? MainActivity)?.openDeviceFromHome(it) } } }
        }

    companion object { const val TAG = "CompactHomeFragment" }
}
