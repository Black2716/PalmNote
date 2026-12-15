package com.palmnote.ui.backup

import android.app.Application
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.AnnotatedString
import com.palmnote.data.backup.BackupInfo
import com.palmnote.data.backup.BackupKind
import com.palmnote.data.backup.BackupState
import com.palmnote.ui.theme.PalmNoteTheme
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class, qualifiers = "zh")
class BackupScreenRestoreUiTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `外部文件恢复的密码框保持为空`() {
        val backup = encryptedBackupFile()
        val viewModel = viewModel(
            folderBackups = listOf(
                BackupViewModel.FolderBackup(
                    name = backup.name,
                    uri = Uri.fromFile(backup),
                    date = System.currentTimeMillis(),
                    size = backup.length(),
                    kind = BackupKind.PORTABLE
                )
            )
        )

        compose.setContent {
            PalmNoteTheme { BackupScreen(viewModel = viewModel) }
        }
        openBackupCandidate("可换机 · 文件夹 · 4 B")

        compose.onNode(hasSetTextAction()).assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.InputText,
                AnnotatedString("")
            )
        )
    }

    @Test
    fun `本机备份恢复仍预填已保存密码`() {
        val backup = encryptedBackupFile()
        val viewModel = viewModel(
            localBackups = listOf(
                BackupInfo(
                    fileName = backup.name,
                    filePath = backup.absolutePath,
                    date = System.currentTimeMillis(),
                    size = backup.length(),
                    checksum = "",
                    kind = BackupKind.SNAPSHOT
                )
            )
        )

        compose.setContent {
            PalmNoteTheme { BackupScreen(viewModel = viewModel) }
        }
        openBackupCandidate("恢复前快照 · 本机 · 4 B")

        compose.onNode(hasSetTextAction()).assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.InputText,
                AnnotatedString("本机密码")
            )
        )
    }

    @Test
    fun `恢复进行中显示不可取消提示并禁用顶栏返回`() {
        val backup = encryptedBackupFile()
        val restoreState = MutableStateFlow<BackupState>(BackupState.Idle)
        val viewModel = viewModel(
            localBackups = listOf(
                BackupInfo(
                    fileName = backup.name,
                    filePath = backup.absolutePath,
                    date = System.currentTimeMillis(),
                    size = backup.length(),
                    checksum = "",
                    kind = BackupKind.SNAPSHOT
                )
            ),
            backupState = restoreState
        )
        every { viewModel.restoreFromLocalFile(any(), any()) } answers {
            restoreState.value = BackupState.Progress(40)
        }

        compose.setContent {
            PalmNoteTheme { BackupScreen(viewModel = viewModel) }
        }
        openBackupCandidate("恢复前快照 · 本机 · 4 B")
        compose.onAllNodesWithText("恢复").onLast().performClick()

        compose.onNodeWithText("正在恢复数据…").assertIsDisplayed()
        compose.onNodeWithText("恢复期间不能操作应用，完成后将自动重启").assertIsDisplayed()
        compose.onNodeWithContentDescription("返回").assertIsNotEnabled()

        compose.activity.onBackPressedDispatcher.onBackPressed()
        compose.onNodeWithText("正在恢复数据…").assertIsDisplayed()
    }

    private fun openBackupCandidate(meta: String) {
        compose.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasText("已有备份"))
        compose.onNodeWithText("已有备份").performClick()
        compose.onNodeWithText(meta).performClick()
    }

    private fun encryptedBackupFile(): File = tempFolder.newFile("restore.palmnote").also {
        it.writeBytes("PNBK".toByteArray())
    }

    private fun viewModel(
        localBackups: List<BackupInfo> = emptyList(),
        folderBackups: List<BackupViewModel.FolderBackup> = emptyList(),
        backupState: MutableStateFlow<BackupState> = MutableStateFlow(BackupState.Idle)
    ): BackupViewModel = mockk(relaxed = true) {
        every { this@mockk.backupState } returns backupState
        every { autoBackupSettings } returns MutableStateFlow(BackupViewModel.AutoBackupSettings())
        every { backupPasswordSet } returns MutableStateFlow(true)
        every { backupPasswordEverSet } returns flowOf(true)
        every { backupLocation } returns MutableStateFlow(BackupViewModel.BackupLocation(true, null))
        every { loadBackupPassword() } returns "本机密码"
        coEvery { listLocalBackups() } returns localBackups
        coEvery { listBackupsInDir() } returns folderBackups
    }
}
