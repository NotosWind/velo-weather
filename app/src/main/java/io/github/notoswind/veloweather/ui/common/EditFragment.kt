package io.github.notoswind.veloweather.ui.common

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.notoswind.veloweather.R
import kotlinx.coroutines.launch

/** Общее поведение форм: удаление из меню с подтверждением и закрытие после сохранения. */
abstract class EditFragment<T : Any>(@LayoutRes layout: Int) : Fragment(layout), MenuProvider {

    protected abstract val viewModel: EditViewModel<T>

    @get:StringRes
    protected abstract val deleteQuestion: Int

    /** Заполняет поля формы. [item] равен null, если создаётся новая запись. */
    protected abstract suspend fun fillForm(item: T?)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.clearErrorsOnEdit()
        if (!viewModel.isNew) {
            requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val item = viewModel.original()
            if (!viewModel.isFormFilled) {
                fillForm(item)
                viewModel.isFormFilled = true
            }
        }
        collectWhenStarted(viewModel.isFinished) { finished ->
            if (finished) findNavController().navigateUp()
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) =
        menuInflater.inflate(R.menu.menu_edit, menu)

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        if (menuItem.itemId != R.id.action_delete) return false
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(deleteQuestion)
            .setMessage(R.string.delete_warning)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ -> viewModel.delete() }
            .show()
        return true
    }
}
