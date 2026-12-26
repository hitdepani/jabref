package org.jabref.gui.help;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import javafx.scene.control.ButtonType;

import org.jabref.gui.DialogService;
import org.jabref.gui.desktop.os.NativeDesktop;
import org.jabref.gui.preferences.GuiPreferences;
import org.jabref.gui.testutils.JavaFxTest;
import org.jabref.logic.InternalPreferences;
import org.jabref.logic.l10n.Language;
import org.jabref.logic.l10n.Localization;
import org.jabref.logic.util.TaskExecutor;
import org.jabref.logic.util.Version;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@NullMarked
class VersionWorkerTest extends JavaFxTest {

    private final Version installedVersion = Version.parse("5.6");
    private final Version newerVersion = Version.parse("5.7");

    private DialogService dialogService = mock(DialogService.class);
    private NativeDesktop nativeDesktop = mock(NativeDesktop.class);
    private InternalPreferences internalPreferences = mock(InternalPreferences.class);
    private VersionWorker versionWorker = createVersionWorker();

    @BeforeEach
    void setUp() {
        Localization.setLanguage(Language.ENGLISH);
        dialogService = mock(DialogService.class);
        nativeDesktop = mock(NativeDesktop.class);
        internalPreferences = mock(InternalPreferences.class);
        versionWorker = createVersionWorker();
    }

    private VersionWorker createVersionWorker() {
        GuiPreferences preferences = mock(GuiPreferences.class);
        when(preferences.getInternalPreferences()).thenReturn(internalPreferences);
        return new VersionWorker(
                installedVersion,
                dialogService,
                mock(TaskExecutor.class),
                preferences,
                nativeDesktop
        );
    }

    private static ButtonType findButtonType(NewVersionDialog dialog, String text) {
        return dialog.getDialogPane().getButtonTypes().stream()
                     .filter(buttonType -> text.equals(buttonType.getText()))
                     .findFirst()
                     .orElseThrow();
    }

    @Test
    void ignoreUpdateButtonReturnsTrue() {
        AtomicReference<Boolean> result = new AtomicReference<>(false);
        interact(() -> {
            NewVersionDialog dialog = new NewVersionDialog(installedVersion, newerVersion, dialogService, nativeDesktop);
            ButtonType ignoreButton = findButtonType(dialog, Localization.lang("Ignore this update"));
            result.set(Boolean.TRUE.equals(dialog.getResultConverter().call(ignoreButton)));
        });
        assertTrue(result.get());
    }

    @Test
    void remindMeLaterButtonReturnsFalse() {
        AtomicReference<Boolean> result = new AtomicReference<>(true);
        interact(() -> {
            NewVersionDialog dialog = new NewVersionDialog(installedVersion, newerVersion, dialogService, nativeDesktop);
            ButtonType remindLaterButton = findButtonType(dialog, Localization.lang("Remind me later"));
            result.set(Boolean.TRUE.equals(dialog.getResultConverter().call(remindLaterButton)));
        });
        assertFalse(result.get());
    }

    @Test
    void downloadUpdateButtonOpensBrowserAndReturnsFalse() {
        AtomicReference<Boolean> result = new AtomicReference<>(true);
        interact(() -> {
            NewVersionDialog dialog = new NewVersionDialog(installedVersion, newerVersion, dialogService, nativeDesktop);
            ButtonType downloadButton = findButtonType(dialog, Localization.lang("Download update"));
            result.set(Boolean.TRUE.equals(dialog.getResultConverter().call(downloadButton)));
        });
        assertFalse(result.get());
        verify(nativeDesktop).openBrowserShowPopup(Version.JABREF_DOWNLOAD_URL, dialogService);
    }

    @Test
    void showUpdateInfoSavesIgnoredVersionWhenDialogReturnsTrue() {
        when(internalPreferences.getIgnoredVersion()).thenReturn(Version.parse("5.5"));
        when(dialogService.<Boolean>showCustomDialogAndWait(any())).thenReturn(Optional.of(true));

        interact(() -> versionWorker.showUpdateInfo(Optional.of(newerVersion), false));

        verify(internalPreferences).setIgnoredVersion(newerVersion);
    }

    @Test
    void showUpdateInfoDoesNotSaveIgnoredVersionWhenNotIgnoredOrDismissed() {
        when(internalPreferences.getIgnoredVersion()).thenReturn(Version.parse("5.5"));
        when(dialogService.<Boolean>showCustomDialogAndWait(any()))
                .thenReturn(Optional.of(false))
                .thenReturn(Optional.empty());

        interact(() -> {
            versionWorker.showUpdateInfo(Optional.of(newerVersion), false);
            versionWorker.showUpdateInfo(Optional.of(newerVersion), false);
        });

        verify(internalPreferences, never()).setIgnoredVersion(any());
    }

    @Test
    void showUpdateInfoSkipsDialogWhenVersionAlreadyIgnored() {
        when(internalPreferences.getIgnoredVersion()).thenReturn(newerVersion);

        interact(() -> versionWorker.showUpdateInfo(Optional.of(newerVersion), false));

        verify(dialogService, never()).showCustomDialogAndWait(any());
    }
}
