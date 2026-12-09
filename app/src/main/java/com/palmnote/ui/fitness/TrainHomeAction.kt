package com.palmnote.ui.fitness

/** 一个选中日只有一个主操作；正在进行的训练优先于所有新开练入口。 */
internal enum class TrainHomeAction { LOADING, RESUME, PLAN, EXTRA, CHOOSE, EMPTY }

internal fun trainHomeAction(ui: FitnessUiState): TrainHomeAction = when {
    !ui.ready -> TrainHomeAction.LOADING
    ui.activeSession != null -> TrainHomeAction.RESUME
    ui.daySessions.any { !it.isActive } -> TrainHomeAction.EXTRA
    ui.plannedPreview?.items?.isNotEmpty() == true -> TrainHomeAction.PLAN
    ui.templates.any { it.items.isNotEmpty() } -> TrainHomeAction.CHOOSE
    else -> TrainHomeAction.EMPTY
}
