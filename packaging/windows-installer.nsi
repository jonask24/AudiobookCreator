; The Windows installer of Audiobook Creator. package-exe.sh builds it with NSIS and passes:
;   VERSION          the version of the application, such as 2.0
;   WINDOWS_VERSION  the same version as the four numbers that Windows records for a file, such as 2.0.0.0
;   SOURCE           the folder with what is installed: the JAR, the icon and the Java runtime in "runtime"
;   OUTPUT           the installer file to write
;
; The application is installed for all users, with shortcuts in the Start menu and on the desktop, and is
; listed among the installed applications of Windows, from where it can be removed.

Unicode true
SetCompressor /SOLID lzma
RequestExecutionLevel admin

!include "MUI2.nsh"

!define NAME "Audiobook Creator"
!define VENDOR "jk24"
!define JAR "audiobook-creator.jar"
!define ICON "audiobook-creator.ico"
!define UNINSTALLER "Uninstall.exe"
; Where Windows keeps what it lists among the installed applications
!define UNINSTALL_KEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\${NAME}"

Name "${NAME}"
OutFile "${OUTPUT}"
InstallDir "$PROGRAMFILES64\${NAME}"

VIProductVersion "${WINDOWS_VERSION}"
VIAddVersionKey "ProductName" "${NAME}"
VIAddVersionKey "ProductVersion" "${VERSION}"
VIAddVersionKey "CompanyName" "${VENDOR}"
VIAddVersionKey "FileDescription" "${NAME} Installer"
VIAddVersionKey "FileVersion" "${VERSION}"
VIAddVersionKey "LegalCopyright" "${VENDOR}. Released under the GNU General Public License, version 3."

!define MUI_ICON "${SOURCE}/${ICON}"
!define MUI_UNICON "${SOURCE}/${ICON}"
!define MUI_ABORTWARNING

!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "English"

; The application is started by the Java runtime that is installed with it
!macro CreateApplicationShortcut FILE
    CreateShortcut "${FILE}" "$INSTDIR\runtime\bin\javaw.exe" '-jar "$INSTDIR\${JAR}"' "$INSTDIR\${ICON}"
!macroend

Section "Install" InstallSection
    SetShellVarContext all
    SetRegView 64

    ; The runtime of an earlier version is removed first, so that none of its files are left among the new ones
    IfFileExists "$INSTDIR\${JAR}" 0 +2
        RMDir /r "$INSTDIR\runtime"

    SetOutPath "$INSTDIR"
    File "${SOURCE}/${JAR}"
    File "${SOURCE}/${ICON}"
    File /r "${SOURCE}/runtime"
    WriteUninstaller "$INSTDIR\${UNINSTALLER}"

    !insertmacro CreateApplicationShortcut "$SMPROGRAMS\${NAME}.lnk"
    !insertmacro CreateApplicationShortcut "$DESKTOP\${NAME}.lnk"

    WriteRegStr HKLM "${UNINSTALL_KEY}" "DisplayName" "${NAME}"
    WriteRegStr HKLM "${UNINSTALL_KEY}" "DisplayVersion" "${VERSION}"
    WriteRegStr HKLM "${UNINSTALL_KEY}" "Publisher" "${VENDOR}"
    WriteRegStr HKLM "${UNINSTALL_KEY}" "DisplayIcon" "$INSTDIR\${ICON}"
    WriteRegStr HKLM "${UNINSTALL_KEY}" "InstallLocation" "$INSTDIR"
    WriteRegStr HKLM "${UNINSTALL_KEY}" "UninstallString" '"$INSTDIR\${UNINSTALLER}"'
    WriteRegDWORD HKLM "${UNINSTALL_KEY}" "NoModify" 1
    WriteRegDWORD HKLM "${UNINSTALL_KEY}" "NoRepair" 1
    ; The size that Windows shows for the application, in kilobytes
    SectionGetSize ${InstallSection} $0
    WriteRegDWORD HKLM "${UNINSTALL_KEY}" "EstimatedSize" $0
SectionEnd

; Removes what was installed. The settings of the user are left, as they would be wanted again after an
; update.
Section "Uninstall"
    SetShellVarContext all
    SetRegView 64

    Delete "$SMPROGRAMS\${NAME}.lnk"
    Delete "$DESKTOP\${NAME}.lnk"
    RMDir /r "$INSTDIR\runtime"
    Delete "$INSTDIR\${JAR}"
    Delete "$INSTDIR\${ICON}"
    Delete "$INSTDIR\${UNINSTALLER}"
    ; Removed only if nothing else was put in the folder
    RMDir "$INSTDIR"
    DeleteRegKey HKLM "${UNINSTALL_KEY}"
SectionEnd
