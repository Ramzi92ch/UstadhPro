
package com.ustadhpro.app

import android.content.Context
import androidx.compose.ui.platform.ComposeView

object UstadhHomeBridge {

    @JvmStatic
    fun create(
        context: Context,
        onGroupsClick: Runnable,
        onStudentsClick: Runnable,
        onFinanceClick: Runnable
    ): ComposeView {

        return ComposeView(context).apply {
            setContent {
                UstadhHome(
                    onGroupsClick = {
                        onGroupsClick.run()
                    },
                    onStudentsClick = {
                        onStudentsClick.run()
                    },
                    onFinanceClick = {
                        onFinanceClick.run()
                    }
                )
            }
        }
    }
}
