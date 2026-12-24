# Spec Delta

## ADDED Requirements

### Requirement: Photo in a form
The forms for beans and roasters SHALL offer one optional photo, taken with the camera or chosen from the device, that can be replaced and removed. On Android the app SHALL shrink it to at most 1024 pixels on the long side before uploading it. The form cannot be saved during the upload.

#### Scenario: Photo of a bag
- **WHEN** the user takes a photo in the form for a bean and saves
- **THEN** the bean is stored with that photo

#### Scenario: Correcting something else
- **WHEN** the user changes only the name of a bean with a photo
- **THEN** the bean keeps its photo

#### Scenario: No camera
- **WHEN** the device has no camera
- **THEN** adding a photo goes straight to choosing one

#### Scenario: Upload fails
- **WHEN** the photo cannot be uploaded
- **THEN** the form says why, keeps what was entered and can be saved without the new photo

#### Scenario: App ended during the camera
- **WHEN** the system ends the app while the camera is open, and the user takes the photo
- **THEN** the form still has what was entered, and gets the photo

### Requirement: Photos that are replaced
After saving a form in which a photo was replaced or removed, or deleting the row, the app SHALL ask the server to delete the photos that the row no longer uses. A refusal SHALL NOT be shown.

#### Scenario: Replaced photo
- **WHEN** the user replaces the photo of a bean and saves
- **THEN** the old photo is deleted from the server

#### Scenario: Left without saving
- **WHEN** the user removes the photo of a bean and leaves the form without saving
- **THEN** the bean still has its photo
