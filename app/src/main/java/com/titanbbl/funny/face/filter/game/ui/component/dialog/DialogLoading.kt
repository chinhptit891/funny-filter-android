package com.titanbbl.funny.face.filter.game.ui.component.dialog

import android.content.Context
import com.titanbbl.funny.face.filter.game.R
import com.titanbbl.funny.face.filter.game.databinding.DialogLoadingBinding
import com.titanbbl.funny.face.filter.game.ui.bases.BaseDialog

class DialogLoading(val mContext: Context) : BaseDialog<DialogLoadingBinding>(mContext, R.style.ThemeDialogWrapcontent) {

    override fun getLayoutDialog(): Int = R.layout.dialog_loading

    override fun initViews() {

    }

    override fun onResizeViews() {

    }

    override fun onClickViews() {

    }
}
