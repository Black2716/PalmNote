package com.palmnote.ui.life

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.palmnote.app.R
import com.palmnote.domain.util.AppLogger
import com.palmnote.ui.theme.Spacing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.ExperimentalCoroutinesApi

/**
 * 可重试的读取状态：不改变现有页面的列表 public API，额外携带首次加载和失败信息。
 *
 * `value == null` 只代表尚未成功读取；成功读取空列表时 `value` 是空列表，
 * 因而能区分「还没读到」「确实为空」「读取失败」。
 */
internal data class LifeReadState<T>(
    val value: T?,
    val isLoading: Boolean,
    val error: Throwable?
) {
    val hasError: Boolean get() = error != null

    companion object {
        fun <T> loading(): LifeReadState<T> = LifeReadState(value = null, isLoading = true, error = null)
        fun <T> success(value: T): LifeReadState<T> = LifeReadState(value = value, isLoading = false, error = null)
        fun <T> failure(error: Throwable): LifeReadState<T> = LifeReadState(value = null, isLoading = false, error = error)
    }
}

/**
 * 把一个冷 Flow 包成「首次加载 / 成功（包括空值）/ 失败」状态，并由 retryToken 触发重新收集。
 *
 * 取消由 `flatMapLatest` 正常传播；CancellationException 不会被转换成页面错误。
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> Flow<T>.asLifeReadState(retryToken: MutableStateFlow<Long>): Flow<LifeReadState<T>> =
    retryToken.flatMapLatest {
        this@asLifeReadState
            .map { value -> LifeReadState.success(value) }
            .onStart { emit(LifeReadState.loading()) }
            .catch { throwable ->
                if (throwable is CancellationException) throw throwable
                AppLogger.e("LifeFlow", "生活数据流读取失败", throwable)
                emit(LifeReadState.failure(throwable))
            }
    }

internal fun MutableStateFlow<Long>.requestLifeRetry() {
    value = value + 1L
}

@Composable
internal fun LifeReadLoadingState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun LifeReadErrorState(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = stringResource(R.string.life_data_load_error),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        Button(onClick = onRetry) {
            Text(stringResource(R.string.life_screen_retry))
        }
    }
}
