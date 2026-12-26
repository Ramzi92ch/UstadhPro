
package com.ustadhpro.app

import android.content.Context
import androidx.compose.ui.platform.ComposeView

object UstadhHomeBridge {

    @JvmStatic
    fun create(
        context: Context,
        onGroupsClick: Runnable,
        onStudentsClick: Runnable,
        onFinanceClick: Runnable,
        onExportClick: Runnable,
        onBackupClick: Runnable,
        onSecurityClick: Runnable,
        onAgendaClick: Runnable
    ): ComposeView {

        val composeView = ComposeView(context)

        composeView.setContent {
            UstadhHome(
                onGroupsClick = {
                    onGroupsClick.run()
                },
                onStudentsClick = {
                    onStudentsClick.run()
                },
                onFinanceClick = {
                    onFinanceClick.run()
                },
                onExportClick = {
                    onExportClick.run()
                },
                onBackupClick = {
                    onBackupClick.run()
                },
                onSecurityClick = {
                    onSecurityClick.run()
                },
                onAgendaClick = {
                    onAgendaClick.run()
                }
            )
        }

        return composeView
    }
}
