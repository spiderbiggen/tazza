//! Tests for the catalog and token queries, which need a real Postgres, see "Database tests" in
//! `README.md`.

use data::models::{BeanFields, BeanFilter, NewRoaster, NewToken, NewUser};
use data::{Error, Pool, Uuid};

fn fields(name: &str) -> BeanFields {
    BeanFields {
        roaster_id: None,
        name: name.to_owned(),
        origin_country: Some("Ethiopia".to_owned()),
        process: None,
        variety: None,
        roast_level: Some("light".to_owned()),
        flavor_notes: vec!["blueberry".to_owned()],
        is_blend: false,
        barcode: None,
    }
}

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

async fn bean(pool: &Pool, created_by: Uuid, name: &str, tags: &[&str]) -> Uuid {
    let id = Uuid::now_v7();
    let tags: Vec<String> = tags.iter().map(ToString::to_string).collect();
    let mut transaction = data::begin(pool).await.unwrap();
    data::beans::insert(&mut *transaction, id, created_by, &fields(name))
        .await
        .unwrap();
    data::beans::set_flavor_tags(&mut transaction, id, &tags)
        .await
        .unwrap();
    data::commit(transaction).await.unwrap();
    id
}

#[sqlx::test(migrations = "./migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL)"]
async fn the_flavor_vocabulary_is_seeded_in_order(pool: Pool) {
    let tags = data::flavor_tags::list(&pool).await.unwrap();
    let ids: Vec<&str> = tags.iter().map(|tag| tag.id.as_str()).collect();
    assert_eq!(
        ids,
        [
            "fruity",
            "floral",
            "sweet",
            "nutty_cocoa",
            "spicy",
            "roasted"
        ]
    );
}

#[sqlx::test(migrations = "./migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL)"]
async fn tags_are_replaced_deduplicated_and_sorted(pool: Pool) {
    let owner = user(&pool, "owner").await;
    let id = bean(&pool, owner, "A", &["fruity", "floral", "fruity"]).await;
    assert_eq!(
        data::beans::get(&pool, id).await.unwrap().flavor_tags,
        ["floral", "fruity"]
    );

    let mut connection = pool.acquire().await.unwrap();
    data::beans::set_flavor_tags(&mut connection, id, &["spicy".to_owned()])
        .await
        .unwrap();
    assert_eq!(
        data::beans::get(&pool, id).await.unwrap().flavor_tags,
        ["spicy"]
    );
}

#[sqlx::test(migrations = "./migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL)"]
async fn an_unknown_tag_is_a_foreign_key_violation(pool: Pool) {
    let owner = user(&pool, "owner").await;
    let id = bean(&pool, owner, "A", &[]).await;
    let mut connection = pool.acquire().await.unwrap();
    let result = data::beans::set_flavor_tags(&mut connection, id, &["bogus".to_owned()]).await;
    assert!(matches!(result, Err(Error::ForeignKeyViolation(_))));
}

#[sqlx::test(migrations = "./migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL)"]
async fn a_rolled_back_transaction_leaves_no_bean(pool: Pool) {
    let owner = user(&pool, "owner").await;
    let id = Uuid::now_v7();
    let mut transaction = data::begin(&pool).await.unwrap();
    data::beans::insert(&mut *transaction, id, owner, &fields("A"))
        .await
        .unwrap();
    drop(transaction);
    assert!(matches!(
        data::beans::get(&pool, id).await,
        Err(Error::NotFound)
    ));
}

#[sqlx::test(migrations = "./migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL)"]
async fn filters_combine_and_tags_match_any(pool: Pool) {
    let owner = user(&pool, "owner").await;
    bean(&pool, owner, "A", &["fruity"]).await;
    bean(&pool, owner, "B", &["roasted"]).await;
    bean(&pool, owner, "C", &[]).await;

    let names = |beans: Vec<data::models::Bean>| -> Vec<String> {
        beans.into_iter().map(|bean| bean.name).collect()
    };
    let any = BeanFilter {
        flavor_tags: Some(vec!["fruity".to_owned(), "roasted".to_owned()]),
        ..BeanFilter::default()
    };
    assert_eq!(
        names(data::beans::list(&pool, &any).await.unwrap()),
        ["A", "B"]
    );

    let combined = BeanFilter {
        origin_country: Some("Brazil".to_owned()),
        flavor_tags: Some(vec!["fruity".to_owned()]),
        ..BeanFilter::default()
    };
    assert!(
        data::beans::list(&pool, &combined)
            .await
            .unwrap()
            .is_empty()
    );
    let all = data::beans::list(&pool, &BeanFilter::default())
        .await
        .unwrap();
    assert_eq!(names(all), ["A", "B", "C"]);
}

#[sqlx::test(migrations = "./migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL)"]
async fn a_bean_can_only_reference_an_existing_roaster(pool: Pool) {
    let owner = user(&pool, "owner").await;
    let mut with_roaster = fields("A");
    with_roaster.roaster_id = Some(Uuid::now_v7());
    let result = data::beans::insert(&pool, Uuid::now_v7(), owner, &with_roaster).await;
    assert!(matches!(result, Err(Error::ForeignKeyViolation(_))));

    let roaster = NewRoaster {
        id: Uuid::now_v7(),
        name: "Roastery".to_owned(),
        country: None,
        website: None,
    };
    data::roasters::insert(&pool, owner, &roaster)
        .await
        .unwrap();
    let duplicate = data::roasters::insert(&pool, owner, &roaster).await;
    assert!(matches!(duplicate, Err(Error::UniqueViolation(_))));
}

#[sqlx::test(migrations = "./migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL)"]
async fn updating_a_missing_bean_is_not_found(pool: Pool) {
    let result = data::beans::update(&pool, Uuid::now_v7(), &fields("A")).await;
    assert!(matches!(result, Err(Error::NotFound)));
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
