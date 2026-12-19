package com.maplesu.core.ui.screen.yuyu

/**
 * yuyu 临时预览开关。
 * FORCE_INSTALLED = true 时，首页强制按「已刷写 / 工作中」态渲染，仅用于 UI 验收。
 * 待真机刷入验证通过后，把它改回 false 即可撤回（无其他副作用）。
 */
object YuyuDemo {
    const val FORCE_INSTALLED: Boolean = true
}
