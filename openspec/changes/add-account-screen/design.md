# Design

## Decisions

### The user chooses the place first

On Android the system asks where to save a file before there is one, and gives access to only that file. So the app needs no permission. In the browser the file is made in memory and downloaded, since most browsers offer nothing else.

### Written as it arrives

Photos can be larger than the memory of a phone, so on Android each part goes to the file at once. A failed export removes its file: half a zip looks like a backup and is not one. When nothing arrived, a file that was there before stays as it was.

### Waiting edits first

The export is made by the server, so edits that wait on the device are sent first. When that is not possible the server is not there to export from either.

### Logout without the server

A logout clears the device, also when the server cannot be reached. The token then stays valid on the server, so the screen says that. Edits that still wait would be lost, so the question before it names their number.
