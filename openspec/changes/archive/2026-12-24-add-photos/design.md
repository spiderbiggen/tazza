# Design

## Context

See `proposal.md` for motivation, and the change `add-images-api` for the rules of the API.

## Decisions

### A photo is uploaded when it is chosen

The form then only keeps its id, which survives the system ending the app, as the camera makes likely. Saving waits for the upload. *Alternative:* uploading when the form is saved. The form would have to keep the file itself, and a slow upload would come at the moment the user wants to leave.

### Photos that are no longer used are deleted after saving

The form remembers which photos it replaced, and asks the server to delete them once the row is stored. Before that the user can still leave the form without saving. A refusal is ignored, because the server refuses while something else uses the photo. A photo that was uploaded in a form that is then left without saving stays on the server.

### Shrinking with the image loader

Coil already reads every format of the phone, applies the orientation and reads no more pixels than needed. The result is sent as WebP, which keeps transparency. The web view sends the file as it is, and the server shrinks it.

### The camera app takes the photo

It writes to a file in the cache that only it gets access to. The app deletes that file after reading it. So the app needs no camera permission.

### The data layer knows how to load a photo

A photo is asked for by its id and size. `:data` tells Coil which address that is and gives it the HTTP client, which sends the token. That is needed while a new photo is not on a bean yet.
