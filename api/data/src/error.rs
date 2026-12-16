#[derive(Debug)]
pub enum Error {
    /// A unique constraint was violated (for example an id that exists).
    Conflict,
    /// A foreign key points at a row that does not exist.
    MissingReference,
    NotFound,
    /// The caller may not change this row.
    Forbidden,
    Database(sqlx::Error),
}

impl From<sqlx::Error> for Error {
    fn from(err: sqlx::Error) -> Self {
        let code = err
            .as_database_error()
            .and_then(|e| e.code())
            .map(|c| c.into_owned());
        match code.as_deref() {
            Some("23505") => Error::Conflict,
            Some("23503") => Error::MissingReference,
            _ => Error::Database(err),
        }
    }
}

impl std::fmt::Display for Error {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        match self {
            Error::Conflict => f.write_str("already exists"),
            Error::MissingReference => f.write_str("references a row that does not exist"),
            Error::NotFound => f.write_str("not found"),
            Error::Forbidden => f.write_str("not allowed"),
            Error::Database(e) => write!(f, "database error: {e}"),
        }
    }
}

impl std::error::Error for Error {}
