-- Apply with psql -v ON_ERROR_STOP=1. Run as the migration owner before starting the new application.
BEGIN;
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE EXTENSION IF NOT EXISTS fuzzystrmatch;

CREATE OR REPLACE FUNCTION catalog_search_normalize(value text) RETURNS text
LANGUAGE sql IMMUTABLE PARALLEL SAFE AS $$
  SELECT btrim(regexp_replace(
    translate(
      replace(replace(replace(replace(replace(replace(replace(replace(replace(
        translate(lower(coalesce(value,'')), 'АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯЎҚҒҲ',
          'абвгдеёжзийклмнопрстуфхцчшщъыьэюяўқғҳ'),
        'ж','zh'),'ч','ch'),'ш','sh'),'щ','sh'),'ю','yu'),'я','ya'),'ц','ts'),'х','x'),'ё','yo'),
      'абвгдезийклмнопрстуфыэўқғҳъь’‘ʼ' || chr(96) || chr(39),
      'abvgdezijklmnoprstufyeoqgh'),
    '[^a-z0-9]+',' ','g'));
$$;

CREATE TABLE IF NOT EXISTS catalog_search_aliases (
  term text PRIMARY KEY,
  canonical text NOT NULL
);
INSERT INTO catalog_search_aliases(term,canonical) VALUES
  ('atir','parfum'),('aromat','parfum'),('perfume','parfum'),('parfyum','parfum'),
  ('dukhi','parfum'),('duxi','parfum'),('male','erkak'),('men','erkak'),
  ('muzhskaya','erkak'),('muzhskoj','erkak'),('muzhskie','erkak'),('muzhskoi','erkak'),
  ('zhenskaya','ayol'),('zhenskie','ayol'),('women','ayol'),
  ('zimnij','qish'),('zimnii','qish'),('zimnyaya','qish'),('winter','qish'),
  ('jacket','kurtka'),('kurtki','kurtka'),('kurtku','kurtka'),
  ('nayk','nike'),('naik','nike'),('najk','nike'),
  ('blutuz','bluetooth'),('blyutuz','bluetooth'),
  ('naushnik','quloqchin'),('naushniki','quloqchin'),('headphones','quloqchin'),
  ('earbuds','quloqchin'),('chernyj','qora'),('chernyi','qora'),('chernaya','qora'),
  ('black','qora'),('kozha','charm'),('kozhanyj','charm'),('leather','charm'),
  ('korichnevyj','jigarrang'),('brown','jigarrang'),('kepki','kepka'),('cap','kepka')
ON CONFLICT (term) DO NOTHING;

CREATE OR REPLACE FUNCTION catalog_search_stem(word text) RETURNS text
LANGUAGE sql IMMUTABLE PARALLEL SAFE AS $$
  SELECT CASE WHEN length(word) >= 5 AND word !~ '[0-9]' THEN
    regexp_replace(word, '^([a-z]{3,}?)(lar(i|ning|ni|dan|ga|da)?|dagi(lar)?|ning|dan|si)$', '\1')
  ELSE word END
$$;

CREATE TABLE IF NOT EXISTS catalog_search_documents (
  product_id uuid PRIMARY KEY REFERENCES products(id) ON DELETE CASCADE,
  document tsvector NOT NULL,
  title_uz text NOT NULL,
  title_ru text NOT NULL
);
CREATE INDEX IF NOT EXISTS catalog_search_document_gin ON catalog_search_documents USING gin(document);
CREATE TABLE IF NOT EXISTS catalog_search_terms (
  product_id uuid NOT NULL REFERENCES catalog_search_documents(product_id) ON DELETE CASCADE,
  term text COLLATE "C" NOT NULL,
  weight integer NOT NULL,
  PRIMARY KEY (product_id, term)
);
CREATE INDEX IF NOT EXISTS catalog_search_terms_prefix ON catalog_search_terms(term);
CREATE INDEX IF NOT EXISTS catalog_search_terms_trgm ON catalog_search_terms USING gin(term gin_trgm_ops);

-- The catalog schema has no tags or free-form variant-description entity. Optional
-- variant title/description columns are read defensively for older schemas.
-- The production schema has no structured attribute tables. Keep that
-- source optional without creating catalog tables the application does not use.
DO $migration$
BEGIN
  IF to_regclass('product_attributes') IS NOT NULL
    AND to_regclass('product_variant_options') IS NOT NULL
    AND to_regclass('attributes') IS NOT NULL
    AND to_regclass('attribute_translations') IS NOT NULL
    AND to_regclass('attribute_options') IS NOT NULL
    AND to_regclass('attribute_option_translations') IS NOT NULL THEN
    CREATE OR REPLACE VIEW catalog_search_public_attributes AS
      WITH specs AS (
        SELECT pa.product_id,pa.attribute_id,pa.option_id,
          concat_ws(' ',pa.value_text,pa.value_number,pa.value_boolean,pa.value_date) AS value
        FROM product_attributes pa
        UNION ALL
        SELECT v.product_id,vo.attribute_id,vo.option_id,NULL
        FROM product_variants v JOIN product_variant_options vo ON vo.variant_id=v.id
        WHERE v.status IS NULL OR v.status IN ('ACTIVE','PUBLISHED')
      )
      SELECT s.product_id,concat_ws(' ',a.code,a.unit_code,at.name,o.code,ot.label,s.value) AS body
      FROM specs s JOIN attributes a ON a.id=s.attribute_id AND a.is_filterable IS TRUE
      LEFT JOIN attribute_translations at ON at.attribute_id=a.id AND at.language_code IN ('uz','ru')
      LEFT JOIN attribute_options o ON o.id=s.option_id AND o.attribute_id=a.id
      LEFT JOIN attribute_option_translations ot ON ot.option_id=o.id AND ot.language_code IN ('uz','ru');
  ELSE
    CREATE OR REPLACE VIEW catalog_search_public_attributes AS
      SELECT NULL::uuid AS product_id, NULL::text AS body WHERE false;
  END IF;
END $migration$;
CREATE OR REPLACE FUNCTION catalog_search_refresh(target uuid DEFAULT NULL) RETURNS void
LANGUAGE plpgsql AS $$
BEGIN
  DELETE FROM catalog_search_documents d
   WHERE target IS NULL OR d.product_id = target;

  WITH RECURSIVE paths AS (
    SELECT c.id AS leaf, c.id AS ancestor
    FROM categories c WHERE c.active IS TRUE AND c.parent_id IS NULL
    UNION ALL
    SELECT c.id, p.ancestor FROM paths p JOIN categories c ON c.parent_id=p.leaf
    WHERE c.active IS TRUE
  )
  INSERT INTO catalog_search_documents(product_id, document, title_uz, title_ru)
  SELECT p.id, ''::tsvector,
    coalesce((SELECT catalog_search_normalize(t.title) FROM product_translations t WHERE t.product_id=p.id AND t.language_code='uz'),''),
    coalesce((SELECT catalog_search_normalize(t.title) FROM product_translations t WHERE t.product_id=p.id AND t.language_code='ru'),'')
  FROM products p
  WHERE (target IS NULL OR p.id=target) AND p.status IN ('ACTIVE','PUBLISHED')
    AND (NOT EXISTS (SELECT FROM product_categories pc WHERE pc.product_id=p.id)
      OR EXISTS (SELECT FROM product_categories pc JOIN paths path ON path.leaf=pc.category_id WHERE pc.product_id=p.id));

  WITH RECURSIVE scope AS (
    SELECT d.product_id, p.slug, p.brand_id, p.product_kind, p.warranty_months
    FROM catalog_search_documents d JOIN products p ON p.id=d.product_id
    WHERE target IS NULL OR p.id=target
  ), ancestry AS (
    SELECT pc.product_id,c.id,c.parent_id,ARRAY[c.id] AS visited,c.active IS TRUE AS visible
    FROM scope p JOIN product_categories pc ON pc.product_id=p.product_id JOIN categories c ON c.id=pc.category_id
    UNION ALL
    SELECT a.product_id,c.id,c.parent_id,a.visited||c.id,a.visible AND c.active IS TRUE
    FROM ancestry a JOIN categories c ON c.id=a.parent_id WHERE NOT c.id=ANY(a.visited)
  ), public_categories AS (
    SELECT DISTINCT a.product_id, unnest(a.visited) AS id FROM ancestry a WHERE a.parent_id IS NULL AND a.visible
  ), variants AS (
    SELECT v.* FROM scope p JOIN product_variants v ON v.product_id=p.product_id
    WHERE v.status IS NULL OR v.status IN ('ACTIVE','PUBLISHED')
  ), sources AS (
    SELECT p.product_id,p.slug AS body,85 AS weight FROM scope p
    UNION ALL SELECT p.product_id,concat_ws(' ',p.product_kind,p.warranty_months),30 FROM scope p
    UNION ALL SELECT p.product_id,t.title,120 FROM scope p JOIN product_translations t ON t.product_id=p.product_id AND t.language_code IN ('uz','ru')
    UNION ALL SELECT p.product_id,concat_ws(' ',t.short_description,t.description,t.seo_title,t.seo_description),38
      FROM scope p JOIN product_translations t ON t.product_id=p.product_id AND t.language_code IN ('uz','ru')
    UNION ALL SELECT p.product_id,concat_ws(' ',b.name,b.slug),100 FROM scope p JOIN brands b ON b.id=p.brand_id AND b.active IS TRUE
    UNION ALL SELECT pc.product_id,concat_ws(' ',c.slug,t.name,t.description,t.seo_title,t.seo_description),66
      FROM public_categories pc JOIN categories c ON c.id=pc.id LEFT JOIN category_translations t ON t.category_id=c.id AND t.language_code IN ('uz','ru')
    UNION ALL SELECT v.product_id,concat_ws(' ',v.sku,v.barcode),145 FROM variants v
    UNION ALL SELECT v.product_id,replace(catalog_search_normalize(v.sku),' ',''),145 FROM variants v
    UNION ALL SELECT v.product_id,concat_ws(' ',to_jsonb(v)->>'title_uz',to_jsonb(v)->>'title_ru',
      to_jsonb(v)->>'description_uz',to_jsonb(v)->>'description_ru',v.weight_grams,v.length_mm,v.width_mm,v.height_mm),82 FROM variants v
    UNION ALL SELECT s.product_id,a.body,74 FROM scope s
      JOIN catalog_search_public_attributes a ON a.product_id=s.product_id
  ), words AS (
    SELECT product_id, word, weight
    FROM sources CROSS JOIN LATERAL regexp_split_to_table(catalog_search_normalize(left(body, 24000)), ' ') word
    WHERE length(word) BETWEEN 1 AND 100 AND word NOT IN ('va','uchun','bilan','dlya','ili','the','and','with','for','i')
  ), tokens AS (
    SELECT w.product_id, forms.term, forms.score
    FROM words w
    LEFT JOIN catalog_search_aliases a ON a.term=catalog_search_stem(w.word)
    CROSS JOIN LATERAL (VALUES (w.word,w.weight), (catalog_search_stem(w.word),w.weight-3), (a.canonical,w.weight-6)) forms(term,score)
    WHERE forms.term IS NOT NULL
  )
  INSERT INTO catalog_search_terms SELECT product_id,term,max(score) FROM tokens GROUP BY product_id,term;

  UPDATE catalog_search_documents d SET document=t.vector
  FROM (
    SELECT product_id, to_tsvector('simple', string_agg(term,' ' ORDER BY term)) AS vector
    FROM catalog_search_terms WHERE target IS NULL OR product_id=target GROUP BY product_id
  ) t WHERE d.product_id=t.product_id;
END $$;

-- Serialize catalog writes which affect the projection, before any row locks.
CREATE OR REPLACE FUNCTION catalog_search_write_lock() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
  PERFORM pg_advisory_xact_lock(181018024, 20261205);
  RETURN NULL;
END $$;

CREATE OR REPLACE FUNCTION catalog_search_changed() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE old_product uuid; new_product uuid;
BEGIN
  IF TG_LEVEL='STATEMENT' THEN
    PERFORM catalog_search_refresh();
    RETURN NULL;
  END IF;
  IF TG_OP<>'INSERT' THEN
    old_product := CASE TG_TABLE_NAME WHEN 'products' THEN (to_jsonb(OLD)->>'id')::uuid
      WHEN 'product_variant_options' THEN (SELECT product_id FROM product_variants WHERE id=(to_jsonb(OLD)->>'variant_id')::uuid)
      ELSE (to_jsonb(OLD)->>'product_id')::uuid END;
  END IF;
  IF TG_OP<>'DELETE' THEN
    new_product := CASE TG_TABLE_NAME WHEN 'products' THEN (to_jsonb(NEW)->>'id')::uuid
      WHEN 'product_variant_options' THEN (SELECT product_id FROM product_variants WHERE id=(to_jsonb(NEW)->>'variant_id')::uuid)
      ELSE (to_jsonb(NEW)->>'product_id')::uuid END;
  END IF;
  IF old_product IS NOT NULL THEN PERFORM catalog_search_refresh(old_product); END IF;
  IF new_product IS NOT NULL AND new_product IS DISTINCT FROM old_product THEN PERFORM catalog_search_refresh(new_product); END IF;
  RETURN NULL;
END $$;

DO $$
DECLARE relation text;
BEGIN
  FOREACH relation IN ARRAY ARRAY['products','product_translations','product_categories','product_variants','product_attributes','product_variant_options',
    'brands','categories','category_translations','attributes','attribute_translations','attribute_options','attribute_option_translations','catalog_search_aliases'] LOOP
    IF to_regclass(relation) IS NULL THEN CONTINUE; END IF;
    EXECUTE format('DROP TRIGGER IF EXISTS catalog_search_lock ON %I',relation);
    EXECUTE format('CREATE TRIGGER catalog_search_lock BEFORE INSERT OR UPDATE OR DELETE OR TRUNCATE ON %I FOR EACH STATEMENT EXECUTE FUNCTION catalog_search_write_lock()',relation);
    EXECUTE format('DROP TRIGGER IF EXISTS catalog_search_update ON %I',relation);
    EXECUTE format('CREATE TRIGGER catalog_search_update AFTER INSERT OR UPDATE OR DELETE ON %I FOR EACH %s EXECUTE FUNCTION catalog_search_changed()',relation,
       CASE WHEN relation IN ('products','product_translations','product_categories','product_variants','product_attributes','product_variant_options') THEN 'ROW' ELSE 'STATEMENT' END);
    EXECUTE format('DROP TRIGGER IF EXISTS catalog_search_truncate ON %I',relation);
    EXECUTE format('CREATE TRIGGER catalog_search_truncate AFTER TRUNCATE ON %I FOR EACH STATEMENT EXECUTE FUNCTION catalog_search_changed()',relation);
  END LOOP;
END $$;
SELECT catalog_search_refresh();

CREATE OR REPLACE FUNCTION catalog_search_find(query text, result_limit integer, result_offset integer)
RETURNS TABLE(product_id uuid, correction text, exact_match boolean)
LANGUAGE sql STABLE SET pg_trgm.similarity_threshold='0.15' AS $$
  WITH raw AS (
    SELECT word, min(place) AS place
    FROM regexp_split_to_table(catalog_search_normalize(left(query,160)), ' ') WITH ORDINALITY q(word,place)
    WHERE length(word) BETWEEN 1 AND 100 AND word NOT IN ('va','uchun','bilan','dlya','ili','the','and','with','for','i')
    GROUP BY word ORDER BY min(place) LIMIT 10
  ), wanted AS MATERIALIZED (
    SELECT r.word,r.place,coalesce(a.canonical,catalog_search_stem(r.word)) COLLATE "C" AS canonical
    FROM raw r LEFT JOIN catalog_search_aliases a ON a.term=catalog_search_stem(r.word)
  ), candidates AS (
    SELECT w.place,t.product_id,t.term,t.weight, CASE WHEN t.term=w.word THEN 110 ELSE 99 END AS quality
    FROM wanted w JOIN catalog_search_documents d ON d.document @@ plainto_tsquery('simple',w.canonical)
    JOIN catalog_search_terms t ON t.product_id=d.product_id AND t.term=w.canonical
    UNION ALL
    SELECT w.place,t.product_id,t.term,t.weight,85
    FROM wanted w JOIN catalog_search_terms t ON t.term=w.word
    WHERE w.word<>w.canonical
    UNION ALL
    SELECT w.place,t.product_id,t.term,t.weight,76
    FROM wanted w JOIN catalog_search_terms t ON t.term>=w.canonical AND t.term<w.canonical||chr(127)
    WHERE length(w.canonical)>=3 AND w.canonical !~ '[0-9]' AND t.term<>w.canonical
    UNION ALL
    SELECT w.place,t.product_id,t.term,t.weight, CASE WHEN length(w.canonical)>=6 THEN 58 ELSE 51 END
    FROM wanted w JOIN catalog_search_terms t ON t.term % w.canonical
    WHERE length(w.canonical)>=4 AND w.canonical !~ '[0-9]' AND t.term !~ '[0-9]'
      AND abs(length(t.term)-length(w.canonical))<=CASE WHEN length(w.canonical)>=8 THEN 2 ELSE 1 END
      AND (levenshtein_less_equal(w.canonical,t.term,CASE WHEN length(w.canonical)>=8 THEN 2 ELSE 1 END)
            <= CASE WHEN length(w.canonical)>=8 THEN 2 ELSE 1 END
           OR (length(t.term)=length(w.canonical) AND EXISTS (
             SELECT FROM generate_series(1,length(w.canonical)-1) pos
             WHERE t.term=left(w.canonical,pos-1)||substr(w.canonical,pos+1,1)||substr(w.canonical,pos,1)||substr(w.canonical,pos+2))))
  ), best AS (
    SELECT DISTINCT ON (c.product_id,c.place) c.* FROM candidates c
    ORDER BY c.product_id,c.place,c.quality DESC,c.weight DESC,c.term
  ), ranked AS (
    SELECT b.product_id,count(*) AS coverage,
      sum(b.quality * (100+b.weight)) AS score,
      CASE WHEN bool_or(b.quality<60) AND count(*)=(SELECT count(*) FROM wanted)
        THEN string_agg(CASE WHEN b.quality<60 THEN b.term ELSE w.word END,' ' ORDER BY b.place) END AS correction
    FROM best b JOIN wanted w USING(place)
    GROUP BY b.product_id
  ), scored AS (
    SELECT r.*,r.coverage=(SELECT count(*) FROM wanted) AS complete,
       r.score + CASE WHEN catalog_search_normalize(query) IN (d.title_uz,d.title_ru) THEN 22000 ELSE 0 END AS final_score
    FROM ranked r JOIN catalog_search_documents d ON d.product_id=r.product_id
  )
  SELECT s.product_id,s.correction,s.complete FROM scored s
  WHERE s.complete OR (NOT EXISTS (SELECT FROM scored x WHERE x.complete)
      AND s.coverage>=greatest(1,(SELECT count(*) FROM wanted)-1))
  ORDER BY s.complete DESC,s.coverage DESC,s.final_score DESC,s.product_id
  LIMIT greatest(1,least(result_limit,51)) OFFSET greatest(0,result_offset)
$$;
COMMIT;
