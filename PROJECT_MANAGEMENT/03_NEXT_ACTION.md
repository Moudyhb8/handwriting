# Nächste Aktion · In android/app/src/main/java/com/handscript/app/presentation/studio/StudioModel.kt bei prepareInput die Behandlung reiner Bildseiten vom Lösungsweg trennen. Zuerst in PreviewJourneyTest.kt mit synthetischer Scan-PDF prüfen, dass vor Zustimmung kein Auftrag entsteht und das eigene Schriftprofil unverändert bleibt.

Get-Content android/app/src/main/java/com/handscript/app/presentation/studio/StudioModel.kt -Encoding UTF8 | Select-String 'private suspend fun prepareInput' -Context 0,28
