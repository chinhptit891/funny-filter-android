package com.titanbbl.funny.face.filter.game.ui.component.dialog

import android.content.Context
import android.view.View
import com.titanbbl.funny.face.filter.game.R
import com.titanbbl.funny.face.filter.game.databinding.DialogConnectionBinding
import com.titanbbl.funny.face.filter.game.ui.bases.BaseDialog

class DialogConnect(
    private val mContext: Context,
    private val onRetryClick: (() -> Unit)? = null
) : BaseDialog<DialogConnectionBinding>(mContext) {

    override fun getLayoutDialog(): Int {
        return R.layout.dialog_connection
    }

    override fun initViews() {

        setCancelable(false)
        setCanceledOnTouchOutside(false)

        window?.setLayout(
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onClickViews() {

        mBinding.btnRetry.setOnClickListener {
            onRetryClick?.invoke()
            dismiss()
        }
    }

    fun showWithAnimation() {
        show()
        mBinding.root.alpha = 0f
        mBinding.root.animate()
            .alpha(1f)
            .setDuration(300)
            .start()
    }

    fun dismissWithAnimation() {
        mBinding.root.animate()
            .alpha(0f)
            .setDuration(200)
            .withEndAction {
                dismiss()
            }
            .start()
    }

    companion object {

        fun show(
            context: Context,
            onRetryClick: (() -> Unit)? = null
        ): DialogConnect {
            return DialogConnect(context, onRetryClick).apply {
                show()
            }
        }
    }
}
