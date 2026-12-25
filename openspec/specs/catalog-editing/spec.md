# catalog-editing Specification

## Purpose

How users extend the shared catalog from the app, and correct or remove what they added.

## Requirements

### Requirement: Add to catalog
The catalog SHALL offer to add something to it, after a login when the user is logged out. The user SHALL choose between a bean, a roaster, a grinder, a brewer and the beans of a shop, and SHALL be told that others can use what they add. While the catalog shows one kind, the form for that kind SHALL open without the choice. After saving, going back SHALL lead to the catalog, not to the choice or the form.

#### Scenario: Choose a kind
- **WHEN** a logged-in user chooses to add something and then "Roaster"
- **THEN** the form for a new roaster opens

#### Scenario: Back from a form
- **WHEN** the user goes back from the form without saving
- **THEN** the choice of what to add is shown

#### Scenario: Logged out
- **WHEN** a logged-out user chooses to add something
- **THEN** the login is shown, followed by the choice

#### Scenario: One kind
- **WHEN** the catalog shows only beans and the user chooses to add something
- **THEN** the form for a new bean opens

### Requirement: Roaster form
The roaster form SHALL have a name, a country and a website, of which only the name is required.

#### Scenario: Only a name
- **WHEN** the user enters a name and saves
- **THEN** the roaster is stored and shown in the catalog

### Requirement: Grinder model form
The grinder model form SHALL have a brand, a model, other names, how it is set (one dial, clicks, or a coarse and a fine dial), whether lower or higher is finer, and the lowest setting, highest setting and step of each dial. All but the other names SHALL be required. It SHALL NOT be possible to save a dial whose highest setting is not above its lowest or whose step is not above zero.

#### Scenario: Clicks
- **WHEN** the user enters a brand, a model and clicks from 0 to 40, and saves
- **THEN** the model is stored with steps of 1 and lower as finer

#### Scenario: Two dials
- **WHEN** the user chooses a coarse and a fine dial
- **THEN** the form asks for the settings of both, and cannot be saved without them

#### Scenario: Highest below lowest
- **WHEN** the highest setting is 10 and the lowest is 20
- **THEN** the form cannot be saved

### Requirement: Brewer model form
The brewer model form SHALL have a brand, a model, other names, a type, the temperature control and notes. The brand, model, type and temperature control SHALL be required, and the form SHALL explain what each temperature control means.

#### Scenario: New brewer
- **WHEN** the user enters a brand and model, chooses "Filter" and that they choose the temperature, and saves
- **THEN** the model is stored and can be added to the user's own gear

### Requirement: Correcting a shared row
A user SHALL be offered to change the roasters and models they added, and an admin all of them. The form SHALL start with the stored values, and what it does not show SHALL stay as it is. When the server refuses a change because others use the row, the form SHALL say so and keep the values.

#### Scenario: Own roaster
- **WHEN** the user corrects the name of a roaster they added
- **THEN** the catalog shows the new name, also with its beans

#### Scenario: Added by someone else
- **WHEN** the catalog shows a roaster that someone else added to a user who is not an admin
- **THEN** changing it is not offered

#### Scenario: Used by others
- **WHEN** the user corrects a grinder model that someone else has added to their gear since
- **THEN** the form says it can no longer be changed, because others use it

#### Scenario: Gone in the meantime
- **WHEN** the user opens a roaster that was deleted on another device
- **THEN** the app says it is no longer there and offers to go back

### Requirement: Deleting a shared row
Whoever may change a roaster or model SHALL be able to delete it after confirming it. The app SHALL say that it disappears for everyone. A row that is still used SHALL stay, and the app SHALL say why.

#### Scenario: Confirmed
- **WHEN** the user deletes a roaster without beans and confirms
- **THEN** the catalog is shown without it

#### Scenario: Still used
- **WHEN** the user deletes a roaster that has beans
- **THEN** the form says it is still used, and the roaster stays

### Requirement: Keeping unsaved catalog entries
The forms for shared rows SHALL keep what was entered when saving fails, through rotation and when the system ends the app. Trying again MUST NOT store anything twice.

#### Scenario: Response lost
- **WHEN** a roaster was stored but the response was lost, and the user tries again
- **THEN** one roaster is stored, with the values of the last attempt

#### Scenario: Token revoked
- **WHEN** saving fails because the token was revoked and the user logs in again
- **THEN** the form is shown with the values entered before

### Requirement: Correcting a bean
A user SHALL be offered to change the beans they added, and an admin all of them, with the form for a new bean. It SHALL start with the stored values, and a roast level that the app does not know SHALL stay as it is until the user chooses one. The form SHALL NOT be shown when the name of the bean's roaster cannot be loaded, but a retry. A refusal because others use the bean SHALL be explained, and the values kept.

#### Scenario: Other roaster
- **WHEN** the user clears the roaster of their bean, chooses another and saves
- **THEN** the bean refers to the other roaster and its other facts are unchanged

#### Scenario: Roaster cannot be loaded
- **WHEN** the bean loads but its roaster does not
- **THEN** a message and a retry are shown, not a form without a roaster

#### Scenario: Used by others
- **WHEN** someone else has added a bag of the bean since
- **THEN** the form says it can no longer be changed, because others use it

### Requirement: Deleting a bean
Whoever may change a bean SHALL be able to delete it after confirming it. The app SHALL say that it disappears for everyone, and SHALL then show the screen from which the bean was opened. A bean that is still used SHALL stay, and the app SHALL say why.

#### Scenario: Added twice
- **WHEN** the user opens a bean from the catalog, deletes it and confirms
- **THEN** the catalog is shown without it

#### Scenario: Bean with a bag
- **WHEN** the user deletes a bean of which there is a bag
- **THEN** the form says it is still used, and the bean stays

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
