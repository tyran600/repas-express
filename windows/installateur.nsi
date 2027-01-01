Unicode true
!include MUI2.nsh
Name "Repas Express"
OutFile "..\RepasExpress-Installation.exe"
InstallDir "$LOCALAPPDATA\Programs\Repas Express"
RequestExecutionLevel user
SetCompressor /SOLID lzma
!define MUI_ICON "..\icon.ico"
!define MUI_FINISHPAGE_RUN "$INSTDIR\Repas Express.exe"
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "French"
!define K "Software\Microsoft\Windows\CurrentVersion\Uninstall\RepasExpress"
Section
DetailPrint "Fermeture de Repas Express..."
nsExec::Exec 'taskkill /IM "Repas Express.exe"'
Pop $0
Sleep 2000
nsExec::Exec 'taskkill /F /T /IM "Repas Express.exe"'
Pop $0
Sleep 1500
SetOutPath "$INSTDIR"
File /r "app\*.*"
WriteUninstaller "$INSTDIR\Desinstaller.exe"
CreateShortcut "$DESKTOP\Repas Express.lnk" "$INSTDIR\Repas Express.exe"
CreateShortcut "$SMPROGRAMS\Repas Express.lnk" "$INSTDIR\Repas Express.exe"
WriteRegStr HKCU "${K}" "DisplayName" "Repas Express"
WriteRegStr HKCU "${K}" "DisplayIcon" "$INSTDIR\Repas Express.exe"
WriteRegStr HKCU "${K}" "DisplayVersion" "3"
WriteRegStr HKCU "${K}" "UninstallString" '"$INSTDIR\Desinstaller.exe"'
SectionEnd
Section Uninstall
nsExec::Exec 'taskkill /F /T /IM "Repas Express.exe"'
Pop $0
Sleep 1500
Delete "$DESKTOP\Repas Express.lnk"
Delete "$SMPROGRAMS\Repas Express.lnk"
RMDir /r "$INSTDIR\locales"
RMDir /r "$INSTDIR\resources"
Delete "$INSTDIR\*.*"
RMDir "$INSTDIR"
DeleteRegKey HKCU "${K}"
SectionEnd
