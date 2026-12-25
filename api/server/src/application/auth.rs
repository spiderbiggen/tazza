use crate::auth::SessionUser;
use crate::auth::password::{PasswordError, Passwords};
use crate::auth::token::{self, BROWSER_LIFETIME};
use data::Pool;
use data::Uuid;
use data::models::{NewToken, NewUser, Profile};
use std::time::Duration;
use tracing::{info, instrument};

#[derive(Debug)]
pub struct LoginRequest {
    pub username: String,
    pub password: String,
    /// A label for the device, for example "Pixel 9".
    pub device_name: String,
}

/// A new device token. `token` is the secret and is shown only once.
#[derive(Debug)]
pub struct IssuedToken {
    pub id: Uuid,
    pub device_name: String,
    pub token: String,
}

#[derive(thiserror::Error, Debug)]
pub enum LoginError {
    #[error("The device name is required")]
    MissingDeviceName,
    #[error("Wrong username or password")]
    InvalidCredentials,
    #[error(transparent)]
    Password(#[from] PasswordError),
    #[error(transparent)]
    Data(#[from] data::Error),
}

#[derive(thiserror::Error, Debug)]
pub enum RevokeError {
    #[error("Token not found")]
    NotFound,
    #[error(transparent)]
    Data(data::Error),
}

impl From<data::Error> for RevokeError {
    fn from(error: data::Error) -> Self {
        match error {
            data::Error::NotFound => Self::NotFound,
            error => Self::Data(error),
        }
    }
}

#[derive(thiserror::Error, Debug)]
pub enum CreateUserError {
    #[error("The username and password must not be blank")]
    BlankCredentials,
    #[error("That username is taken")]
    UsernameTaken,
    #[error(transparent)]
    Password(#[from] PasswordError),
    #[error(transparent)]
    Data(data::Error),
}

impl From<data::Error> for CreateUserError {
    fn from(error: data::Error) -> Self {
        match error {
            data::Error::UniqueViolation(_) => Self::UsernameTaken,
            error => Self::Data(error),
        }
    }
}

/// Exchanges a username and password for a token for one device, which ends after `lifetime` if that
/// is given. Whether the username exists is not revealed.
#[instrument(name = "application.auth.login", skip_all)]
pub async fn login(
    pool: &Pool,
    passwords: &Passwords,
    request: LoginRequest,
    lifetime: Option<Duration>,
) -> Result<IssuedToken, LoginError> {
    if request.device_name.trim().is_empty() {
        return Err(LoginError::MissingDeviceName);
    }
    let user = data::users::find_login(pool, &request.username).await?;
    let user_id = user.as_ref().map(|user| user.id);
    let hash = user.map(|user| user.password_hash);
    if !passwords.verify(request.password, hash).await? {
        return Err(LoginError::InvalidCredentials);
    }
    let owner_id = user_id.ok_or(LoginError::InvalidCredentials)?;

    let token = token::generate();
    let id = Uuid::now_v7();
    let new_token = NewToken {
        id,
        owner_id,
        name: request.device_name.clone(),
        token_hash: token::hash(&token),
        lifetime,
    };
    data::tokens::insert(pool, &new_token).await?;
    Ok(IssuedToken {
        id,
        device_name: request.device_name,
        token,
    })
}

/// Revokes one of the user's own tokens.
#[instrument(name = "application.auth.revoke_token", skip_all, fields(user_id = %user.id, token_id = %token_id))]
pub async fn revoke_token(
    pool: &Pool,
    user: &SessionUser,
    token_id: Uuid,
) -> Result<(), RevokeError> {
    Ok(data::tokens::revoke(pool, token_id, user.id).await?)
}

/// The user a bearer token belongs to, or `None` when it is unknown, ended or revoked.
#[instrument(name = "application.auth.authenticate", skip_all)]
pub async fn authenticate(pool: &Pool, bearer: &str) -> Result<Option<SessionUser>, data::Error> {
    let caller = data::tokens::authenticate(pool, &token::hash(bearer)).await?;
    Ok(caller.map(SessionUser::from))
}

/// Makes the login of a browser last as long as a new one.
#[instrument(name = "application.auth.extend_login", skip_all)]
pub async fn extend_login(pool: &Pool, token: &str) -> Result<(), data::Error> {
    data::tokens::extend(pool, &token::hash(token), BROWSER_LIFETIME).await
}

/// Revokes `token`, which may already have ended.
#[instrument(name = "application.auth.end_login", skip_all)]
pub async fn end_login(pool: &Pool, token: &str) -> Result<(), data::Error> {
    data::tokens::revoke_by_hash(pool, &token::hash(token)).await
}

/// Adds a user, whose name and password must not be blank. There is no signup yet; this is for the
/// first admin and for tests.
#[instrument(name = "application.auth.create_user", skip_all)]
pub async fn create_user(
    pool: &Pool,
    passwords: &Passwords,
    username: &str,
    password: &str,
    is_admin: bool,
) -> Result<Uuid, CreateUserError> {
    if username.trim().is_empty() || password.trim().is_empty() {
        return Err(CreateUserError::BlankCredentials);
    }
    let user = NewUser {
        id: Uuid::now_v7(),
        username: username.to_owned(),
        password_hash: passwords.hash(password.to_owned()).await?,
        is_admin,
    };
    data::users::insert(pool, &user).await?;
    Ok(user.id)
}

/// Creates the first admin when there are no users yet.
pub async fn bootstrap_admin(
    pool: &Pool,
    passwords: &Passwords,
    username: &str,
    password: &str,
) -> Result<(), CreateUserError> {
    if data::users::count(pool).await? == 0 {
        create_user(pool, passwords, username, password, true).await?;
        info!(username, "created the bootstrap admin");
    }
    Ok(())
}

/// Who `user` is.
#[instrument(name = "application.auth.profile", skip_all, fields(user_id = %user.id))]
pub async fn profile(pool: &Pool, user: &SessionUser) -> Result<Profile, data::Error> {
    data::users::profile(pool, user.id).await
}
