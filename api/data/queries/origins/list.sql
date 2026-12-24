-- $1 matches the origins that have each of the words somewhere, whether or not either has accents.
-- A country comes before its regions.
SELECT country, region
FROM origin
WHERE $1::text[] IS NULL
   OR NOT EXISTS (SELECT 1
                  FROM UNNEST($1::text[]) AS word
                  WHERE STRPOS(TRANSLATE(LOWER(CONCAT_WS(' ', region, country)), 'áãéíñóôú', 'aaeinoou'),
                               TRANSLATE(LOWER(word), 'áãéíñóôú', 'aaeinoou')) = 0)
ORDER BY country, region NULLS FIRST
