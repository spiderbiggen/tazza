# Spec Delta

## ADDED Requirements

### Requirement: Photos of beans and roasters
The app SHALL show the photo of a bean instead of the bean glyph wherever it shows a thumbnail of it, and the logo of a roaster in the catalog. The glyph SHALL show while there is no photo or it cannot be loaded. On Android, photos that were shown before SHALL also show without a connection.

#### Scenario: Bean with a photo
- **WHEN** a bean with a photo is shown in the catalog, the bags, Home or its own screen
- **THEN** its photo is shown

#### Scenario: Photo cannot be loaded
- **WHEN** the photo of a bean cannot be loaded
- **THEN** the bean glyph is shown in its place
