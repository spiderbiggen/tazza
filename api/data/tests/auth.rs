//! Tests for the user and token queries, which need a real Postgres, see "Database tests" in
//! `README.md`.

use data::models::{NewToken, NewUser};
use data::{Error, Pool, Uuid};

async fn user(pool: &Pool, name: &str) -> Uuid {
    let user = NewUser {
        id: Uuid::now_v7(),
        username: name.to_owned(),
        password_hash: "hash".to_owned(),
        is_admin: false,
    };
    data::users::insert(pool, &user).await.unwrap();
    user.id
}

#[sqlx::test(migrations = "./migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL)"]
async fn tokens_authenticate_until_revoked_and_only_by_their_owner(pool: Pool) {
    let owner = user(&pool, "owner").await;
    let other = user(&pool, "other").await;
    let token = NewToken {
        id: Uuid::now_v7(),
        owner_id: owner,
        name: "phone".to_owned(),
        token_hash: vec![1, 2, 3],
        lifetime: None,
    };
    data::tokens::insert(&pool, &token).await.unwrap();
    let caller = data::tokens::authenticate(&pool, &[1, 2, 3]).await.unwrap();
    assert_eq!(caller.map(|caller| caller.id), Some(owner));
    assert!(
        data::tokens::authenticate(&pool, &[9])
            .await
            .unwrap()
            .is_none()
    );

    let foreign = data::tokens::revoke(&pool, token.id, other).await;
    assert!(matches!(foreign, Err(Error::NotFound)));
    data::tokens::revoke(&pool, token.id, owner).await.unwrap();
    assert!(
        data::tokens::authenticate(&pool, &[1, 2, 3])
            .await
            .unwrap()
            .is_none()
    );
    let again = data::tokens::revoke(&pool, token.id, owner).await;
    assert!(matches!(again, Err(Error::NotFound)));
}

#[sqlx::test(migrations = "./migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL)"]
async fn usernames_are_unique_ignoring_case(pool: Pool) {
    user(&pool, "Stefan").await;
    let duplicate = NewUser {
        id: Uuid::now_v7(),
        username: "stefan".to_owned(),
        password_hash: "hash".to_owned(),
        is_admin: false,
    };
    let result = data::users::insert(&pool, &duplicate).await;
    assert!(matches!(result, Err(Error::UniqueViolation(_))));
    let found = data::users::find_login(&pool, "STEFAN").await.unwrap();
    assert!(found.is_some());
}

#[sqlx::test(migrations = "./migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL)"]
async fn the_use_of_a_token_is_stored_once_a_minute(pool: Pool) {
    let token = NewToken {
        id: Uuid::now_v7(),
        owner_id: user(&pool, "owner").await,
        name: "phone".to_owned(),
        token_hash: vec![1, 2, 3],
        lifetime: None,
    };
    data::tokens::insert(&pool, &token).await.unwrap();
    // How long ago it was used before the request, and whether the request is stored.
    for (before, is_stored) in [(None, true), (Some(50), false), (Some(70), true)] {
        sqlx::query("UPDATE api_token SET last_used_at = NOW() - $1 * INTERVAL '1 second'")
            .bind(before)
            .execute(&pool)
            .await
            .unwrap();
        let caller = data::tokens::authenticate(&pool, &[1, 2, 3]).await.unwrap();
        assert!(caller.is_some());
        let is_recent: bool = sqlx::query_scalar(
            "SELECT last_used_at > NOW() - INTERVAL '30 seconds' FROM api_token",
        )
        .fetch_one(&pool)
        .await
        .unwrap();
        assert_eq!(is_recent, is_stored, "{before:?}");
    }
}
