@echo off
 title RoomSync Desktop
 echo Starting RoomSync Desktop...
 where mvn >nul 2>nul
 if errorlevel 1 (
   echo Maven was not found. Install Apache Maven 3.9+ and Java 17+, then try again.
   pause
   exit /b 1
 )
 mvn -q javafx:run
 if errorlevel 1 pause
