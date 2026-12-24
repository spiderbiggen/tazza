//! Tests for the catalog queries, which need a real Postgres, see "Database tests" in
//! `README.md`.

use data::models::{BeanFields, BeanFilter, NewUser, RoasterFields};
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
        image_id: None,
    }
}

fn roaster(name: &str) -> RoasterFields {
    RoasterFields {
        name: name.to_owned(),
        country: None,
        website: None,
        logo_image_id: None,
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
    let inserted = data::beans::insert(&mut *transaction, id, created_by, &fields(name))
        .await
        .unwrap();
    assert!(inserted);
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

    let roaster_id = Uuid::now_v7();
    data::roasters::insert(&pool, roaster_id, owner, &roaster("Roastery"))
        .await
        .unwrap();
    with_roaster.roaster_id = Some(roaster_id);
    let inserted = data::beans::insert(&pool, Uuid::now_v7(), owner, &with_roaster).await;
    assert!(inserted.unwrap());
}

#[sqlx::test(migrations = "./migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL)"]
async fn inserting_a_taken_id_changes_nothing(pool: Pool) {
    let owner = user(&pool, "owner").await;
    let id = bean(&pool, owner, "A", &[]).await;
    let inserted = data::beans::insert(&pool, id, owner, &fields("B")).await;
    assert!(!inserted.unwrap());
    assert_eq!(data::beans::get(&pool, id).await.unwrap().name, "A");

    let insert = |name| {
        let (pool, fields) = (&pool, roaster(name));
        async move { data::roasters::insert(pool, id, owner, &fields).await }
    };
    assert!(insert("A").await.unwrap());
    assert!(!insert("B").await.unwrap());
    assert_eq!(data::roasters::get(&pool, id).await.unwrap().name, "A");
}

#[sqlx::test(migrations = "./migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL)"]
async fn updating_a_missing_roaster_is_not_found(pool: Pool) {
    let result = data::roasters::update(&pool, Uuid::now_v7(), &roaster("A")).await;
    assert!(matches!(result, Err(Error::NotFound)));
}

#[sqlx::test(migrations = "./migrations")]
#[ignore = "needs a PostgreSQL server (DATABASE_URL)"]
async fn updating_a_missing_bean_is_not_found(pool: Pool) {
    let result = data::beans::update(&pool, Uuid::now_v7(), &fields("A")).await;
    assert!(matches!(result, Err(Error::NotFound)));
}
