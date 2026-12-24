# Spec Delta

## MODIFIED Requirements

### Requirement: Visibility
Recipes SHALL be personal by default, with an `is_public` flag (default off) that makes one readable without a token through `GET /api/v1/recipes`. Only the owner changes a recipe, with `PUT` and `DELETE /api/v1/me/recipes/{id}`; for anyone else, also an admin, it MUST be reported as not found there. Built-in recipes and methods are always public, read-only and copied to edit. A recipe with one of the user's own methods MUST NOT be public, because others cannot see that method.

#### Scenario: Public recipe
- **WHEN** an owner sets `is_public` on a recipe
- **THEN** an anonymous client can read it but not change it

#### Scenario: Sharing a recipe with an own method
- **WHEN** a client sends a public recipe with one of the user's own methods
- **THEN** the system responds 422 and saves nothing

#### Scenario: Private recipe
- **WHEN** a client without a token requests a recipe that is not public
- **THEN** the system responds 404

#### Scenario: Built-in recipe
- **WHEN** a user replaces or deletes a built-in recipe
- **THEN** the system responds 404 and the recipe is unchanged

### Requirement: Own methods
A user SHALL be able to list, add, rename and delete own brew methods with `/api/v1/me/methods`. They have a name and a category, and are visible to their owner only. An own method can be used in the owner's recipes and brews. Deleting one MUST leave the recipes and brews that use it.

#### Scenario: Add a method
- **WHEN** a user sends a method "Moka pot" of category `other` with a new id
- **THEN** the system responds 201, the method is in their list, and `GET /api/v1/methods` does not return it

#### Scenario: Method of another user
- **WHEN** a client sends a recipe or a brew with another user's method
- **THEN** the system responds 422, the same as for a method that does not exist

#### Scenario: Built-in method
- **WHEN** a user renames or deletes a built-in method
- **THEN** the system responds 404 and the method is unchanged
