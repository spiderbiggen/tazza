//! Turns the products of a shop into beans, as far as they can be read.

use reqwest::Url;
use serde::{Deserialize, Deserializer};

/// The most products that a shop returns at once.
pub const PAGE_SIZE: usize = 250;

/// The longest text that is taken as a value and not as a sentence.
const MAX_VALUE_LENGTH: usize = 80;

/// Countries that grow coffee, with the names that shops use for them.
const COUNTRIES: &[(&str, &[&str])] = &[
    ("Bolivia", &[]),
    ("Brazil", &["brasil"]),
    ("Burundi", &[]),
    ("Cameroon", &[]),
    ("China", &["yunnan"]),
    ("Colombia", &[]),
    ("Costa Rica", &[]),
    ("Cuba", &[]),
    ("DR Congo", &["congo", "drc"]),
    ("Dominican Republic", &[]),
    ("Ecuador", &[]),
    ("El Salvador", &[]),
    ("Ethiopia", &["ethiopian"]),
    ("Guatemala", &[]),
    ("Haiti", &[]),
    ("Honduras", &[]),
    ("India", &[]),
    // Java is also a variety that grows elsewhere.
    ("Indonesia", &["sumatra", "sulawesi", "bali"]),
    ("Jamaica", &[]),
    ("Kenya", &["kenyan"]),
    ("Laos", &[]),
    ("Malawi", &[]),
    ("Mexico", &["méxico"]),
    ("Myanmar", &[]),
    ("Nicaragua", &[]),
    ("Panama", &["panamá"]),
    ("Papua New Guinea", &["png"]),
    ("Peru", &["perú"]),
    ("Philippines", &[]),
    ("Rwanda", &[]),
    ("Tanzania", &[]),
    ("Thailand", &[]),
    ("Timor-Leste", &["east timor", "timor leste"]),
    ("Uganda", &[]),
    ("United States", &["hawaii", "kona"]),
    ("Vietnam", &[]),
    ("Yemen", &[]),
    ("Zambia", &[]),
    ("Zimbabwe", &[]),
];

/// The longer names come first, because they contain the shorter ones.
const PROCESSES: &[(&str, &[&str])] = &[
    ("Carbonic maceration", &["carbonic maceration"]),
    ("Anaerobic natural", &["anaerobic natural"]),
    ("Anaerobic washed", &["anaerobic washed"]),
    ("Anaerobic honey", &["anaerobic honey"]),
    ("Anaerobic", &["anaerobic"]),
    ("Wet hulled", &["wet hulled", "giling basah"]),
    ("Honey", &["honey", "pulped natural"]),
    ("Washed", &["washed", "fully washed"]),
    ("Natural", &["natural"]),
];

const ROAST_LEVELS: &[(&str, &[&str])] = &[
    ("medium_light", &["medium light", "light medium"]),
    ("medium_dark", &["medium dark", "dark medium"]),
    ("light", &["light"]),
    ("medium", &["medium"]),
    ("dark", &["dark"]),
];

const COFFEE_WORDS: &[&str] = &[
    "coffee",
    "coffees",
    "espresso",
    "filter",
    "beans",
    "single origin",
];

/// Things that a roaster sells next to beans.
const OTHER_WORDS: &[&str] = &[
    "gift",
    "bundle",
    "set",
    "subscription",
    "mug",
    "cup",
    "tote",
    "shirt",
    "t shirt",
    "hoodie",
    "sweatshirt",
    "cap",
    "poster",
    "equipment",
    "grinder",
    "kettle",
    "scale",
    "scales",
    "dripper",
    "brewer",
    "server",
    "carafe",
    "papers",
    "paper filters",
    "filter papers",
    "capsules",
    "pods",
    "instant",
    "merch",
    "merchandise",
    "workshop",
    "course",
    "training",
    "tea",
    "chocolate",
    "book",
    "magazine",
    "accessories",
];

/// What could be read about a bean.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ProductBean {
    pub name: String,
    pub origin_country: Option<String>,
    pub process: Option<String>,
    pub variety: Option<String>,
    pub roast_level: Option<String>,
    pub flavor_notes: Vec<String>,
    pub is_blend: bool,
    /// False when it looks like something else, such as a mug.
    pub is_coffee: bool,
    pub photo: Option<Url>,
}

/// The products of a shop.
#[derive(Debug)]
pub struct Products {
    /// The name that most of the coffees are sold under.
    pub vendor: Option<String>,
    pub beans: Vec<ProductBean>,
    /// False when the shop has more than were read.
    pub is_complete: bool,
}

/// The address of the feed of the shop or collection at `entered`, or `None` when that is not an
/// address. `https://` can be left out.
pub fn feed_url(entered: &str) -> Option<Url> {
    let entered = entered.trim();
    let mut url = if entered.contains("://") {
        Url::parse(entered)
    } else {
        Url::parse(&format!("https://{entered}"))
    }
    .ok()?;
    if !matches!(url.scheme(), "http" | "https") || !url.domain()?.contains('.') {
        return None;
    }
    // Shops send visitors on to HTTPS.
    url.set_scheme("https").ok()?;
    let mut segments = url.path_segments()?;
    let collection = segments
        .by_ref()
        .skip_while(|segment| *segment != "collections")
        .nth(1)
        .filter(|name| !name.is_empty())
        .map(str::to_owned);
    url.set_path(&match collection {
        Some(name) => format!("/collections/{name}/products.json"),
        None => "/products.json".to_owned(),
    });
    url.set_query(Some(&format!("limit={PAGE_SIZE}")));
    url.set_fragment(None);
    // A name and password in the address are not for this.
    url.set_username("").ok()?;
    url.set_password(None).ok()?;
    Some(url)
}

/// Reads a feed, or `None` when the file is something else.
pub fn parse(file: &[u8]) -> Option<Products> {
    let feed: Feed = serde_json::from_slice(file).ok()?;
    let is_complete = feed.products.len() < PAGE_SIZE;
    let vendor = most_common_vendor(&feed.products);
    let beans = feed
        .products
        .iter()
        .filter(|product| !product.title.trim().is_empty())
        .map(Product::to_bean)
        .collect();
    Some(Products {
        vendor,
        beans,
        is_complete,
    })
}

fn most_common_vendor(products: &[Product]) -> Option<String> {
    let coffees = || products.iter().filter(|product| product.is_coffee());
    let vendors = coffees().map(|product| product.vendor.trim());
    vendors
        .filter(|vendor| !vendor.is_empty())
        .max_by_key(|vendor| {
            coffees()
                .filter(|other| other.vendor.trim() == *vendor)
                .count()
        })
        .map(str::to_owned)
}

#[derive(Deserialize)]
struct Feed {
    products: Vec<Product>,
}

#[derive(Deserialize)]
struct Product {
    #[serde(default, deserialize_with = "or_default")]
    title: String,
    #[serde(default, deserialize_with = "or_default")]
    body_html: String,
    #[serde(default, deserialize_with = "or_default")]
    vendor: String,
    #[serde(rename = "product_type", default, deserialize_with = "or_default")]
    kind: String,
    #[serde(default, deserialize_with = "or_default")]
    tags: Tags,
    #[serde(default, deserialize_with = "or_default")]
    images: Vec<ProductImage>,
}

#[derive(Deserialize)]
struct ProductImage {
    src: String,
}

/// A list, or one text with commas.
#[derive(Deserialize)]
#[serde(untagged)]
enum Tags {
    List(Vec<String>),
    Text(String),
}

impl Default for Tags {
    fn default() -> Self {
        Self::List(Vec::new())
    }
}

impl Tags {
    fn iter(&self) -> Box<dyn Iterator<Item = &str> + '_> {
        match self {
            Self::List(tags) => Box::new(tags.iter().map(|tag| tag.trim())),
            Self::Text(tags) => Box::new(tags.split(',').map(str::trim)),
        }
    }
}

/// Fields without a value are null.
fn or_default<'de, D, T>(deserializer: D) -> Result<T, D::Error>
where
    D: Deserializer<'de>,
    T: Deserialize<'de> + Default,
{
    Ok(Option::deserialize(deserializer)?.unwrap_or_default())
}

impl Product {
    fn to_bean(&self) -> ProductBean {
        let lines = text_lines(&self.body_html);
        let labelled = |labels: &[&str]| find_labelled(&lines, &self.tags, labels);
        let country = labelled(&["origin", "country", "region"]);
        // The first of these that names a country decides.
        let mut countries = [
            country.as_deref().map(|text| find_all(text, COUNTRIES)),
            Some(
                self.tags
                    .iter()
                    .flat_map(|tag| find_all(tag, COUNTRIES))
                    .collect(),
            ),
            Some(find_all(&self.title, COUNTRIES)),
        ]
        .into_iter()
        .flatten()
        .find(|found: &Vec<&str>| !found.is_empty())
        .unwrap_or_default();
        countries.sort_unstable();
        countries.dedup();
        let is_blend = countries.len() > 1
            || self
                .tags
                .iter()
                .chain([self.title.as_str(), self.kind.as_str()])
                .any(|text| has_word(&words(text), "blend"));

        let known = |label: &[&str], values: &[(&'static str, &[&str])]| {
            let label = labelled(label);
            label
                .as_deref()
                .into_iter()
                .chain(self.tags.iter())
                .chain([self.title.as_str()])
                .find_map(|text| find_all(text, values).first().copied())
        };
        let roast = labelled(&["roast", "roast level", "roast profile", "roast degree"]);
        // "Light" can also be about the body, so a text has to say that it is the roast.
        let is_roast = |text: &&str| {
            let words = words(text);
            has_word(&words, "roast") || matches!(words.trim(), "light" | "medium" | "dark")
        };
        let texts = self.tags.iter().chain([self.title.as_str()]);
        let roast_level = roast
            .as_deref()
            .into_iter()
            .chain(texts.filter(is_roast))
            .find_map(|text| find_all(text, ROAST_LEVELS).first().copied());

        ProductBean {
            name: decode_entities(self.title.trim()),
            origin_country: (!is_blend)
                .then(|| countries.first().map(|name| (*name).to_owned()))
                .flatten(),
            process: known(&["process", "processing", "processing method"], PROCESSES)
                .map(str::to_owned),
            variety: labelled(&["variety", "varieties", "varietal", "varietals", "cultivar"]),
            roast_level: roast_level.map(str::to_owned),
            flavor_notes: labelled(&[
                "notes",
                "tasting notes",
                "taste",
                "tastes like",
                "flavour",
                "flavor",
                "flavours",
                "flavors",
                "flavour notes",
                "flavor notes",
                "cup notes",
                "in the cup",
                "we taste",
            ])
            .map_or_default(|notes| split_notes(&notes)),
            is_blend,
            is_coffee: self.is_coffee(),
            photo: self
                .images
                .first()
                .and_then(|image| Url::parse(&image.src).ok())
                .map(smaller_photo),
        }
    }

    fn is_coffee(&self) -> bool {
        let kind = words(&self.kind);
        let title = words(&self.title);
        if OTHER_WORDS
            .iter()
            .any(|word| has_word(&kind, word) || has_word(&title, word))
        {
            return false;
        }
        let tags = self.tags.iter().map(words).collect::<Vec<_>>();
        [&kind, &title].into_iter().chain(&tags).any(|text| {
            COFFEE_WORDS.iter().any(|word| has_word(text, word))
                || !find_all(text, COUNTRIES).is_empty()
        })
    }
}

/// Shopify makes a photo of any width; the original can be very large.
fn smaller_photo(mut url: Url) -> Url {
    if url.domain() == Some("cdn.shopify.com") || url.path().starts_with("/cdn/shop/") {
        url.query_pairs_mut().append_pair("width", "1024");
    }
    url
}

/// The text in lower case with single spaces between and around the words, and nothing else.
fn words(text: &str) -> String {
    let words: Vec<String> = text
        .split(|character: char| !character.is_alphanumeric())
        .filter(|word| !word.is_empty())
        .map(str::to_lowercase)
        .collect();
    format!(" {} ", words.join(" "))
}

/// True when the `word`, which may be several, is in a text from [`words`].
fn has_word(words: &str, word: &str) -> bool {
    words.contains(&format!(" {word} "))
}

/// The names of which the name itself or another name for it is in the `text`.
fn find_all(text: &str, names: &[(&'static str, &[&str])]) -> Vec<&'static str> {
    let text = words(text);
    names
        .iter()
        .filter(|(name, others)| {
            has_word(&text, words(name).trim()) || others.iter().any(|name| has_word(&text, name))
        })
        .map(|(name, _)| *name)
        .collect()
}

/// The value after one of the `labels`, as in "Process: Washed", in a line or a tag.
fn find_labelled(lines: &[String], tags: &Tags, labels: &[&str]) -> Option<String> {
    lines
        .iter()
        .map(String::as_str)
        .chain(tags.iter())
        .find_map(|text| {
            let (label, value) = text.split_once(':')?;
            let value = value.trim().trim_end_matches('.');
            let is_value = !value.is_empty() && value.chars().count() <= MAX_VALUE_LENGTH;
            (is_value && labels.contains(&words(label).trim())).then(|| value.to_owned())
        })
}

fn split_notes(notes: &str) -> Vec<String> {
    notes
        .replace(" and ", ",")
        .split([',', '/', '&', '|', '•', '·', '+', ';'])
        .map(str::trim)
        .filter(|note| !note.is_empty())
        .map(str::to_owned)
        .collect()
}

/// The lines of text of a description. Tags for bold text and links do not end a line.
fn text_lines(html: &str) -> Vec<String> {
    let mut text = String::new();
    let mut rest = html;
    while let Some(start) = rest.find('<') {
        text.push_str(&rest[..start]);
        rest = &rest[start..];
        let Some(end) = rest.find('>') else { break };
        let name: String = rest[1..end]
            .trim_start_matches('/')
            .chars()
            .take_while(char::is_ascii_alphanumeric)
            .collect::<String>()
            .to_ascii_lowercase();
        if !matches!(
            name.as_str(),
            "a" | "b" | "em" | "i" | "small" | "span" | "strong" | "u"
        ) {
            text.push('\n');
        }
        rest = &rest[end + 1..];
    }
    if !rest.starts_with('<') {
        text.push_str(rest);
    }
    decode_entities(&text)
        .lines()
        .map(|line| line.split_whitespace().collect::<Vec<_>>().join(" "))
        .filter(|line| !line.is_empty())
        .collect()
}

/// Decodes what shops use in texts. `&amp;` goes last, so nothing is decoded twice.
fn decode_entities(text: &str) -> String {
    [
        ("&nbsp;", " "),
        ("&#39;", "'"),
        ("&rsquo;", "’"),
        ("&quot;", "\""),
        ("&lt;", "<"),
        ("&gt;", ">"),
        ("&amp;", "&"),
    ]
    .iter()
    .fold(text.to_owned(), |text, (entity, character)| {
        text.replace(entity, character)
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::{Value, json};

    fn read(product: &Value) -> ProductBean {
        let feed = json!({ "products": [product] }).to_string();
        parse(feed.as_bytes()).unwrap().beans.remove(0)
    }

    #[test]
    fn an_entered_address_leads_to_the_feed() {
        let shop = "https://kiln.example/products.json?limit=250";
        let collection = "https://kiln.example/collections/filter/products.json?limit=250";
        for (entered, expected) in [
            ("kiln.example", shop),
            (" https://kiln.example/ ", shop),
            ("http://a:b@kiln.example/products.json?page=2#x", shop),
            ("https://kiln.example/products/gesha", shop),
            ("https://kiln.example/collections/", shop),
            ("kiln.example/en/collections/filter?sort=price", collection),
            (
                "https://kiln.example/collections/filter/products/gesha",
                collection,
            ),
        ] {
            assert_eq!(feed_url(entered).unwrap().as_str(), expected, "{entered}");
        }
        for entered in [
            "",
            "kiln",
            "ftp://kiln.example",
            "https://192.168.1.1",
            "a b.example",
        ] {
            assert_eq!(feed_url(entered), None, "{entered}");
        }
    }

    #[test]
    fn labelled_lines_of_the_description_are_read() {
        let bean = read(&json!({
            "title": "Chelbesa &amp; Friends",
            "vendor": "Kiln",
            "product_type": "Coffee",
            "tags": ["filter", "natural"],
            "body_html": "<p>A natural favourite.</p><ul><li><strong>Origin</strong>: Yirgacheffe,\
                Ethiopia</li><li><b>Process:</b>&nbsp;Fully washed</li><li>Varieties: Kurume, Dega.\
                </li><li>Roast: Light&#45;medium</li></ul>Tasting notes: jasmine, lime &amp; honey",
            "images": [{"src": "https://cdn.shopify.com/s/a.jpg?v=1"}, {"src": "x"}],
        }));

        let photo = Url::parse("https://cdn.shopify.com/s/a.jpg?v=1&width=1024").unwrap();
        let expected = ProductBean {
            name: "Chelbesa & Friends".into(),
            origin_country: Some("Ethiopia".into()),
            process: Some("Washed".into()),
            variety: Some("Kurume, Dega".into()),
            roast_level: Some("light".into()),
            flavor_notes: ["jasmine", "lime", "honey"].map(Into::into).into(),
            is_blend: false,
            is_coffee: true,
            photo: Some(photo),
        };
        assert_eq!(bean, expected);
    }

    #[test]
    fn tags_and_the_title_are_read() {
        let bean = read(&json!({
            "title": "Kenya Kiambu AA",
            "tags": "Medium-Dark Roast, notes: blackcurrant / tomato, anaerobic natural",
        }));

        assert_eq!(bean.origin_country.as_deref(), Some("Kenya"));
        assert_eq!(bean.roast_level.as_deref(), Some("medium_dark"));
        assert_eq!(bean.process.as_deref(), Some("Anaerobic natural"));
        assert_eq!(bean.flavor_notes, ["blackcurrant", "tomato"]);
        assert!(bean.is_coffee);
    }

    #[test]
    fn a_variety_is_not_an_origin_and_the_title_can_name_the_roast() {
        let bean =
            read(&json!({"title": "El Conacaste Java – Dark Roast", "tags": ["light body"]}));

        assert_eq!(bean.origin_country, None);
        assert_eq!(bean.roast_level.as_deref(), Some("dark"));
    }

    #[test]
    fn coffee_from_several_countries_is_a_blend() {
        for product in [
            json!({"title": "House", "product_type": "Coffee", "tags": ["Brazil", "Colombia"]}),
            json!({"title": "House Blend", "tags": ["Brazil"]}),
        ] {
            let bean = read(&product);
            assert!(bean.is_blend && bean.is_coffee);
            assert_eq!(bean.origin_country, None);
        }
    }

    #[test]
    fn other_products_are_recognised() {
        for title in [
            "Coffee Mug",
            "Gift Card",
            "Taster's Set",
            "Coffee Subscription",
            "V60 Filter Papers",
        ] {
            assert!(!read(&json!({"title": title, "tags": ["coffee"]})).is_coffee);
        }
        assert!(!read(&json!({"title": "Something"})).is_coffee);
    }

    #[test]
    fn what_is_not_known_is_left_out() {
        let bean = read(&json!({
            "title": "Mystery",
            "vendor": null,
            "body_html": null,
            "tags": null,
            "images": [{"src": "not a url"}],
        }));

        let expected = ProductBean {
            name: "Mystery".into(),
            origin_country: None,
            process: None,
            variety: None,
            roast_level: None,
            flavor_notes: Vec::new(),
            is_blend: false,
            is_coffee: false,
            photo: None,
        };
        assert_eq!(bean, expected);
        let story = "x".repeat(MAX_VALUE_LENGTH + 1);
        let bean = read(&json!({"title": "a", "body_html": format!("Variety: {story}<")}));
        assert_eq!(bean.variety, None);
    }

    #[test]
    fn the_vendor_of_most_coffees_is_the_roaster() {
        let product = |vendor: &str, title: &str| json!({"title": title, "vendor": vendor});
        let feed = json!({"products": [
            product("Guest", "Kenya"),
            product("Kiln", "Peru"),
            product("Hario", "Mug"),
            product("Hario", "Kettle"),
            product("Hario", "Scale"),
            product("Kiln", "Brazil"),
        ]});

        let products = parse(feed.to_string().as_bytes()).unwrap();

        assert_eq!(products.vendor.as_deref(), Some("Kiln"));
        assert!(products.is_complete);
    }

    #[test]
    fn a_full_page_is_not_the_whole_shop() {
        let feed = json!({"products": vec![json!({"title": "a"}); PAGE_SIZE]});

        assert!(!parse(feed.to_string().as_bytes()).unwrap().is_complete);
    }

    #[test]
    fn other_files_are_not_a_feed() {
        for file in ["<html></html>", "{}", "[]", ""] {
            assert!(parse(file.as_bytes()).is_none());
        }
    }
}
